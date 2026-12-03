package com.sqt;

import static com.sqt.TestSupport.dice;
import static com.sqt.TestSupport.playGame;
import static com.sqt.TestSupport.players;
import static com.sqt.TestSupport.values;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Scanner;
import java.util.Set;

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
 * Reliability (test plan 2.3.1): invalid input is rejected without corrupting state,
 * complete games always end consistently, and a new game starts from a clean state.
 */
@DisplayName("4. Reliability and input handling")
class ReliabilityTest {

    private ConsoleCapture console;

    @BeforeEach
    void captureConsole() {
        console = new ConsoleCapture();
    }

    @AfterEach
    void restoreConsole() {
        console.close();
    }

    @Nested
    @DisplayName("Reroll selection parsing (ECP / BVA)")
    class RerollParsing {

        @Test
        @DisplayName("empty input means 'reroll nothing'")
        void emptySelection() {
            assertEquals(Set.of(), PlayerInput.parseRerollSelection(""));
        }

        @Test
        @DisplayName("single die, boundaries 1 and 5, all dice, comma and space separators")
        void validSelections() {
            assertEquals(Set.of(1), PlayerInput.parseRerollSelection("1"));
            assertEquals(Set.of(5), PlayerInput.parseRerollSelection("5"));
            assertEquals(Set.of(1, 2, 3, 4, 5), PlayerInput.parseRerollSelection("1 2 3 4 5"));
            assertEquals(Set.of(1, 3, 5), PlayerInput.parseRerollSelection("1,3, 5"));
        }

        @ParameterizedTest(name = "\"{0}\" is rejected")
        @ValueSource(strings = { "0", "6", "-1", "1 1", "1 2 3 4 5 6", "a", "1 x", "2.5" })
        void invalidSelections(String input) {
            assertNull(PlayerInput.parseRerollSelection(input));
        }
    }

    @Nested
    @DisplayName("Console input loops retry until valid input")
    class InputLoops {

        @Test
        void menuChoiceRetriesOnNonNumbers() {
            PlayerInput input = new PlayerInput(new Scanner("abc\n\n 3 \n"));
            assertEquals(3, input.getMenuChoice());
            assertEquals(2, console.count("Invalid input."));
        }

        @Test
        void scoringCategoryRetriesThenAccepts() {
            PlayerInput input = new PlayerInput(new Scanner("0\n14\nx\n13\n"));
            assertEquals(Category.CHANCE, input.getScoringCategory());
            assertEquals(3, console.count("Invalid input."));
        }

        @Test
        void diceSelectionRetriesThenAccepts() {
            PlayerInput input = new PlayerInput(new Scanner("7\n2 2\n 2 4 \n"));
            assertEquals(Set.of(2, 4), input.getDiceToReroll());
            assertEquals(2, console.count("Invalid input. Try again."));
        }
    }

    @Nested
    @DisplayName("Rejected actions do not change the game state")
    class RejectedActions {

        @Test
        @DisplayName("invalid menu choices, invalid selections and cancellations leave dice, rerolls and sheet unchanged")
        void rejectedActionsKeepState() {
            long seed = 3L;
            int[] diceBefore = values(playGame(seed, players(1), new GameScript().exit()).getDice());

            GameScript script = new GameScript();
            for (int i = 0; i < 20; i++) {
                script.line("9").line("-1").line("abc")    // invalid menu choices
                      .line("1").line("")                   // cancelled reroll
                      .line("3").line("");                  // cancelled scoring
            }
            Player[] players = players(1);
            Game game = playGame(seed, players, script.exit());

            assertArrayEquals(diceBefore, values(game.getDice()), "Dice changed by rejected actions");
            assertEquals(2, game.getAvailableRerolls(), "Rerolls used by rejected actions");
            assertEquals(0, players[0].getScoreSheet().getCurrentScore());
            assertEquals(1, game.getRound());
        }

        @Test
        @DisplayName("with 2 players, rejected actions keep the current player and both score sheets unchanged")
        void rejectedActionsInMultiPlayerGame() {
            long seed = 5L;
            // Reference: P1 scores CHANCE, P2 scores CHANCE, P1 exits in round 2
            Player[] reference = players(2);
            playGame(seed, reference, new GameScript().score(13).score(13).exit());
            int outputOfReference = console.output().length();

            // Same game, but player 2 makes rejected actions before scoring
            GameScript script = new GameScript().score(13);
            for (int i = 0; i < 10; i++) {
                script.line("9").line("abc")                 // invalid menu choices
                      .line("1").line("")                    // cancelled reroll
                      .line("1").line("6")                   // invalid dice selection ...
                      .line("")                              // ... then cancelled
                      .line("3").line("14").line("");        // invalid category, then cancelled
            }
            Player[] players = players(2);
            playGame(seed, players, script.score(13).exit());

            for (int i = 0; i < 2; i++) {
                assertEquals(reference[i].getScoreSheet().toString(), players[i].getScoreSheet().toString(),
                        "Player " + (i + 1) + "'s score sheet was changed by player 2's rejected actions");
            }
            String output = console.output().substring(outputOfReference);
            assertFalse(output.contains("Category already used!"),
                    "CHANCE used by player 1 must still be free for player 2");
            assertEquals(1, output.split("Round 1 of 13\\. Player 2's turn", -1).length - 1,
                    "Rejected actions must not end or repeat player 2's turn");
            assertTrue(output.contains("Round 2 of 13. Player 1's turn"),
                    "After player 2 scores, the turn must pass to player 1 in round 2");
        }

