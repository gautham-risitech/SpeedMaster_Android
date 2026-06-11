package com.speedmaster.data.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "drills",
    foreignKeys = @ForeignKey(
        entity        = Player.class,
        parentColumns = "playerId",
        childColumns  = "playerId",
        onDelete      = ForeignKey.CASCADE
    ),
    indices = @Index("playerId")
)
public class Drill {

    @PrimaryKey(autoGenerate = true)
    public long drillId;

    public long    playerId;
    public String  mode;
    public String  configJson;
    public long    startedAt;
    public long    endedAt;
    public int     totalCorners;
    public long    totalTimeMs;
    public boolean completed;

    // Room uses this
    public Drill() {}

    @Ignore
    public Drill(long playerId, String mode, String configJson) {
        this.playerId   = playerId;
        this.mode       = mode;
        this.configJson = configJson;
        this.startedAt  = System.currentTimeMillis();
        this.completed  = false;
    }
}
