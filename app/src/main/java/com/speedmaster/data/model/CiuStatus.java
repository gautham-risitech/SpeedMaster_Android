package com.speedmaster.data.model;

public class CiuStatus {
    public final String cornerId;
    public boolean online;
    public int     batteryPct;
    public int     rssiDbm;

    public CiuStatus(String cornerId) {
        this.cornerId   = cornerId;
        this.online     = false;
        this.batteryPct = 0;
        this.rssiDbm    = 0;
    }

    public CiuStatus copy(Boolean online, Integer batteryPct, Integer rssiDbm) {
        CiuStatus s  = new CiuStatus(this.cornerId);
        s.online     = online     != null ? online     : this.online;
        s.batteryPct = batteryPct != null ? batteryPct : this.batteryPct;
        s.rssiDbm    = rssiDbm    != null ? rssiDbm    : this.rssiDbm;
        return s;
    }
}
