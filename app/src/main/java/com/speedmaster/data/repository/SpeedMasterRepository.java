package com.speedmaster.data.repository;

import androidx.lifecycle.LiveData;
import com.speedmaster.data.db.CornerHitDao;
import com.speedmaster.data.db.DrillDao;
import com.speedmaster.data.db.PlayerDao;
import com.speedmaster.data.model.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SpeedMasterRepository {

    private final PlayerDao    playerDao;
    private final DrillDao     drillDao;
    private final CornerHitDao cornerHitDao;

    // Background thread for all DB operations
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public SpeedMasterRepository(PlayerDao playerDao, DrillDao drillDao,
                                 CornerHitDao cornerHitDao) {
        this.playerDao    = playerDao;
        this.drillDao     = drillDao;
        this.cornerHitDao = cornerHitDao;
    }

    // ── Players ───────────────────────────────────────────────────────────────

    public LiveData<List<Player>> getAllPlayers() {
        return playerDao.getAllPlayers();
    }

    // Callback interface for async operations
    public interface Callback<T> { void onResult(T result); }

    public void getOrCreatePlayer(String name, Callback<Player> callback) {
        executor.execute(() -> {
            String trimmed = name.trim();
            Player existing = playerDao.getByName(trimmed);
            if (existing != null) {
                callback.onResult(existing);
            } else {
                Player newPlayer = new Player(trimmed);
                long id = playerDao.insert(newPlayer);
                newPlayer.playerId = id;
                callback.onResult(newPlayer);
            }
        });
    }

    public void getPlayerById(long id, Callback<Player> callback) {
        executor.execute(() -> callback.onResult(playerDao.getById(id)));
    }

    // ── Drills ────────────────────────────────────────────────────────────────

    public LiveData<List<Drill>> getDrillsForPlayer(long playerId) {
        return drillDao.getDrillsForPlayer(playerId);
    }

    public LiveData<List<Drill>> getAllDrillsRecent() {
        return drillDao.getAllDrillsRecent();
    }

    public void createDrill(long playerId, DrillConfig config, Callback<Long> callback) {
        executor.execute(() -> {
            Drill drill = new Drill(playerId, config.mode.name(), config.toJson());
            long id = drillDao.insert(drill);
            callback.onResult(id);
        });
    }

    public void finaliseDrill(long drillId, int totalCorners,
                              long totalTimeMs, List<CornerHit> hits,
                              Callback<Void> callback) {
        executor.execute(() -> {
            Drill drill = drillDao.getById(drillId);
            if (drill != null) {
                drill.endedAt      = System.currentTimeMillis();
                drill.totalCorners = totalCorners;
                drill.totalTimeMs  = totalTimeMs;
                drill.completed    = true;
                drillDao.update(drill);
            }
            cornerHitDao.insertAll(hits);
            if (callback != null) callback.onResult(null);
        });
    }

    // ── Results ───────────────────────────────────────────────────────────────

    public void getDrillSummary(long drillId, Callback<DrillSummary> callback) {
        executor.execute(() -> {
            Drill drill = drillDao.getById(drillId);
            if (drill == null) { callback.onResult(null); return; }

            Player player = playerDao.getById(drill.playerId);
            if (player == null) { callback.onResult(null); return; }

            List<CornerHit> hits = cornerHitDao.getHitsForDrill(drillId);

            // Compute per-corner averages
            Map<String, Long> sums   = new HashMap<>();
            Map<String, Integer> counts = new HashMap<>();
            for (CornerHit h : hits) {
                if (!h.isMiss) {
                    sums.put(h.cornerId,
                        sums.getOrDefault(h.cornerId, 0L) + h.reactionTimeMs);
                    counts.put(h.cornerId,
                        counts.getOrDefault(h.cornerId, 0) + 1);
                }
            }
            Map<String, Long> averages = new HashMap<>();
            for (String c : sums.keySet()) {
                averages.put(c, sums.get(c) / counts.get(c));
            }

            callback.onResult(new DrillSummary(drill, player, hits, averages));
        });
    }
}
