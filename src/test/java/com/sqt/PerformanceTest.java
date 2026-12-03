package com.sqt;

import static com.sqt.TestSupport.dice;
import static com.sqt.TestSupport.playGame;
import static com.sqt.TestSupport.players;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.sqt.ScoreSheet.Category;
import com.sqt.TestSupport.ConsoleCapture;
import com.sqt.TestSupport.GameScript;

/**
 * Performance efficiency (test plan 2.3.3): core actions must respond without noticeable delay.
 * Gate from the plan: p95 <= 100 ms and max <= 250 ms over 3 batches of >= 200 actions.
 * Console output is captured so that terminal rendering is not measured.
 */
@DisplayName("5. Performance")
class PerformanceTest {

    private static final long P95_LIMIT_NANOS = TimeUnit.MILLISECONDS.toNanos(100);
    private static final long MAX_LIMIT_NANOS = TimeUnit.MILLISECONDS.toNanos(250);
    private static final int ACTIONS_PER_BATCH = 200;

    private ConsoleCapture console;

    @BeforeEach
    void captureConsole() {
        console = new ConsoleCapture();
    }

    @AfterEach
    void restoreConsole() {
        console.close();
    }

    private static void assertWithinGate(long[] durations) {
        long[] sorted = durations.clone();
        Arrays.sort(sorted);
        long p95 = sorted[(int) Math.ceil(sorted.length * 0.95) - 1];
        long max = sorted[sorted.length - 1];
        assertTrue(p95 <= P95_LIMIT_NANOS, "p95 was " + p95 / 1_000_000.0 + " ms");
        assertTrue(max <= MAX_LIMIT_NANOS, "max was " + max / 1_000_000.0 + " ms");
    }

    @RepeatedTest(value = 3, name = "scoring batch {currentRepetition} of 3")
    void scoringActionsAreFast() {
        Category[] categories = Category.values();
        long[] durations = new long[ACTIONS_PER_BATCH];

        for (int i = 0; i < ACTIONS_PER_BATCH; i++) {
            ScoreSheet sheet = new ScoreSheet();
            Die[] dice = dice(1 + i % 6, 2, 3, 4, 1 + (i * 5) % 6);
            long start = System.nanoTime();
            sheet.score(categories[i % categories.length], dice);
            durations[i] = System.nanoTime() - start;
        }

        assertWithinGate(durations);
    }

    @RepeatedTest(value = 3, name = "turn batch {currentRepetition} of 3")
    void turnsWithRerollsAreFast() {
        long[] durations = new long[ACTIONS_PER_BATCH];

        for (int i = 0; i < ACTIONS_PER_BATCH; i++) {
            GameScript turn = new GameScript().reroll(1, 2, 3, 4, 5).reroll(2).score(13).exit();
            long start = System.nanoTime();
            playGame(i, players(1), turn);
            durations[i] = System.nanoTime() - start;
        }

        assertWithinGate(durations);
    }

    @Test
    @Timeout(5)
    @DisplayName("a complete 4-player game finishes well within 5 seconds")
    void completeFourPlayerGameIsFast() {
        assertDoesNotThrow(() -> playGame(1L, players(4), new GameScript().completeGame(4)));
    }

    /** Boundary scenarios from the plan (2.3.3.2): 1/4 players, 0/5 dice selected, rounds 1 and 13. */
    static Stream<Arguments> boundaryScenarios() {
        return Stream.of(
                Arguments.of("1 player, round 1, 0 dice selected", 1,
                        new GameScript().line("1").line("").score(13).exit()),
                Arguments.of("1 player, round 1, 5 dice selected", 1,
                        new GameScript().reroll(1, 2, 3, 4, 5).score(13).exit()),
                Arguments.of("4 players, round 1", 4,
                        new GameScript().score(13).score(13).score(13).score(13).exit()),
                Arguments.of("1 player, rounds 1-13", 1,
                        new GameScript().completeGame(1)),
                Arguments.of("4 players, rounds 1-13", 4,
                        new GameScript().completeGame(4)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("boundaryScenarios")
    @DisplayName("boundary scenarios stay within the gate (200 runs each)")
    void boundaryScenariosAreFast(String scenario, int playerCount, GameScript script) {
        long[] durations = new long[ACTIONS_PER_BATCH];

        for (int i = 0; i < ACTIONS_PER_BATCH; i++) {
            Player[] players = players(playerCount);
            long start = System.nanoTime();
            playGame(i, players, script);
            durations[i] = System.nanoTime() - start;
        }

        // Each run contains one or more actions, so timing the whole run is stricter than timing one action
        assertWithinGate(durations);
    }

    @Test
    @DisplayName("scoring the 13th (last) category is as fast as the first")
    void scoringLastCategoryIsFast() {
        Category[] categories = Category.values();
        long[] durations = new long[ACTIONS_PER_BATCH];

        for (int i = 0; i < ACTIONS_PER_BATCH; i++) {
            ScoreSheet sheet = new ScoreSheet();
            for (int c = 0; c < categories.length - 1; c++) {
                sheet.score(categories[c], dice(1, 2, 3, 4, 5));
            }
            long start = System.nanoTime();
            sheet.score(categories[categories.length - 1], dice(6, 6, 6, 6, 6));
            durations[i] = System.nanoTime() - start;
        }

        assertWithinGate(durations);
    }
}
