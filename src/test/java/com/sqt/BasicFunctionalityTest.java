package com.sqt;

import static com.sqt.TestSupport.playGame;
import static com.sqt.TestSupport.players;
import static com.sqt.TestSupport.values;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.sqt.ScoreSheet.Category;
import com.sqt.TestSupport.ConsoleCapture;
import com.sqt.TestSupport.GameScript;

/**
 * Requirement 1 - Basic functionality (10p):
 * 1-4 players can play, turn mechanism, rolls and rerolls.
 */
@DisplayName("1. Basic functionality")
class BasicFunctionalityTest {

    private static final long SEED = 42L;
    private ConsoleCapture console;

    @BeforeEach
    void captureConsole() {
        console = new ConsoleCapture();
    }

    @AfterEach
    void restoreConsole() {
        console.close();
    }

    /** Extracts the (round, player) pairs from the "Round r of 13. Player p's turn" headers. */
    private List<int[]> turnHeaders() {
        Matcher m = Pattern.compile("Round (\\d+) of 13\\. Player (\\d+)'s turn").matcher(console.output());
        List<int[]> turns = new ArrayList<>();
        while (m.find()) {
            turns.add(new int[] { Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)) });
        }
        return turns;
    }

    @Nested
    @DisplayName("Number of players")
    class NumberOfPlayers {

        @ParameterizedTest(name = "{0} player(s) can play a complete game")
        @ValueSource(ints = { 1, 2, 3, 4 })
        void oneToFourPlayersCanCompleteAGame(int playerCount) {
            Player[] players = players(playerCount);

            Game game = assertDoesNotThrow(
                    () -> playGame(SEED, players, new GameScript().completeGame(playerCount)));

            assertEquals(13, game.getRound(), "Game must end after 13 rounds");
            for (Player player : players) {
                for (Category category : Category.values()) {
                    assertTrue(player.getScoreSheet().isCategoryUsed(category),
                            "Player " + player.getNumber() + " should have used " + category);
                }
            }
        }

        @ParameterizedTest(name = "player count {0} is accepted")
        @ValueSource(strings = { "1", "4" })
        void validPlayerCountBoundariesAreAccepted(String input) {
            assertEquals(Integer.parseInt(input), Main.selectPlayerCount(new Scanner(input + "\n")));
        }

        @Test
        @DisplayName("player counts 0, 5 and non-numeric are rejected until a valid count is given")
        void invalidPlayerCountsAreRejected() {
            int count = Main.selectPlayerCount(new Scanner("0\n5\nabc\n-1\n3\n"));

            assertEquals(3, count, "First valid count after the invalid ones must be returned");
            assertEquals(4, console.count("Invalid input. Choose between 1-4 players."),
                    "Each invalid count must be rejected with a message");
        }

        @Test
        @DisplayName("each player has an independent score sheet")
        void playersHaveSeparateScoreSheets() {
            Player[] players = players(2);
            // Round 1: player 1 scores CHANCE, player 2 scores ONES, then player 1 exits in round 2
            playGame(SEED, players, new GameScript().score(13).score(1).exit());

            ScoreSheet first = players[0].getScoreSheet();
            ScoreSheet second = players[1].getScoreSheet();
            assertNotSame(first, second);
            assertTrue(first.isCategoryUsed(Category.CHANCE));
            assertFalse(first.isCategoryUsed(Category.ONES), "Player 2's choice must not leak into player 1's sheet");
            assertTrue(second.isCategoryUsed(Category.ONES));
            assertFalse(second.isCategoryUsed(Category.CHANCE), "Player 1's choice must not leak into player 2's sheet");
        }
    }

    @Nested
    @DisplayName("Turn mechanism")
    class TurnMechanism {

        @Test
        @DisplayName("players take turns in order 1..4 in every one of the 13 rounds")
        void fourPlayersTakeTurnsInOrder() {
            playGame(SEED, players(4), new GameScript().completeGame(4));

            List<int[]> turns = turnHeaders();
            assertEquals(13 * 4, turns.size(), "Exactly 13 rounds x 4 players turns must be played");
            for (int i = 0; i < turns.size(); i++) {
                assertEquals(i / 4 + 1, turns.get(i)[0], "Wrong round number for turn " + i);
                assertEquals(i % 4 + 1, turns.get(i)[1], "Wrong player for turn " + i);
            }
        }

        @Test
        @DisplayName("game does not start a 14th round")
        void noFourteenthRound() {
            playGame(SEED, players(1), new GameScript().completeGame(1));

            assertFalse(console.output().contains("Round 14"), "A 14th round must never be played");
            assertTrue(console.output().contains("Game Over!"));
        }

        @Test
        @DisplayName("turn ends only after a category is scored")
        void turnEndsAfterScoring() {
            Player[] players = players(2);
            // Player 1 rerolls and views the score sheet (turn continues), then scores; player 2 exits
            playGame(SEED, players, new GameScript().reroll(1).viewScoreSheet().score(13).exit());

            List<int[]> turns = turnHeaders();
            assertEquals(1, turns.get(0)[1]);
            assertEquals(2, turns.get(1)[1], "After scoring the turn must pass to player 2");
            assertTrue(players[0].getScoreSheet().isCategoryUsed(Category.CHANCE));
        }

        @ParameterizedTest(name = "menu choice {0} is rejected and the turn continues")
        @ValueSource(strings = { "4", "-1" })
        void outOfRangeMenuChoiceIsRejected(String choice) {
            // Valid menu options are 0..3, so 4 and -1 are the first invalid values (BVA)
            Player[] players = players(1);
            Game game = playGame(SEED, players, new GameScript().line(choice).score(13).exit());

            assertEquals(1, console.count("Invalid input."), "Menu choice " + choice + " must be rejected");
            assertTrue(players[0].getScoreSheet().isCategoryUsed(Category.CHANCE),
                    "Player must still be able to finish the turn after an invalid menu choice");
            assertEquals(2, game.getRound(), "The rejected choice must not end the game or skip the turn");
        }

        @Test
        @DisplayName("exiting stops the game and no other player gets a turn")
        void exitStopsTheGame() {
            Player[] players = players(2);
            Game game = playGame(SEED, players, new GameScript().exit());

            assertEquals(1, game.getRound(), "Game must stop in round 1");
            assertEquals(0, players[1].getScoreSheet().getCurrentScore());
            assertTrue(console.output().contains("Game Over!"));
        }

        /**
         * BUG: after player 1 exits, Game.startGame() still prints the header
         * "Round 1 of 13. Player 2's turn" before checking gameStopped.
         */
        @Test
        @DisplayName("after exiting, the next player's turn must not be announced (BUG)")
        void exitDoesNotAnnounceNextPlayersTurn() {
            playGame(SEED, players(2), new GameScript().exit());

            assertFalse(console.output().contains("Player 2's turn"),
                    "The game was exited by player 1, but 'Player 2's turn' was still announced");
        }
    }

    @Nested
    @DisplayName("Rolls and rerolls")
    class RollsAndRerolls {

        /** Snapshot of the dice right after the first roll of the game. */
        private int[] diceAfterFirstRoll(long seed) {
            return values(playGame(seed, players(1), new GameScript().exit()).getDice());
        }

        @Test
        @DisplayName("a game uses exactly five dice")
        void gameHasFiveDice() {
            assertEquals(5, new Game(SEED, new GameScript().toPlayerInput(), players(1)).getDice().length);
        }

        @Test
        @DisplayName("every rolled die shows a value between 1 and 6")
        void rolledValuesAreInRange() {
            for (long seed = 0; seed < 50; seed++) {
                for (int value : diceAfterFirstRoll(seed)) {
                    assertTrue(value >= 1 && value <= 6, "Seed " + seed + " produced die value " + value);
                }
            }
        }

        /**
         * BUG: Game.rollDice() loops with {@code i < dice.length - 1}, so the fifth die is
         * never rolled at the start of a turn. It keeps its previous value (1 in the first turn).
         */
        @Test
        @DisplayName("all five dice are rolled at the start of a turn (BUG: die 5 is never rolled)")
        void allFiveDiceAreRolledAtStartOfTurn() {
            for (int die = 0; die < 5; die++) {
                Set<Integer> seen = new HashSet<>();
                for (long seed = 0; seed < 50; seed++) {
                    seen.add(diceAfterFirstRoll(seed)[die]);
                }
                assertTrue(seen.size() > 1,
                        "Die " + (die + 1) + " showed only " + seen + " over 50 different seeds - it is not being rolled");
            }
        }

        @Test
        @DisplayName("a reroll changes only the selected dice")
        void rerollChangesOnlySelectedDice() {
            boolean selectedDiceChanged = false;
            for (long seed = 0; seed < 20; seed++) {
                int[] before = diceAfterFirstRoll(seed);
                int[] after = values(playGame(seed, players(1), new GameScript().reroll(2, 4).exit()).getDice());

                assertEquals(before[0], after[0], "Die 1 was not selected but changed (seed " + seed + ")");
                assertEquals(before[2], after[2], "Die 3 was not selected but changed (seed " + seed + ")");
                assertEquals(before[4], after[4], "Die 5 was not selected but changed (seed " + seed + ")");
                selectedDiceChanged |= before[1] != after[1] || before[3] != after[3];
            }
            assertTrue(selectedDiceChanged, "Selected dice 2 and 4 never changed in 20 rerolls");
        }

        @Test
        @DisplayName("rerolling all five dice (dice 1 and 5 = index boundaries) works")
        void rerollAllFiveDice() {
            Game game = playGame(SEED, players(1), new GameScript().reroll(1, 2, 3, 4, 5).exit());

            assertEquals(1, game.getAvailableRerolls());
            for (int value : values(game.getDice())) {
                assertTrue(value >= 1 && value <= 6);
            }
        }

        @Test
        @DisplayName("an empty reroll selection cancels without using a reroll")
        void emptyRerollDoesNotConsumeReroll() {
            Game game = playGame(SEED, players(1), new GameScript().line("1").line("").exit());

            assertEquals(2, game.getAvailableRerolls());
            assertArrayEquals(diceAfterFirstRoll(SEED), values(game.getDice()), "Cancelled reroll must not change dice");
            assertTrue(console.output().contains("Canceled reroll..."));
        }
    }
}
