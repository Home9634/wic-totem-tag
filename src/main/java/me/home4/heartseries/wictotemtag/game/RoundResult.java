package me.home4.heartseries.wictotemtag.game;

public enum RoundResult {
    WIN("§a[W]"), LOSS("§c[L]"), TIE("§e[T]"), EMPTY("§8[ ]");

    private final String icon;
    RoundResult(String icon) { this.icon = icon; }
    public String getIcon() { return icon; }
}