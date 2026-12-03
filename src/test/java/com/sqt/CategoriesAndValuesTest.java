package com.sqt;

import static com.sqt.TestSupport.dice;
import static com.sqt.TestSupport.playGame;
import static com.sqt.TestSupport.players;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.sqt.ScoreSheet.Category;
import com.sqt.TestSupport.ConsoleCapture;
import com.sqt.TestSupport.GameScript;

/**
 * Requirement 3 - Categories and values (10p):
 * scores are counted correctly per category and into the total, and each category can be used only once.
 */
@DisplayName("3. Categories and values")
class CategoriesAndValuesTest {

    private ScoreSheet sheet;
    private ConsoleCapture console;

    @BeforeEach
    void setUp() {
        console = new ConsoleCapture();
        sheet = new ScoreSheet();
    }

    @AfterEach
    void restoreConsole() {
        console.close();
    }

    @Nested
    @DisplayName("Single use of categories")
    class SingleUse {

        @ParameterizedTest(name = "{0} can be used only once")
        @EnumSource(Category.class)
        void everyCategoryCanBeUsedOnlyOnce(Category category) {
            int first = sheet.score(category, dice(6, 6, 6, 6, 6));
            int totalAfterFirst = sheet.getCurrentScore();

            assertTrue(first >= 0, "First use must be accepted");
            assertTrue(sheet.isCategoryUsed(category));
            assertEquals(-1, sheet.score(category, dice(6, 6, 6, 6, 6)), "Second use must be rejected with -1");
            assertEquals(totalAfterFirst, sheet.getCurrentScore(), "A rejected score must not change the total");
        }

        @Test
        @DisplayName("a category scored with 0 points is still used")
        void zeroScoreConsumesCategory() {
            assertEquals(0, sheet.score(Category.SIXES, dice(1, 2, 3, 4, 5)));

            assertTrue(sheet.isCategoryUsed(Category.SIXES));
            assertEquals(-1, sheet.score(Category.SIXES, dice(6, 6, 6, 6, 6)),
                    "A category scored with 0 must not be scorable again");
            assertEquals(0, sheet.getCurrentScore());
        }

        @Test
        @DisplayName("a new score sheet has all 13 categories unused")
        void newSheetHasNoUsedCategories() {
            assertEquals(13, Category.values().length);
            for (Category category : Category.values()) {
                assertFalse(sheet.isCategoryUsed(category), category + " should be unused");
            }
            assertEquals(0, sheet.getCurrentScore());
        }

        @Test
        @DisplayName("in a game, choosing a used category asks again and the turn continues")
        void usedCategoryIsRefusedInGame() {
            Player[] players = players(1);
            // Turn 1: ONES. Turn 2: tries ONES again (refused), then TWOS. Turn 3: exit.
            playGame(1L, players, new GameScript().score(1).line("3").line("1").line("2").exit());

            ScoreSheet playerSheet = players[0].getScoreSheet();
            assertEquals(1, console.count("Category already used!"));
            assertTrue(playerSheet.isCategoryUsed(Category.ONES));
            assertTrue(playerSheet.isCategoryUsed(Category.TWOS));
        }

        @Test
        @DisplayName("cancelling the category selection returns to the menu without scoring")
        void cancelledScoringDoesNotUseCategory() {
            Player[] players = players(1);
            Game game = playGame(1L, players, new GameScript().line("3").line("").exit());

            assertTrue(console.output().contains("Canceled category selection..."));
            assertEquals(1, game.getRound(), "Turn must continue after cancelling");
            for (Category category : Category.values()) {
                assertFalse(players[0].getScoreSheet().isCategoryUsed(category));
            }
        }
    }

    @Nested
    @DisplayName("Score values and totals")
    class Totals {

        @Test
        @DisplayName("total score is the sum of all category scores")
        void totalAccumulates() {
            sheet.score(Category.ONES, dice(1, 1, 1, 2, 3));            // 3
            sheet.score(Category.FIVES, dice(5, 5, 1, 2, 3));           // 10
            sheet.score(Category.SMALL_STRAIGHT, dice(1, 2, 3, 4, 6));  // 30
            sheet.score(Category.LARGE_STRAIGHT, dice(2, 3, 4, 5, 6));  // 40
            sheet.score(Category.CHANCE, dice(6, 6, 5, 5, 4));          // 26

            assertEquals(109, sheet.getCurrentScore());
            assertEquals(109, TestSupport.sumOfCategoryScores(sheet), "Printed category scores must add up to the total");
        }

        @Test
        @DisplayName("a sheet with the best result in every category totals 340")
        void perfectSheetTotal() {
            sheet.score(Category.ONES, dice(1, 1, 1, 1, 1));             // 5
            sheet.score(Category.TWOS, dice(2, 2, 2, 2, 2));             // 10
            sheet.score(Category.THREES, dice(3, 3, 3, 3, 3));           // 15
            sheet.score(Category.FOURS, dice(4, 4, 4, 4, 4));            // 20
            sheet.score(Category.FIVES, dice(5, 5, 5, 5, 5));            // 25
            sheet.score(Category.SIXES, dice(6, 6, 6, 6, 6));            // 30
            sheet.score(Category.THREE_OF_A_KIND, dice(6, 6, 6, 6, 6)); // 30
            sheet.score(Category.FOUR_OF_A_KIND, dice(6, 6, 6, 6, 6));  // 30
            sheet.score(Category.FULL_HOUSE, dice(6, 6, 6, 5, 5));      // 25
            sheet.score(Category.SMALL_STRAIGHT, dice(1, 2, 3, 4, 6));  // 30
            sheet.score(Category.LARGE_STRAIGHT, dice(2, 3, 4, 5, 6));  // 40
            sheet.score(Category.YAHTZEE, dice(6, 6, 6, 6, 6));         // 50
            sheet.score(Category.CHANCE, dice(6, 6, 6, 6, 6));          // 30

            // Fails while the FULL_HOUSE bug exists (25 points missing)
            assertEquals(340, sheet.getCurrentScore());
        }

        @Test
        @DisplayName("score sheet shows 'Unused' for unused and the score for used categories")
        void scoreSheetDisplay() {
            sheet.score(Category.CHANCE, dice(1, 2, 3, 4, 5));
            String text = sheet.toString();

            assertTrue(text.matches("(?s).*13\\s+CHANCE\\s+15.*"), "CHANCE should show 15");
            assertTrue(text.matches("(?s).*1\\s+ONES\\s+Unused.*"), "ONES should show Unused");
            assertTrue(text.contains("Total: 15"));
        }
    }

    @Nested
    @DisplayName("Choosing a category")
    class CategorySelection {

        @ParameterizedTest(name = "input {0} selects category number {0}")
        @ValueSource(ints = { 1, 2, 7, 12, 13 })
        void categoryNumbersMapToEnumOrder(int number) {
            assertEquals(Category.values()[number - 1], PlayerInput.parseScoringCategory(String.valueOf(number)));
        }

        @ParameterizedTest(name = "input \"{0}\" is not a category")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "0", "14", "-1", "abc", "1.5" })
        void invalidCategoryInputIsRejected(String input) {
            assertNull(PlayerInput.parseScoringCategory(input));
        }

        @Test
        @DisplayName("first and last category: 1 = ONES, 13 = CHANCE")
        void categoryBoundaries() {
            assertEquals(Category.ONES, PlayerInput.parseScoringCategory("1"));
            assertEquals(Category.CHANCE, PlayerInput.parseScoringCategory(" 13 "));
        }
    }
}
