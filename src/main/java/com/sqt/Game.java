package com.sqt;

import java.util.Random;
import java.util.Set;

import com.sqt.ScoreSheet.Category;

public class Game {

    private final Random rng;
    private final long seed;
    private final PlayerInput playerInput;
    private final Player[] players;
    private final Die[] dice = new Die[5];
    private final int maxRound = Category.values().length;

    private int round = 0;
    private int availableRerolls = 2;
    private boolean gameStopped = false;

    /**
     * Creates a new game.
     * @param seed Seed for initializing the randomness
     * @param playerInput For reading player input
     * @param players Players of the game
     */
    public Game(long seed, PlayerInput playerInput, Player[] players) {
        
        this.seed = seed;
        this.playerInput = playerInput;
        rng = new Random(seed);
        this.players = players;

        for (int i = 0; i < dice.length; i++) {
            dice[i] = new Die();
        }
    }

    public Die[] getDice() {
        return dice;
    }

    public int getRound() {
        return round;
    }

    /**
     * Get the number of reroll available for a turn
     * @return the number of reroll available for a turn
     */
    public int getAvailableRerolls() {
        return availableRerolls;
    }

    /**
     * Starts the game of yahtzee.
     * The game will run until the player(s) complete or exit the game.
     */
    public void startGame() {

        System.out.println("[DEBUG]: Started game with seed: " + seed);

        while (round < maxRound && !gameStopped) {
            round++;
            for (Player player : players) {
                System.out.println("=============================");
                System.out.println("Round " + round + " of " + maxRound + ". Player " + player.getNumber() + "'s turn");
                System.out.println("=============================");
                if (gameStopped) {
                    break;
                }
                playTurn(player);
            }
        }

        System.out.println("=============================");
        System.out.println("Game Over!");
        System.out.println("=============================");

        for (Player player : players) {
            System.out.println("Player "+ player.getNumber() + "'s final score: "
                    + player.getScoreSheet().getCurrentScore());

            System.out.println(player.getScoreSheet());
            System.out.println();
        }
    }

    private void playTurn(Player player) {

        rollDice(dice);
        availableRerolls = 2;
        boolean turnComplete = false;

        while (!turnComplete) {

            System.out.println("Dice:");
            System.out.println(Die.getASCIIDice(dice));
            printMenu();

            int choice = playerInput.getMenuChoice();
            switch (choice) {
                case 0:
                    gameStopped = true;
                    turnComplete = true;
                    break;

                case 1:
                    handleReroll(dice);
                    break;

                case 2:
                    viewScore(player);
                    break;

                case 3:
                    turnComplete = handleScoring(player);
                    break;

                default:
                    System.out.println("Invalid input.");
                    break;
            }
        }
    }

    private void rollDice(Die[] dice) {
        for(int i = 0; i < dice.length - 1; i++) {
            roll(dice[i]);
        }
    }

    private void roll(Die die) {
        die.setValue(rng.nextInt(1, 7));
    }

    private void handleReroll(Die[] dice) {

        System.out.println("--------------------------------");

        if (availableRerolls <= 0) {
            System.out.println("Out of rerolls!");
            System.out.println("--------------------------------");
            return;
        }

        System.out.println("Select which dice to reroll.");
        System.out.println("Example: 1 3 5 will reroll D1, D3 and D5.");
        System.out.println("Press enter without inputting any numbers to reroll zero dice.");

        Set<Integer> selected = playerInput.getDiceToReroll();

        if (selected.isEmpty()) {
            System.out.println("Canceled reroll...");
            System.out.println("--------------------------------");
            return;
        }

        reroll(dice, selected);

        System.out.println("--------------------------------");
    }

    private void reroll(Die[] dice, Set<Integer> selected) {
        for (int number : selected) {
            roll(dice[number - 1]);
        }
        availableRerolls--;
    }
    
    private boolean handleScoring(Player player) {

        printScoreSheet(player);
        System.out.println("Select a scoring category by choosing a number.");
        System.out.println("Press Enter without input to cancel.");

        while (true) {

            Category category = playerInput.getScoringCategory();
            if (category == null) {
                return false;
            }

            int score = player.getScoreSheet().score(category, dice);
            if (score >= 0) {
                System.out.println("--------------------------------");
                return true;
            }
        }
    }

    private void printMenu() {
        System.out.println("Available Actions:");
        System.out.println(String.format("%-5d %s", 0, "Exit Game"));
        System.out.println(String.format("%-5d %s", 1, "Select Dice To Reroll"));
        System.out.println(String.format("%-5d %s", 2, "View Score Sheet"));
        System.out.println(String.format("%-5d %s", 3, "Select Scoring Category"));
        System.out.println("--------------------------------");
    }

    private void viewScore(Player player) {
        printScoreSheet(player);
        System.out.println("Press Enter to continue...");
        playerInput.getEnter();
    }

    private void printScoreSheet(Player player) {
        System.out.println("--------------------------------");
        System.out.println(player.getScoreSheet());
        System.out.println("--------------------------------");
    }
}
