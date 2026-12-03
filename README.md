# Simplified Yahtzee 

This is just a quick overview. For game description and rules refer to the Simplified_Yahtzee_description found in Moodle (tab: "1. Software Quality"). 

## Pre-requisites:
- JDK 17+ 
  - Check using ```java --version```
- Maven 3+
  - Check using ```mvn -version```
- Visual Studio Code is recommended. Other IDEs work as well, but you need to find out how to run tests on them.

## How to play:
- The game is played via a command-line interace (CLI) on a single PC by running the Java application
- Inputs are given using a combination of number keys and enter. Simply follow the printed instructions at each stage.

### Rules:
- 1-4 Players
- 13 rounds (one for each scoring category)
- 5 six sided dice
- Players take turns rolling dice and the game ends when all players have used their scoring categories
- Each category can be used once even if score would be 0
- Player can choose to reroll selected dice up to 2 times per round  
  
## Testing tips
- Create your tests inside the ```test``` folder. It is recommended to follow the same folder structure with your tests as the program itself.
- Name your test classes with following patterns:
  - ```**/Test*.java``` - *includes all of its subdirectories and all Java filenames that start with “Test”*.
  - ```**/*Test.java``` - *includes all of its subdirectories and all Java filenames that end with “Test”*.
  - ```**/*Tests.java``` - *includes all of its subdirectories and all Java filenames that end with “Tests”*.
  -  ```**/*TestCase.java``` - *includes all of its subdirectories and all Java filenames that end with “TestCase”*.
  - [Maven Surefire Plugin](https://maven.apache.org/surefire/maven-surefire-plugin/examples/inclusion-exclusion.html) scans for these by default so follow to avoid issues with finding the tests.

- Install [Extension Pack for Java](https://marketplace.visualstudio.com/items?itemName=vscjava.vscode-java-pack) if using Visual Studio Code.
  - Or alternatively run tests via Maven in your CLI:
    - ```mvn test``` - run all tests
    - ```mvn -Dtest=TestClass test``` - run tests inside TestClass
    - ```mvn -Dtest=TestClass#mytest test```run mytest from TestClass
    - See surefire [documentation](https://maven.apache.org/surefire/maven-surefire-plugin/examples/single-test.html) for more filters

- See code examples provided in Moodle.

### Useful links:
- [Testing Java with Visual Studio Code](https://code.visualstudio.com/docs/java/java-testing)
- [JUnit Overview](https://docs.junit.org/6.1.3/overview.html)
- [Writing Tests using JUnit](https://docs.junit.org/6.1.3/writing-tests/intro.html)


## Troubleshooting / technical support
- Jesse.Jaaskelainen@oulu.fi (Slack: @jesse.​jaaskelainen)
- Juuso.Anttila@oulu.fi (Slack: @juuso.​anttila)
  - You can message us in Slack, via email, or in Moodle.
  - Or come to the exercises.

---

# Simplified Yahtzee – Phase 2 Test Report

Author: Duc Quan Nguyen (2605141) · Software Quality and Testing 2026

## 1. Test suite

The tests are in `src/test/java/com/sqt/`. The game source code (`src/main`) was **not modified**.

| Test class | Covers | Tests | Failing (= bugs) |
|---|---|---|---|
| `BasicFunctionalityTest` | Req. 1: 1–4 players, turn order, 13 rounds, exit, rolls and rerolls | 19 | 2 |
| `GameRulesTest` | Req. 2: all 13 score categories, reroll limit, sum of dots, scoring after rerolls | 53 | 6 |
| `CategoriesAndValuesTest` | Req. 3: single use of categories, zero scores, totals, category selection | 34 | 1 |
| `ReliabilityTest` | Plan 2.3.1: invalid input, 100 rejected actions, 20 complete games, restart, `Main` menu, `Die` | 24 | 0 |
| `PerformanceTest` | Plan 2.3.3: 3 × 200 timed actions (p95 ≤ 100 ms, max ≤ 250 ms), full 4-player game | 7 | 0 |
| `TestSupport` | Helpers: `dice(3,3,3,2,2)`, scripted input (`GameScript`), console capture | – | – |
| `TestExample` | Provided example | 1 | 0 |
| **Total** | | **138** | **9** |

Design notes:
- **Scoring:** scoring rules are unit-tested with fixed dice values. Parameterised tests (`@CsvSource`) check each category with qualifying dice, non-qualifying dice and boundary values (for example exactly 3 vs. exactly 2 of a kind).
- **Game flow:** game-flow tests run the real `Game` with a fixed seed and a scripted `Scanner`. To check rerolls, the dice are compared with a second run that uses the same seed, so the tests don't rely on particular random values.
- **Console output:** console output is captured, so tests can check messages (e.g. "Out of rerolls!") and the test log stays clean.
- **Failing tests:** the 9 failing tests are intentional. They expect the correct behaviour, so each failure is evidence of a bug. Surefire is set to `testFailureIgnore` so the coverage report is still generated.

How to run (JDK 17+, Maven 3+):

```
mvn clean test
```

The coverage report is written to `target/site/jacoco/index.html`.

## 2. Test coverage (JaCoCo)

The HTML report is included in the zip at `target/site/jacoco/index.html`.

| Class | Line coverage | Branch coverage |
|---|---|---|
| Game | 108/108 (100 %) | 31/31 (100 %) |
| ScoreSheet | 84/86 (98 %) | 57/60 (95 %) |
| PlayerInput | 48/48 (100 %) | 24/24 (100 %) |
| Die | 24/24 (100 %) | 13/13 (100 %) |
| Main | 40/41 (98 %) | 11/11 (100 %) |
| Player | 6/6 (100 %) | – |
| **Total** | **324/327 (99.1 %)** | **136/139 (97.8 %)** |

The plan's targets (≥ 90 % lines, ≥ 85 % branches) are met. The remaining uncovered code cannot be reached:
- `ScoreSheet` lines 142–143 and 147–148 (`three = true; … return 25;`) can never run because of Bug 2 below.
- The enum `switch` in `ScoreSheet.score` has a compiler-generated default branch that no input can reach.
- `Main` line 6 is the implicit constructor of a class that only has static methods.

## 3. Found bugs

### Bug 1 – Three / Four of a Kind needs one die more than the rule (ScoreSheet.java:115)
- **What:** `scoreOfAKind` checks `counts[value] > kind` instead of `>= kind`.
- **How it occurs:** [3,3,3,1,2] in THREE_OF_A_KIND scores **0** instead of 12. [2,2,2,2,5] in FOUR_OF_A_KIND scores **0** instead of 13. Four equal dice do score Three of a Kind, so only the exact-count boundary fails.
- **Why it is a bug:** the category requires *at least* three (four) equal dice. A roll with exactly three equal dice is the most common way to qualify, and it loses all its points.
- **Tests:** `GameRulesTest.ofAKindScoresSumOfAllDice` [1], [2], [7].

### Bug 2 – Full House can never score (ScoreSheet.java:139–145)
- **What:** the loop does `if (count >= 2) two = true; else if (count >= 3) three = true;`. A count of 3 already matches the first condition, so `three` is never set to true.
- **How it occurs:** [3,3,3,2,2] and [2,5,2,5,5] score **0** instead of 25. JaCoCo confirms that `three = true` and `return 25` are never executed.
- **Why it is a bug:** a full house (three of one value and two of another) must give 25 points. As written, the category is always worth 0.
- **Tests:** `GameRulesTest.fullHouse` [1], [2], and `CategoriesAndValuesTest.perfectSheetTotal` (a sheet with the best result in every category totals 315 instead of 340; the missing 25 is the full house).

### Bug 3 – Yahtzee ignores the first die (ScoreSheet.java:193–194)
- **What:** `scoreYahtzee` compares `dice[1]` with `dice[1..4]`, so `dice[0]` is never compared with anything.
- **How it occurs:** [2,1,1,1,1] scores **50** instead of 0. A real Yahtzee such as [1,1,1,1,1] does score 50 correctly.
- **Why it is a bug:** Yahtzee requires all five dice to be equal. A player gets 50 points for only four of a kind.
- **Tests:** `GameRulesTest.yahtzee` [5].

### Bug 4 – The fifth die is never rolled at the start of a turn (Game.java:128)
- **What:** `rollDice` loops with `i < dice.length - 1`, so only dice 1–4 are rolled.
- **How it occurs:** over 50 different seeds, die 5 always shows **1** after the first roll, because a new `Die` starts at 1. In later turns it keeps whatever value it had at the end of the previous turn, and it changes only if the player rerolls it.
- **Why it is a bug:** each turn must start by rolling all five dice. A stuck, predictable die distorts every category, for example making ONES easier and blocking a Yahtzee of sixes on the first roll.
- **Tests:** `BasicFunctionalityTest.allFiveDiceAreRolledAtStartOfTurn`.

### Bug 5 (minor) – Next player's turn is announced after the game is exited (Game.java:66–71)
- **What:** `startGame` prints the header "Round r of 13. Player p's turn" *before* it checks `gameStopped`.
- **How it occurs:** in a 2-player game, player 1 chooses 0 (Exit Game). The console then shows "Round 1 of 13. Player 2's turn", followed immediately by "Game Over!".
- **Why it is a bug:** the output tells the player that a turn starts which never happens. The game state itself is correct (player 2 doesn't play), so this is low severity.
- **Tests:** `BasicFunctionalityTest.exitDoesNotAnnounceNextPlayersTurn`.

## 4. Changes to the original test plan

| Plan (Phase 1) | Final implementation | Reason |
|---|---|---|
| Inject or stub the random source (R6, 2.3.2) | No refactoring. Used `Game`'s `seed` parameter plus a scripted `Scanner`. Scoring is tested directly with constructed `Die` objects. | The source code should not be modified, and the seed already makes games reproducible. |
| PIT mutation testing, ≥ 75 % mutation score | **Not run.** Instead, the planned mutations are targeted directly by tests: the `>=kind` boundary, 2 vs. 3 rerolls, die index boundaries 1 and 5, the used-category guard, total accumulation, straight length and the full-house condition. | PIT needs a fully passing test suite to start, and this suite intentionally keeps 9 failing tests as bug evidence. |
| JMH micro-benchmarks | `System.nanoTime()` over 3 batches × 200 actions, checked against p95 ≤ 100 ms and max ≤ 250 ms, plus `@Timeout` for a full 4-player game | Simpler, and enough for the plan's gate. Console output is captured, so rendering is not measured. |
| Maven Failsafe for integration tests | All tests run with Surefire | Integration tests are fast; one runner is simpler. |
| Player count 0–5 (BVA) at game level | Tested on `Main.selectPlayerCount` | Validation lives in `Main`; `Game` accepts any array. |
| xUnit.net / BenchmarkDotNet / Coverlet (named in plan 2.3.2–2.3.3) | JUnit 5 / `System.nanoTime` / JaCoCo | Those names were leftovers in the plan; the project is Java. |
| Exit gate "100 % of critical tests pass" | Not met | 9 critical tests fail because of Bugs 1–5. |
| 20 scripted complete games, ≥ 100 rejected actions | Done as planned (`ReliabilityTest`) | – |

## 5. Other comments
- **Open question:** whether a Yahtzee (e.g. [4,4,4,4,4]) should also count as a Full House is not defined in the README, so it is not tested.
- **Unvalidated input to `Die.setValue`:** it accepts any value. A value outside 1–6 makes the scoring methods throw `ArrayIndexOutOfBoundsException`, and `Die.getASCIIDice` throws `IllegalStateException` (this is tested). This cannot happen through the game itself, so it is reported as a robustness note, not a bug.
