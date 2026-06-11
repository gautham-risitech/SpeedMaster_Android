package com.speedmaster.ui;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.*;
import com.speedmaster.data.db.SpeedMasterDatabase;
import com.speedmaster.data.model.*;
import com.speedmaster.data.repository.SpeedMasterRepository;
import com.speedmaster.service.*;
import java.util.List;

public class MainViewModel extends AndroidViewModel {

    public final SpeedMasterRepository repository;
    public final UsbSerialManager      hub;
    public final DrillEngine           drillEngine;

    private final MutableLiveData<Player>       selectedPlayer = new MutableLiveData<>();
    private final MutableLiveData<DrillMode>    selectedMode   = new MutableLiveData<>();
    private final MutableLiveData<Boolean>      hubConnected   = new MutableLiveData<>(false);
    private final MutableLiveData<DrillSummary> drillSummary   = new MutableLiveData<>();

    public LiveData<Player>       getSelectedPlayer() { return selectedPlayer; }
    public LiveData<DrillMode>    getSelectedMode()   { return selectedMode; }
    public LiveData<Boolean>      getHubConnected()   { return hubConnected; }
    public LiveData<DrillSummary> getDrillSummary()   { return drillSummary; }
    public LiveData<DrillState>   getDrillState()     { return drillEngine.getState(); }
    public LiveData<List<Player>> getAllPlayers()      { return repository.getAllPlayers(); }

    public MainViewModel(@NonNull Application application) {
        super(application);
        SpeedMasterDatabase db = SpeedMasterDatabase.getInstance(application);
        repository  = new SpeedMasterRepository(db.playerDao(), db.drillDao(), db.cornerHitDao());
        hub         = UsbSerialManager.getInstance(application);
        drillEngine = new DrillEngine(hub, repository);

        hub.addListener(new UsbSerialManager.HubMessageListener() {
            @Override public void onMessage(HubMessage msg) {
                if (msg.getType() == HubMessage.Type.HUB_READY) hubConnected.postValue(true);
            }
            @Override public void onConnectionChanged(boolean c) { hubConnected.postValue(c); }
        });

        drillEngine.getState().observeForever(state -> {
            if (state != null && state.status == DrillState.Status.COMPLETED)
                loadDrillSummary(state.completedDrillId);
        });
    }

    public void connectHub()                    { hub.connect(); }
    public void selectPlayer(Player p)          { selectedPlayer.setValue(p); }
    public void addOrSelectPlayer(String name)  { repository.getOrCreatePlayer(name, p -> selectedPlayer.postValue(p)); }
    public void selectMode(DrillMode mode)      { selectedMode.setValue(mode); }
    public void resumeDrill()                   { drillEngine.resume(); }
    public void abortDrill()                    { drillEngine.abort(); }

    public void startDrill(DrillConfig config) {
        Player p = selectedPlayer.getValue();
        if (p != null) drillEngine.startDrill(config, p.playerId);
    }

    public LiveData<List<Drill>> getDrillsForPlayer(long playerId) { return repository.getDrillsForPlayer(playerId); }
    public LiveData<List<Drill>> getAllDrills()                     { return repository.getAllDrillsRecent(); }

    private void loadDrillSummary(long drillId) {
        repository.getDrillSummary(drillId, s -> drillSummary.postValue(s));
    }
}
