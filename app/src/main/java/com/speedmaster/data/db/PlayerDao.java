package com.speedmaster.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.speedmaster.data.model.Player;
import java.util.List;

@Dao
public interface PlayerDao {
    @Query("SELECT * FROM players ORDER BY name ASC")
    LiveData<List<Player>> getAllPlayers();

    @Query("SELECT * FROM players ORDER BY createdAt DESC LIMIT 10")
    List<Player> getRecentPlayers();

    @Query("SELECT * FROM players WHERE playerId = :id")
    Player getById(long id);

    @Query("SELECT * FROM players WHERE name = :name LIMIT 1")
    Player getByName(String name);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Player player);

    @Delete
    void delete(Player player);
}
