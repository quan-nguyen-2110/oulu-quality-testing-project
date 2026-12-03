package com.sqt;

public class Player {
    
    private final int number;
    private final ScoreSheet scoreSheet;

    /**
     * Creates a new player
     * @param number Number of the player
     */
    public Player(int number) {
        this.number = number;
        this.scoreSheet = new ScoreSheet();
    }

    /**
     * Get the player's scoresheet
     * @return The player's scoresheet
     */
    public ScoreSheet getScoreSheet() {
        return scoreSheet;
    }

    /**
     * Get the player's number
     * @return The player's number
     */
    public int getNumber() {
        return number;
    }
}
