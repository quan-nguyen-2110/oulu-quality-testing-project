package com.sqt;

import static com.sqt.TestSupport.dice;
import static com.sqt.TestSupport.playGame;
import static com.sqt.TestSupport.players;
import static com.sqt.TestSupport.values;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.sqt.ScoreSheet.Category;
import com.sqt.TestSupport.ConsoleCapture;
import com.sqt.TestSupport.GameScript;

/**
 * Requirement 2 - Game rules (25p):
 * every score category, number of rerolls, sum of dots and calculation after rerolls.
 * Each category is tested with qualifying and non-qualifying dice (ECP) and at its
 * boundaries (BVA), e.g. exactly three of a kind vs. two of a kind.
 */
@DisplayName("2. Game rules")
class GameRulesTest {

    private static final long SEED = 7L;
    private ConsoleCapture console;

    @BeforeEach
    void captureConsole() {
        console = new ConsoleCapture();
    }

    @AfterEach
    void restoreConsole() {
        console.close();
    }

    private static int scoreOnFreshSheet(Category category, String diceValues) {
        return new ScoreSheet().score(category, dice(diceValues));
    }

    @Nested
    @DisplayName("Upper section: ones .. sixes = sum of the matching dice")
    class UpperSection {

        @ParameterizedTest(name = "{0} with [{1}] scores {2}")
        @CsvSource({
                "ONES,   1 1 2 3 4, 2",
                "ONES,   2 3 4 5 6, 0",
                "ONES,   1 1 1 1 1, 5",
                "TWOS,   2 2 2 5 6, 6",
                "TWOS,   1 3 4 5 6, 0",
                "THREES, 3 1 3 6 3, 9",
                "THREES, 1 2 4 5 6, 0",
                "FOURS,  4 4 1 2 3, 8",
                "FOURS,  1 1 1 1 1, 0",
                "FIVES,  5 5 5 5 1, 20",
                "FIVES,  6 6 6 6 6, 0",
                "SIXES,  6 1 2 3 4, 6",
                "SIXES,  1 2 3 4 6, 6",
                "SIXES,  6 6 6 6 6, 30",
                "SIXES,  1 2 3 4 5, 0",
        })
        void upperSectionScoresSumOfMatchingDice(Category category, String diceValues, int expected) {
            assertEquals(expected, scoreOnFreshSheet(category, diceValues),
                    category + " with [" + diceValues + "]");
        }
    }

    /**
     * BUG: ScoreSheet.scoreOfAKind() uses {@code counts[value] > kind} instead of {@code >=}.
     * Exactly three (or four) equal dice therefore score 0.
     */
    @Nested
    @DisplayName("Three / four of a kind = sum of all dice")
    class OfAKind {

        @ParameterizedTest(name = "{0} with [{1}] scores {2}")
        @CsvSource({
                "THREE_OF_A_KIND, 3 3 3 1 2, 12",   // exactly three (boundary) - BUG
                "THREE_OF_A_KIND, 1 6 2 6 6, 21",   // exactly three, not adjacent - BUG
                "THREE_OF_A_KIND, 4 4 4 4 1, 17",
                "THREE_OF_A_KIND, 5 5 5 5 5, 25",
                "THREE_OF_A_KIND, 2 2 1 1 3, 0",    // only pairs
                "THREE_OF_A_KIND, 1 2 3 4 5, 0",
                "FOUR_OF_A_KIND,  2 2 2 2 5, 13",   // exactly four (boundary) - BUG
                "FOUR_OF_A_KIND,  6 6 6 6 6, 30",
                "FOUR_OF_A_KIND,  3 3 3 1 2, 0",    // only three
        })
        void ofAKindScoresSumOfAllDice(Category category, String diceValues, int expected) {
            assertEquals(expected, scoreOnFreshSheet(category, diceValues),
                    category + " with [" + diceValues + "]");
        }
    }

    /**
     * BUG: ScoreSheet.scoreFullHouse() checks {@code >= 2} before {@code else if >= 3}.
     * A count of three already satisfies the first condition, so "three" is never set
     * and a full house can never score.
     */
    @Nested
    @DisplayName("Full house = 25")
    class FullHouse {

        @ParameterizedTest(name = "[{0}] scores {1}")
        @CsvSource({
                "3 3 3 2 2, 25",   // BUG
                "2 5 2 5 5, 25",   // mixed order - BUG
                "3 3 3 3 2, 0",    // four + one
                "2 2 3 3 4, 0",    // two pairs
                "1 2 3 4 5, 0",
        })
        void fullHouse(String diceValues, int expected) {
            assertEquals(expected, scoreOnFreshSheet(Category.FULL_HOUSE, diceValues),
                    "FULL_HOUSE with [" + diceValues + "]");
        }
    }

    @Nested
    @DisplayName("Small straight = 30, large straight = 40")
    class Straights {

