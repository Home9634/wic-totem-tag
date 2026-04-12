package me.home4.heartseries.wictotemtag.game;

import org.bukkit.Location;
import org.bukkit.util.Vector;

import java.util.List;

public class Arena {
    private final Location center;
    private final MapLayout layout;
    private boolean inUse = false;

    public Arena(Location center, MapLayout layout) {
        this.center = center;
        this.layout = layout;
    }

    public Location getTeam1Spawn(int index) {
        Location loc = center.clone().add(layout.getTeam1Offsets().get(index));
        loc.setYaw(layout.getTeam1Yaw());
        return loc;
    }

    public Location getTeam2Spawn(int index) {
        Location loc = center.clone().add(layout.getTeam2Offsets().get(index));
        loc.setYaw(layout.getTeam2Yaw());
        return loc;
    }

    public Location getTotemSpawn(int index) {
        return center.clone().add(layout.getTotemOffsets().get(index));
    }

    public MapLayout getLayout() { return layout; }
    public boolean isInUse() { return inUse; }
    public void setInUse(boolean inUse) { this.inUse = inUse; }

    public Location getCenter() { return center; }
}
