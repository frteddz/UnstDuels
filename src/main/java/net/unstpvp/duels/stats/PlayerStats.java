package net.unstpvp.duels.stats;

import java.util.UUID;

public final class PlayerStats {
    private final UUID uuid;
    private int wins;
    private int losses;
    private int kills;
    private int deaths;
    private int playTime;

    public PlayerStats(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID uuid() {
        return uuid;
    }

    public int wins() {
        return wins;
    }

    public int losses() {
        return losses;
    }

    public int kills() {
        return kills;
    }

    public int deaths() {
        return deaths;
    }

    public int playTime() {
        return playTime;
    }

    public void win() {
        wins++;
    }

    public void lose() {
        losses++;
    }

    public void kill() {
        kills++;
    }

    public void death() {
        deaths++;
    }

    public void addPlayTime(int seconds) {
        playTime += seconds;
    }

    public void winCount(int value) {
        wins = value;
    }

    public void lossCount(int value) {
        losses = value;
    }

    public void killCount(int value) {
        kills = value;
    }

    public void deathCount(int value) {
        deaths = value;
    }

    public void playTime(int value) {
        playTime = value;
    }

    public void reset() {
        wins = 0;
        losses = 0;
        kills = 0;
        deaths = 0;
        playTime = 0;
    }

    public double kd() {
        return deaths == 0 ? kills : (double) kills / deaths;
    }
}
