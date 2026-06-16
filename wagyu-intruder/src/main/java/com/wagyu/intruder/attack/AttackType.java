package com.wagyu.intruder.attack;

public enum AttackType {
    SNIPER("Sniper", "Single payload set, iterates through positions one at a time"),
    BATTERING_RAM("Battering Ram", "Single payload set, same payload in all positions"),
    PITCHFORK("Pitchfork", "Multiple payload sets, parallel iteration"),
    CLUSTER_BOMB("Cluster Bomb", "Multiple payload sets, all combinations");

    private final String displayName;
    private final String description;

    AttackType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
