package com.speedmaster.service;

import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.speedmaster.data.model.*;
import com.speedmaster.data.repository.SpeedMasterRepository;
import java.util.*;
import java.util.concurrent.*;

public class DrillEngine implements UsbSerialManager.HubMessageListener {

    private final UsbSerialManager      hub;
    private final SpeedMasterRepository repository;
    private final Handler               mainHandler = new Handler(Looper.getMainLooper());

    private DrillConfig  config;
    private long         drillId;
    private long         playerId;
    private int          seqNo;
    private int          hitsCompleted;
    private Long         lastReactionMs;
    private List<String> sequence      = new ArrayList<>();
    private int          sequenceIndex;
    private int          currentSet;
    private String       lastCorner;
    private long         drillStartMs;

    private final List<CornerHit>        accumulatedHits = new ArrayList<>();
    private final Map<String,CiuStatus>  ciuStatuses     = new HashMap<>();

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private ScheduledFuture<?>             countdownFuture;
    private volatile int                   remainingSeconds;

    private final MutableLiveData<DrillState> stateLiveData =
        new MutableLiveData<>(DrillState.idle());

    public LiveData<DrillState> getState() { return stateLiveData; }

    public DrillEngine(UsbSerialManager hub, SpeedMasterRepository repository) {
        this.hub        = hub;
        this.repository = repository;
        for (String c : DrillMode.CANONICAL_ORDER)
            ciuStatuses.put(c, new CiuStatus(c));
        hub.addListener(this);
    }

    public void startDrill(DrillConfig drillConfig, long pid) {
        config = drillConfig; playerId = pid;
        seqNo = 0; hitsCompleted = 0; lastReactionMs = null;
        sequenceIndex = 0; currentSet = 0; lastCorner = null;
        sequence = drillConfig.buildSequence();
        accumulatedHits.clear();

        repository.createDrill(playerId, config, id -> {
            drillId = id;
            hub.sendWake(drillId);
            postState(new DrillState.Builder().status(DrillState.Status.WAKING)
                .ciuStatuses(new HashMap<>(ciuStatuses)).build());
            mainHandler.postDelayed(() -> {
                drillStartMs = System.currentTimeMillis();
                if (config.mode.isTimeBased) { remainingSeconds = config.durationSeconds; startCountdown(); }
                activateNextCorner();
            }, 2000);
        });
    }

    private void activateNextCorner() {
        String corner = nextCorner();
        if (corner == null) { endDrill(); return; }
        lastCorner = corner; seqNo++;
        hub.sendActivate(corner, drillId, seqNo);
        postState(new DrillState.Builder().status(DrillState.Status.ACTIVE)
            .activeCorner(corner).hitsCompleted(hitsCompleted)
            .totalExpected(config.expectedHits()).lastReactionMs(lastReactionMs)
            .remainingSeconds(config.mode.isTimeBased ? remainingSeconds : null)
            .ciuStatuses(new HashMap<>(ciuStatuses)).build());
    }

    private String nextCorner() {
        if (config == null) return null;
        switch (config.mode) {
            case CORNER_SEQUENCE: case TIME_SEQUENCE:
            case CORNER_PATTERN:  case TIME_PATTERN: {
                if (sequence.isEmpty()) return null;
                if (sequenceIndex >= sequence.size()) {
                    currentSet++; sequenceIndex = 0;
                    if (!config.mode.isTimeBased && currentSet >= config.sets) return null;
                }
                return sequence.get(sequenceIndex++);
            }
            case CORNER_RANDOM: case TIME_RANDOM: {
                if (!config.mode.isTimeBased && hitsCompleted >= config.totalCorners) return null;
                List<String> pool = new ArrayList<>(config.selectedCorners);
                if (pool.size() > 1) pool.remove(lastCorner);
                return pool.get(new Random().nextInt(pool.size()));
            }
        }
        return null;
    }