        @Test
        @DisplayName("100 attempts to reuse a category never change the total")
        void repeatedReuseOfCategory() {
            ScoreSheet sheet = new ScoreSheet();
            sheet.score(Category.CHANCE, dice(1, 2, 3, 4, 5));

            for (int i = 0; i < 100; i++) {
                assertEquals(-1, sheet.score(Category.CHANCE, dice(6, 6, 6, 6, 6)));
            }
            assertEquals(15, sheet.getCurrentScore());
        }
    }

    @Nested
    @DisplayName("Complete games")
    class CompleteGames {

        @Test
        @DisplayName("20 seeded complete games (1-4 players) end consistently")
        void twentyCompleteGames() {
            for (long seed = 1; seed <= 20; seed++) {
                int playerCount = (int) (seed % 4) + 1;
                Player[] players = players(playerCount);

                Game game = playGame(seed, players, new GameScript().completeGame(playerCount));

                assertEquals(13, game.getRound(), "seed " + seed);
                for (Player player : players) {
                    ScoreSheet sheet = player.getScoreSheet();
                    for (Category category : Category.values()) {
                        assertTrue(sheet.isCategoryUsed(category), "seed " + seed + ": " + category + " unused");
                    }
                    assertEquals(TestSupport.sumOfCategoryScores(sheet), sheet.getCurrentScore(),
                            "seed " + seed + ": total differs from sum of categories");
                }
            }
        }

        @Test
        @DisplayName("the same seed and input reproduce the same game")
        void sameSeedIsReproducible() {
            Player[] first = players(2);
            Player[] second = players(2);
            playGame(99L, first, new GameScript().completeGame(2));
            playGame(99L, second, new GameScript().completeGame(2));

            for (int i = 0; i < 2; i++) {
                assertEquals(first[i].getScoreSheet().toString(), second[i].getScoreSheet().toString());
            }
        }
    }

    @Nested
    @DisplayName("Main menu (system level)")
    class MainMenu {

        private InputStream originalIn;

        @BeforeEach
        void saveStdIn() {
            originalIn = System.in;
        }

        @AfterEach
        void restoreStdIn() {
            System.setIn(originalIn);
        }

        private void runMain(String input) {
            System.setIn(new ByteArrayInputStream(input.getBytes()));
            assertDoesNotThrow(() -> Main.main(new String[0]));
        }

        @Test
        @DisplayName("invalid menu input is rejected and 0 exits")
        void invalidMenuInputThenExit() {
            runMain("x\n2\n0\n");
            assertEquals(2, console.count("Invalid input! Select option from below..."));
            assertTrue(console.output().contains("Exiting yahtzee!"));
        }

        @Test
        @DisplayName("a new game after the first one starts with a fresh score sheet")
        void restartStartsFresh() {
            // Game 1: 1 player scores CHANCE (>= 5 points) then exits. Game 2: exits at once. Then quit.
            runMain("1\n1\n3\n13\n0\n" + "1\n1\n0\n" + "0\n");

            String out = console.output();
            String secondGame = out.substring(out.lastIndexOf("Game Over!"));
            assertTrue(secondGame.contains("Player 1's final score: 0"), "Score leaked into the new game");
        }

        @Test
        @DisplayName("end of input exits gracefully")
        void endOfInputExits() {
            runMain("");
            assertTrue(console.output().contains("Input suspended. Exiting game..."));
        }
    }

    @Nested
    @DisplayName("Die")
    class DieTests {

        @Test
        void newDieShowsOne() {
            assertEquals(1, new Die().getValue());
        }

        @Test
        void asciiDiceShowsAllFaces() {
            String ascii = Die.getASCIIDice(dice(1, 2, 3, 4, 5, 6));
            for (int i = 1; i <= 6; i++) {
                assertTrue(ascii.contains("D" + i));
            }
            assertEquals(6, ascii.lines().count(), "Header line + 5 lines per die face");
        }

        @ParameterizedTest(name = "value {0} cannot be drawn")
        @ValueSource(ints = { 0, 7 })
        void invalidValueCannotBeDrawn(int value) {
            assertThrows(IllegalStateException.class, () -> Die.getASCIIDice(dice(value)));
        }
    }
}
