package com.example.agentdemo.ui.demo.settings;

/** How long each box in the timeline stays before the next one appears. The model runs at full speed. */
public enum Pace {
    SLOW("Slow", 1.6),
    NORMAL("Normal", 1.0),
    FAST("Fast", 0.35);

    private final String label;
    private final double factor;

    Pace(String label, double factor) {
        this.label = label;
        this.factor = factor;
    }

    public String label() {
        return label;
    }

    /** Multiplies the estimated reading time of each box. */
    public double factor() {
        return factor;
    }
}
