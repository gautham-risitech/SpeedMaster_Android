package com.speedmaster.service;

public abstract class HubMessage {

    public enum Type {
        HUB_READY, EVT_ACK_ON, EVT_HIT, EVT_TIMEOUT, EVT_STATUS,
        EVT_HEARTBEAT, EVT_CIU_OFFLINE, EVT_CIU_ONLINE,
        EVT_CIU_UNREACHABLE, EVT_DRILL_ENDED, PARSE_ERROR
    }

    public abstract Type getType();

    public static class HubReady extends HubMessage {
        public Type getType() { return Type.HUB_READY; }
    }

    public static class EvtAckOn extends HubMessage {
        public final String cornerId;
        public final long   drillId;
        public final int    seqNo;
        public final long   tLedOnMs;
        public EvtAckOn(String cornerId, long drillId, int seqNo, long tLedOnMs) {
            this.cornerId = cornerId; this.drillId = drillId;
            this.seqNo = seqNo; this.tLedOnMs = tLedOnMs;
        }
        public Type getType() { return Type.EVT_ACK_ON; }
    }

    public static class EvtHit extends HubMessage {
        public final String cornerId;
        public final long   drillId;
        public final int    seqNo;
        public final long   reactionTimeMs;
        public final long   tLedOnMs;
        public final long   tPressMs;
        public EvtHit(String cornerId, long drillId, int seqNo,
                      long reactionTimeMs, long tLedOnMs, long tPressMs) {
            this.cornerId = cornerId; this.drillId = drillId; this.seqNo = seqNo;
            this.reactionTimeMs = reactionTimeMs;
            this.tLedOnMs = tLedOnMs; this.tPressMs = tPressMs;
        }
        public Type getType() { return Type.EVT_HIT; }
    }

    public static class EvtTimeout extends HubMessage {
        public final String cornerId;
        public final long   drillId;
        public final int    seqNo;
        public EvtTimeout(String cornerId, long drillId, int seqNo) {
            this.cornerId = cornerId; this.drillId = drillId; this.seqNo = seqNo;
        }
        public Type getType() { return Type.EVT_TIMEOUT; }
    }

    public static class EvtStatus extends HubMessage {
        public final String cornerId;
        public final int    batteryPct;
        public final int    rssiDbm;
        public final int    fwMajor;
        public final int    fwMinor;
        public EvtStatus(String cornerId, int batteryPct,
                         int rssiDbm, int fwMajor, int fwMinor) {
            this.cornerId = cornerId; this.batteryPct = batteryPct;
            this.rssiDbm = rssiDbm; this.fwMajor = fwMajor; this.fwMinor = fwMinor;
        }
        public Type getType() { return Type.EVT_STATUS; }
    }

    public static class EvtHeartbeat extends HubMessage {
        public final String cornerId;
        public final int    batteryPct;
        public final long   uptimeMs;
        public EvtHeartbeat(String cornerId, int batteryPct, long uptimeMs) {
            this.cornerId = cornerId; this.batteryPct = batteryPct; this.uptimeMs = uptimeMs;
        }
        public Type getType() { return Type.EVT_HEARTBEAT; }
    }

    public static class EvtCiuOffline extends HubMessage {
        public final String cornerId;
        public EvtCiuOffline(String cornerId) { this.cornerId = cornerId; }
        public Type getType() { return Type.EVT_CIU_OFFLINE; }
    }

    public static class EvtCiuOnline extends HubMessage {
        public final String cornerId;
        public EvtCiuOnline(String cornerId) { this.cornerId = cornerId; }
        public Type getType() { return Type.EVT_CIU_ONLINE; }
    }

    // drill_id added per spec — needed to guard against stale unreachable events
    public static class EvtCiuUnreachable extends HubMessage {
        public final String cornerId;
        public final int    seqNo;
        public final long   drillId;
        public EvtCiuUnreachable(String cornerId, int seqNo, long drillId) {
            this.cornerId = cornerId; this.seqNo = seqNo; this.drillId = drillId;
        }
        public Type getType() { return Type.EVT_CIU_UNREACHABLE; }
    }

    public static class EvtDrillEnded extends HubMessage {
        public final long drillId;
        public EvtDrillEnded(long drillId) { this.drillId = drillId; }
        public Type getType() { return Type.EVT_DRILL_ENDED; }
    }

    public static class ParseError extends HubMessage {
        public final String raw;
        public ParseError(String raw) { this.raw = raw; }
        public Type getType() { return Type.PARSE_ERROR; }
    }
}