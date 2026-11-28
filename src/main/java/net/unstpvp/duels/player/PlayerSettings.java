package net.unstpvp.duels.player;

public record PlayerSettings(boolean spectators, boolean requests, boolean sounds, boolean particles) {
    public static PlayerSettings defaults() {
        return new PlayerSettings(true, true, true, true);
    }
}