    @Override
    public void onMessage(HubMessage message) {
        switch (message.getType()) {
            case EVT_HIT: {
                HubMessage.EvtHit m = (HubMessage.EvtHit) message;
                if (m.drillId != drillId || m.seqNo != seqNo) break;
                lastReactionMs = m.reactionTimeMs; hitsCompleted++;
                accumulatedHits.add(new CornerHit(drillId, m.cornerId, m.seqNo, m.reactionTimeMs, false));
                mainHandler.post(this::activateNextCorner); break;
            }
            case EVT_TIMEOUT: {
                HubMessage.EvtTimeout m = (HubMessage.EvtTimeout) message;
                if (m.drillId != drillId || m.seqNo != seqNo) break;
                accumulatedHits.add(new CornerHit(drillId, m.cornerId, m.seqNo, 30000L, true));
                hitsCompleted++; mainHandler.post(this::activateNextCorner); break;
            }
            case EVT_CIU_UNREACHABLE: {
                HubMessage.EvtCiuUnreachable m = (HubMessage.EvtCiuUnreachable) message;
                if (m.seqNo != seqNo) break;
                postState(new DrillState.Builder().status(DrillState.Status.PAUSED)
                    .pauseReason(DrillState.PauseReason.CIU_UNREACHABLE)
                    .ciuStatuses(new HashMap<>(ciuStatuses)).build()); break;
            }
            case EVT_CIU_OFFLINE: {
                HubMessage.EvtCiuOffline m = (HubMessage.EvtCiuOffline) message;
                updateCiuStatus(m.cornerId, false, null, null);
                DrillState cur = stateLiveData.getValue();
                if (cur != null && m.cornerId.equals(cur.activeCorner))
                    postState(new DrillState.Builder().status(DrillState.Status.PAUSED)
                        .pauseReason(DrillState.PauseReason.CIU_OFFLINE)
                        .ciuStatuses(new HashMap<>(ciuStatuses)).build());
                break;
            }
            case EVT_CIU_ONLINE: { updateCiuStatus(((HubMessage.EvtCiuOnline)message).cornerId, true, null, null); break; }
            case EVT_HEARTBEAT:  { HubMessage.EvtHeartbeat m=(HubMessage.EvtHeartbeat)message; updateCiuStatus(m.cornerId,true,m.batteryPct,null); break; }
            case EVT_STATUS:     { HubMessage.EvtStatus m=(HubMessage.EvtStatus)message; updateCiuStatus(m.cornerId,true,m.batteryPct,m.rssiDbm); break; }
            default: break;
        }
    }

    @Override public void onConnectionChanged(boolean connected) {}

    public void resume() {
        if (lastCorner == null) return;
        hub.sendActivate(lastCorner, drillId, seqNo);
        postState(new DrillState.Builder().status(DrillState.Status.ACTIVE)
            .activeCorner(lastCorner).hitsCompleted(hitsCompleted)
            .totalExpected(config.expectedHits()).lastReactionMs(lastReactionMs)
            .remainingSeconds(config.mode.isTimeBased ? remainingSeconds : null)
            .ciuStatuses(new HashMap<>(ciuStatuses)).build());
    }

    public void abort() { endDrill(); }

    private void startCountdown() {
        if (countdownFuture != null) countdownFuture.cancel(false);
        countdownFuture = scheduler.scheduleAtFixedRate(() -> {
            remainingSeconds--;
            DrillState cur = stateLiveData.getValue();
            if (cur != null && cur.status == DrillState.Status.ACTIVE)
                postState(new DrillState.Builder().status(DrillState.Status.ACTIVE)
                    .activeCorner(cur.activeCorner).hitsCompleted(hitsCompleted)
                    .totalExpected(0).lastReactionMs(lastReactionMs)
                    .remainingSeconds(remainingSeconds).ciuStatuses(new HashMap<>(ciuStatuses)).build());
            if (remainingSeconds <= 0) { countdownFuture.cancel(false); mainHandler.post(this::endDrill); }
        }, 1, 1, TimeUnit.SECONDS);
    }

    private void endDrill() {
        if (countdownFuture != null) countdownFuture.cancel(false);
        long totalTimeMs = System.currentTimeMillis() - drillStartMs;
        hub.sendDrillEnd(drillId);
        repository.finaliseDrill(drillId, hitsCompleted, totalTimeMs,
            new ArrayList<>(accumulatedHits), ignored -> {
                long cid = drillId;
                postState(new DrillState.Builder().status(DrillState.Status.COMPLETED)
                    .completedDrillId(cid).build());
            });
    }

    private void updateCiuStatus(String cornerId, Boolean online, Integer battery, Integer rssi) {
        CiuStatus e = ciuStatuses.getOrDefault(cornerId, new CiuStatus(cornerId));
        ciuStatuses.put(cornerId, e.copy(online, battery, rssi));
        DrillState cur = stateLiveData.getValue();
        if (cur != null && cur.status == DrillState.Status.ACTIVE)
            postState(new DrillState.Builder().status(DrillState.Status.ACTIVE)
                .activeCorner(cur.activeCorner).hitsCompleted(cur.hitsCompleted)
                .totalExpected(cur.totalExpected).lastReactionMs(cur.lastReactionMs)
                .remainingSeconds(cur.remainingSeconds).ciuStatuses(new HashMap<>(ciuStatuses)).build());
    }

    public Map<String,CiuStatus> getCiuStatuses() { return ciuStatuses; }

    private void postState(DrillState state) {
        mainHandler.post(() -> stateLiveData.setValue(state));
    }
}