        @ParameterizedTest(name = "{0} with [{1}] scores {2}")
        @CsvSource({
                "SMALL_STRAIGHT, 1 2 3 4 6, 30",
                "SMALL_STRAIGHT, 2 3 4 5 2, 30",
                "SMALL_STRAIGHT, 6 5 4 3 1, 30",   // unordered
                "SMALL_STRAIGHT, 1 2 3 4 5, 30",   // a large straight also contains a small one
                "SMALL_STRAIGHT, 1 2 3 5 6, 0",    // gap breaks the streak
                "SMALL_STRAIGHT, 1 1 2 2 3, 0",
                "LARGE_STRAIGHT, 1 2 3 4 5, 40",
                "LARGE_STRAIGHT, 6 2 5 3 4, 40",
                "LARGE_STRAIGHT, 1 2 3 4 6, 0",
                "LARGE_STRAIGHT, 2 3 4 5 5, 0",
        })
        void straights(Category category, String diceValues, int expected) {
            assertEquals(expected, scoreOnFreshSheet(category, diceValues),
                    category + " with [" + diceValues + "]");
        }
    }

    /**
     * BUG: ScoreSheet.scoreYahtzee() compares {@code dice[1]} with dice 2..5,
     * so the first die is never checked and e.g. [2,1,1,1,1] scores 50.
     */
    @Nested
    @DisplayName("Yahtzee = 50")
    class Yahtzee {

        @ParameterizedTest(name = "[{0}] scores {1}")
        @CsvSource({
                "1 1 1 1 1, 50",
                "6 6 6 6 6, 50",
                "1 1 1 1 2, 0",    // last die differs
                "1 2 1 1 1, 0",    // second die differs
                "2 1 1 1 1, 0",    // first die differs - BUG
        })
        void yahtzee(String diceValues, int expected) {
            assertEquals(expected, scoreOnFreshSheet(Category.YAHTZEE, diceValues),
                    "YAHTZEE with [" + diceValues + "]");
        }
    }

    @Nested
    @DisplayName("Chance = sum of dots")
    class Chance {

        @ParameterizedTest(name = "[{0}] scores {1}")
        @CsvSource({
                "1 1 1 1 1, 5",    // minimum
                "6 6 6 6 6, 30",   // maximum
                "1 2 3 4 6, 16",
        })
        void chanceIsSumOfAllDice(String diceValues, int expected) {
            assertEquals(expected, scoreOnFreshSheet(Category.CHANCE, diceValues));
        }
    }

    @Nested
    @DisplayName("Rerolls and dice handling in a game")
    class RerollRules {

        @Test
        @DisplayName("two rerolls are allowed per turn, the third is refused")
        void onlyTwoRerollsPerTurn() {
            GameScript script = new GameScript().reroll(1).reroll(1).rerollWhenNoneLeft().exit();

            Game game = assertDoesNotThrow(() -> playGame(SEED, players(1), script));

            assertEquals(0, game.getAvailableRerolls());
            assertEquals(1, console.count("Out of rerolls!"), "Third reroll must be refused");
            assertEquals(2, console.count("Select which dice to reroll."), "Only two dice selections may be asked");
        }

        @Test
        @DisplayName("each reroll uses exactly one reroll")
        void rerollCounterDecrements() {
            assertEquals(1, playGame(SEED, players(1), new GameScript().reroll(3).exit()).getAvailableRerolls());
            assertEquals(0, playGame(SEED, players(1), new GameScript().reroll(3).reroll(1, 5).exit()).getAvailableRerolls());
        }

        @Test
        @DisplayName("rerolls are reset to two at the start of each turn")
        void rerollsResetEachTurn() {
            GameScript script = new GameScript()
                    .reroll(1).reroll(2).score(13)   // turn 1: both rerolls used
                    .reroll(3).exit();               // turn 2: one reroll used

            assertEquals(1, playGame(SEED, players(1), script).getAvailableRerolls());
        }

        @Test
        @DisplayName("invalid reroll selections are rejected without using a reroll")
        void invalidRerollSelectionDoesNotConsumeReroll() {
            GameScript script = new GameScript().line("1")
                    .line("0").line("6").line("1 1").line("abc")   // rejected selections
                    .line("2")                                     // valid selection
                    .exit();

            Game game = playGame(SEED, players(1), script);

            assertEquals(4, console.count("Invalid input. Try again."));
            assertEquals(1, game.getAvailableRerolls(), "Only the valid selection may use a reroll");
        }

        @Test
        @DisplayName("score is calculated from the dice after the rerolls")
        void scoreUsesRerolledDice() {
            // Same seed => same dice. First game only rerolls, second rerolls and scores CHANCE.
            int[] afterRerolls = values(playGame(SEED, players(1),
                    new GameScript().reroll(1, 2, 3, 4, 5).reroll(1, 3).exit()).getDice());

            Player[] players = players(1);
            playGame(SEED, players, new GameScript().reroll(1, 2, 3, 4, 5).reroll(1, 3).score(13).exit());

            assertEquals(Arrays.stream(afterRerolls).sum(), players[0].getScoreSheet().getCurrentScore(),
                    "CHANCE must be the sum of the dice shown after the rerolls " + Arrays.toString(afterRerolls));
        }

        @Test
        @DisplayName("sum of dots in a game equals the CHANCE score")
        void sumOfDotsMatchesChance() {
            int[] firstRoll = values(playGame(SEED, players(1), new GameScript().exit()).getDice());

            Player[] players = players(1);
            playGame(SEED, players, new GameScript().score(13).exit());

            assertEquals(Arrays.stream(firstRoll).sum(), players[0].getScoreSheet().getCurrentScore());
        }
    }
}
