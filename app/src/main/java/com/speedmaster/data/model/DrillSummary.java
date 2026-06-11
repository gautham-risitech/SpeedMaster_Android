package com.speedmaster.data.model;

import java.util.List;
import java.util.Map;

public class DrillSummary {
    public final Drill             drill;
    public final Player            player;
    public final List<CornerHit>   hits;
    public final Map<String, Long> cornerAverages;

    public DrillSummary(Drill drill, Player player,
                        List<CornerHit> hits, Map<String, Long> cornerAverages) {
        this.drill          = drill;
        this.player         = player;
        this.hits           = hits;
        this.cornerAverages = cornerAverages;
    }

    public int totalHits() {
        int n = 0;
        for (CornerHit h : hits) if (!h.isMiss) n++;
        return n;
    }

    public int totalMisses() {
        int n = 0;
        for (CornerHit h : hits) if (h.isMiss) n++;
        return n;
    }

    public long totalAvgReactionMs() {
        long sum = 0; int n = 0;
        for (CornerHit h : hits) {
            if (!h.isMiss) { sum += h.reactionTimeMs; n++; }
        }
        return n == 0 ? 0 : sum / n;
    }
}
