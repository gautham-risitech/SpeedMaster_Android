package com.speedmaster.data.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "players")
public class Player {

    @PrimaryKey(autoGenerate = true)
    public long playerId;

    public String name;
    public long   createdAt;

    // Room uses this no-arg constructor
    public Player() {}

    // @Ignore tells Room to skip this constructor
    @Ignore
    public Player(String name) {
        this.name      = name;
        this.createdAt = System.currentTimeMillis();
    }
}
