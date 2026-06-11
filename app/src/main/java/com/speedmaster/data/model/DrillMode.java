package com.speedmaster.data.model;

import java.util.Arrays;
import java.util.List;

public enum DrillMode {
    CORNER_SEQUENCE("Corner Sequence", false),
    CORNER_PATTERN ("Corner Pattern",  false),
    CORNER_RANDOM  ("Corner Random",   false),
    TIME_SEQUENCE  ("Time Sequence",   true),
    TIME_PATTERN   ("Time Pattern",    true),
    TIME_RANDOM    ("Time Random",     true);

    public final String  displayName;
    public final boolean isTimeBased;

    DrillMode(String displayName, boolean isTimeBased) {
        this.displayName = displayName;
        this.isTimeBased = isTimeBased;
    }

    public static final List<String> CANONICAL_ORDER =
        Arrays.asList("R1","L1","R2","L2","R3","L3");
}
