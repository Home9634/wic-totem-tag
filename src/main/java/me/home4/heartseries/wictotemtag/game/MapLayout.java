package me.home4.heartseries.wictotemtag.game;

import org.bukkit.util.Vector;

import java.util.List;

public class MapLayout {
    private final String name;
    private final List<Vector> team1Offsets;
    private final List<Vector> team2Offsets;
    private final List<Vector> totemOffsets;

    private final float team1Yaw;
    private final float team2Yaw;

    public MapLayout(String name, List<Vector> t1, float yaw1, List<Vector> t2, float yaw2, List<Vector> totems) {
        this.name = name;
        this.team1Offsets = t1;
        this.team2Offsets = t2;
        this.team1Yaw = yaw1;
        this.team2Yaw = yaw2;
        this.totemOffsets = totems;
    }

    public List<Vector> getTeam1Offsets() { return team1Offsets; }
    public List<Vector> getTeam2Offsets() { return team2Offsets; }
    public List<Vector> getTotemOffsets() { return totemOffsets; }

    public float getTeam1Yaw() {
        return team1Yaw;
    }

    public float getTeam2Yaw() {
        return team2Yaw;
    }
}
