package com.sqt;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Shared helpers for the test suite: controlled dice, scripted player input
 * and captured console output.
 */
final class TestSupport {

    private TestSupport() {}

    /** Creates dice with the given face values, e.g. {@code dice(3, 3, 3, 2, 2)}. */
    static Die[] dice(int... values) {
        Die[] dice = new Die[values.length];
        for (int i = 0; i < values.length; i++) {
            dice[i] = new Die();
            dice[i].setValue(values[i]);
        }
        return dice;
    }

    /** Parses a space separated list such as "3 3 3 2 2" (used by @CsvSource tests). */
    static Die[] dice(String values) {
        return dice(Arrays.stream(values.trim().split("\\s+")).mapToInt(Integer::parseInt).toArray());
    }

    static int[] values(Die[] dice) {
        return Arrays.stream(dice).mapToInt(Die::getValue).toArray();
    }

    static Player[] players(int count) {
        Player[] players = new Player[count];
        for (int i = 0; i < count; i++) {
            players[i] = new Player(i + 1);
        }
        return players;
    }

    /** Runs a game with a fixed seed and scripted input, returning the game for inspection. */
    static Game playGame(long seed, Player[] players, GameScript script) {
        Game game = new Game(seed, script.toPlayerInput(), players);
        game.startGame();
        return game;
    }

    /**
     * Sum of the category scores printed by {@link ScoreSheet#toString()}.
     * Used to cross-check that the total equals the sum of the individual categories.
     */
    static int sumOfCategoryScores(ScoreSheet sheet) {
        Matcher m = Pattern.compile("(?m)^\\d+\\s+[A-Z_]+\\s+(-?\\d+)\\s*$").matcher(sheet.toString());
        int sum = 0;
        while (m.find()) {
            sum += Integer.parseInt(m.group(1));
        }
        return sum;
    }

    /**
     * Fluent builder for the console input of a game. Each method appends the
     * keystrokes a player would type for one menu action.
     */
    static final class GameScript {

        private final StringBuilder input = new StringBuilder();

        /** Menu 3 + category number (1 = ONES ... 13 = CHANCE). */
        GameScript score(int categoryNumber) {
            return line("3").line(String.valueOf(categoryNumber));
        }

        /** Menu 1 + selection of dice (1-based) to reroll. */
        GameScript reroll(int... diceNumbers) {
            String selection = Arrays.stream(diceNumbers).mapToObj(String::valueOf).collect(Collectors.joining(" "));
            return line("1").line(selection);
        }

        /** Menu 1 when no rerolls are left: the game must not ask for a dice selection. */
        GameScript rerollWhenNoneLeft() {
            return line("1");
        }

        GameScript viewScoreSheet() {
            return line("2").line("");
        }

        GameScript exit() {
            return line("0");
        }

        /** Every player scores category {@code round} in every round, i.e. a complete game. */
        GameScript completeGame(int playerCount) {
            for (int round = 1; round <= 13; round++) {
                for (int p = 0; p < playerCount; p++) {
                    score(round);
                }
            }
            return this;
        }

        GameScript line(String text) {
            input.append(text).append('\n');
            return this;
        }

        PlayerInput toPlayerInput() {
            return new PlayerInput(new Scanner(input.toString()));
        }

        Scanner toScanner() {
            return new Scanner(input.toString());
        }

        @Override
        public String toString() {
            return input.toString();
        }
    }

    /** Redirects System.out so tests can assert on the console output and keep the log clean. */
    static final class ConsoleCapture implements AutoCloseable {

        private final PrintStream original = System.out;
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        ConsoleCapture() {
            System.setOut(new PrintStream(buffer, true));
        }

        String output() {
            return buffer.toString();
        }

        int count(String text) {
            String out = output();
            int count = 0;
            for (int i = out.indexOf(text); i >= 0; i = out.indexOf(text, i + text.length())) {
                count++;
            }
            return count;
        }

        @Override
        public void close() {
            System.setOut(original);
        }
    }
}
