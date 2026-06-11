package com.speedmaster.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.speedmaster.data.model.Drill;
import java.util.List;

@Dao
public interface DrillDao {
    @Query("SELECT * FROM drills WHERE playerId = :playerId ORDER BY startedAt DESC")
    LiveData<List<Drill>> getDrillsForPlayer(long playerId);

    @Query("SELECT * FROM drills ORDER BY startedAt DESC LIMIT 50")
    LiveData<List<Drill>> getAllDrillsRecent();

    @Query("SELECT * FROM drills WHERE drillId = :id")
    Drill getById(long id);

    @Insert
    long insert(Drill drill);

    @Update
    void update(Drill drill);

    @Delete
    void delete(Drill drill);
}
