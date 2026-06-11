package com.speedmaster.data.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "corner_hits",
    foreignKeys = @ForeignKey(
        entity        = Drill.class,
        parentColumns = "drillId",
        childColumns  = "drillId",
        onDelete      = ForeignKey.CASCADE
    ),
    indices = @Index("drillId")
)
public class CornerHit {

    @PrimaryKey(autoGenerate = true)
    public long hitId;

    public long    drillId;
    public String  cornerId;
    public int     sequenceNo;
    public long    reactionTimeMs;
    public boolean isMiss;
    public long    hitAt;

    // Room uses this
    public CornerHit() {}

    @Ignore
    public CornerHit(long drillId, String cornerId, int sequenceNo,
                     long reactionTimeMs, boolean isMiss) {
        this.drillId        = drillId;
        this.cornerId       = cornerId;
        this.sequenceNo     = sequenceNo;
        this.reactionTimeMs = reactionTimeMs;
        this.isMiss         = isMiss;
        this.hitAt          = System.currentTimeMillis();
    }
}
