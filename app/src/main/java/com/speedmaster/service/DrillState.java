package com.speedmaster.service;

import com.speedmaster.data.model.CiuStatus;
import java.util.HashMap;
import java.util.Map;

public class DrillState {

    public enum Status { IDLE, WAKING, ACTIVE, PAUSED, COMPLETED }
    public enum PauseReason { CIU_UNREACHABLE, CIU_OFFLINE }

    public final Status                status;
    public final String                activeCorner;
    public final int                   hitsCompleted;
    public final int                   totalExpected;
    public final Long                  lastReactionMs;
    public final Integer               remainingSeconds;
    public final Map<String,CiuStatus> ciuStatuses;
    public final PauseReason           pauseReason;
    public final long                  completedDrillId;

    private DrillState(Builder b) {
        this.status           = b.status;
        this.activeCorner     = b.activeCorner;
        this.hitsCompleted    = b.hitsCompleted;
        this.totalExpected    = b.totalExpected;
        this.lastReactionMs   = b.lastReactionMs;
        this.remainingSeconds = b.remainingSeconds;
        this.ciuStatuses      = b.ciuStatuses;
        this.pauseReason      = b.pauseReason;
        this.completedDrillId = b.completedDrillId;
    }

    public static DrillState idle() {
        return new Builder().status(Status.IDLE).build();
    }

    public static class Builder {
        Status  status           = Status.IDLE;
        String  activeCorner;
        int     hitsCompleted;
        int     totalExpected;
        Long    lastReactionMs;
        Integer remainingSeconds;
        Map<String,CiuStatus> ciuStatuses = new HashMap<>();
        PauseReason pauseReason;
        long    completedDrillId;

        public Builder status(Status s)                    { status = s; return this; }
        public Builder activeCorner(String c)              { activeCorner = c; return this; }
        public Builder hitsCompleted(int n)                { hitsCompleted = n; return this; }
        public Builder totalExpected(int n)                { totalExpected = n; return this; }
        public Builder lastReactionMs(Long ms)             { lastReactionMs = ms; return this; }
        public Builder remainingSeconds(Integer s)         { remainingSeconds = s; return this; }
        public Builder ciuStatuses(Map<String,CiuStatus> m){ ciuStatuses = m; return this; }
        public Builder pauseReason(PauseReason r)          { pauseReason = r; return this; }
        public Builder completedDrillId(long id)           { completedDrillId = id; return this; }
        public DrillState build()                          { return new DrillState(this); }
    }
}
