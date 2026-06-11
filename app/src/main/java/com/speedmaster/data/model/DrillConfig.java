package com.speedmaster.data.model;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;

public class DrillConfig {

    public DrillMode    mode;
    public List<String> selectedCorners = new ArrayList<>();
    public List<String> patternOrder    = new ArrayList<>();
    public int          sets            = 1;
    public int          totalCorners    = 6;
    public int          durationSeconds = 60;

    public DrillConfig() {}

    public String toJson() { return new Gson().toJson(this); }

    public static DrillConfig fromJson(String json) {
        return new Gson().fromJson(json, DrillConfig.class);
    }

    public List<String> buildSequence() {
        List<String> seq = new ArrayList<>();
        switch (mode) {
            case CORNER_SEQUENCE:
            case TIME_SEQUENCE:
                for (String c : DrillMode.CANONICAL_ORDER)
                    if (selectedCorners.contains(c)) seq.add(c);
                break;
            case CORNER_PATTERN:
            case TIME_PATTERN:
                seq.addAll(patternOrder);
                break;
            default:
                break;
        }
        return seq;
    }

    public int expectedHits() {
        switch (mode) {
            case CORNER_SEQUENCE: {
                int n = 0;
                for (String c : DrillMode.CANONICAL_ORDER)
                    if (selectedCorners.contains(c)) n++;
                return n * sets;
            }
            case CORNER_PATTERN:
                return patternOrder.size() * sets;
            case CORNER_RANDOM:
                return totalCorners;
            default:
                return 0;
        }
    }
}
