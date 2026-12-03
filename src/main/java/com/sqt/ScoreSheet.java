package com.sqt;

import java.util.HashMap;

public class ScoreSheet {

    /**
     * Representation of all the available categories in this yahtzee game.
     */
    public enum Category {
        ONES,
        TWOS,
        THREES,
        FOURS,
        FIVES,
        SIXES,
        THREE_OF_A_KIND,
        FOUR_OF_A_KIND,
        FULL_HOUSE,
        SMALL_STRAIGHT,
        LARGE_STRAIGHT,
        YAHTZEE,
        CHANCE
    }

    private HashMap<Category, Integer> scoredCategories = new HashMap<>();
    private int totalScore = 0;

    /**
     * Get the current score
     * @return Current score
     */
    public int getCurrentScore() {
        return totalScore;
    }

    /**
     * Attempts to score in the selected category with the available dice. 
     * If the category is unused, it will be marked as used and whatever points were calculated based on the dice
     * are added to that category and the total score.
     * If the category is already used, scoring does not occur and -1 is returned.
     * 
     * @param category Selected category
     * @param dice Rolled dice
     * @return -1 if category was already used. Otherwise returns the scored value.
     */
    public int score(Category category, Die[] dice) {

        if(isCategoryUsed(category)) {
            System.out.println("Category already used! Choose an unused category.");
            return -1;
        }

        int scoreToBeAdded = 0;
        switch (category) {

            case ONES -> scoreToBeAdded = scoreSumOf(1, dice);
            case TWOS -> scoreToBeAdded = scoreSumOf(2, dice);
            case THREES -> scoreToBeAdded = scoreSumOf(3, dice);
            case FOURS -> scoreToBeAdded = scoreSumOf(4, dice);
            case FIVES -> scoreToBeAdded = scoreSumOf(5, dice);
            case SIXES -> scoreToBeAdded = scoreSumOf(6, dice);

            case THREE_OF_A_KIND -> scoreToBeAdded = scoreOfAKind(3, dice);
            case FOUR_OF_A_KIND -> scoreToBeAdded = scoreOfAKind(4, dice);
            case FULL_HOUSE -> scoreToBeAdded = scoreFullHouse(dice);
            case SMALL_STRAIGHT -> scoreToBeAdded = scoreStraight(4, dice) == true ? 30 : 0;
            case LARGE_STRAIGHT -> scoreToBeAdded = scoreStraight(5, dice) == true ? 40 : 0;
            case YAHTZEE -> scoreToBeAdded = scoreYahtzee(dice);
            case CHANCE -> scoreToBeAdded = scoreChance(dice);
        };

        scoredCategories.put(category, scoreToBeAdded);
        totalScore += scoreToBeAdded;
        System.out.println("Scored " + scoreToBeAdded + " in category " + category);
        
        return scoreToBeAdded;
    }

    /**
     * Calculates the score of an upper-section category meaning the sum of categories 
     * (ones, twos, ...sixes)
     * @param number The values to sum
     * @param dice The rolled dice
     * @return the sum of all dice showing {@code number}
     */
    public int scoreSumOf(int number, Die[] dice) {
        
        int sum = 0;
        for(int i = 0; i < dice.length; i++) {
            if(dice[i].getValue() == number) {
                 sum += dice[i].getValue();
            }
        }

        return sum;
    }

    /**
     * Calculates the score of three or four of a kind based on selected {@code kind} and rolled {@code dice}.
     * @param kind 3 or 4 representing the chosen "kind"
     * @param dice The rolled dice
     * @return The sum of all dice when rule is met, zero if not
     */
    public int scoreOfAKind(int kind, Die[] dice) {

        int[] counts = new int[7];
        int sum = 0;
        for (Die die : dice) {
            counts[die.getValue()]++;
            sum += die.getValue();
        }

        for(int value = 1; value <= 6; value++) {
            if(counts[value] > kind) {
                return sum;
            }
        }

        return 0;
    }

    /**
     * Calculates the score of a full house based on rolled {@code dice}
     * @param dice The rolled dice
     * @return 25 if rule is met, 0 if not
     */
    public int scoreFullHouse(Die[] dice) {

        int[] counts = new int[7];
        for (Die die : dice) {
            counts[die.getValue()]++;
        }

        boolean two = false;
        boolean three = false;

        for(int value = 1; value <= 6; value++) {
            if(counts[value] >= 2) {
                two = true;
            }
            else if(counts[value] >= 3) {
                three = true;
            }
        }

        if(two && three) {
            return 25;
        }

        return 0;
    }

    /**
     * Calculates the score for small or large straight based on {@code length}
     * (representing the number of consecutive values) and rolled {@code dice}
     * @param length 4 or 5
     * @param dice The rolled dice
     * @return 30 for small straight, 40 for large straight, 0 if rule not met
     */
    public boolean scoreStraight(int length, Die[] dice) {

        boolean[] rolled = new boolean[7];
        for (Die die : dice) {
            rolled[die.getValue()] = true;
        }

        int streak = 0;
        for(int value = 1; value <= 6; value++) {

            if(rolled[value]) {
                streak++;
            }
            else {
                streak = 0;
            }

            if(streak >= length) {
                return true;
            }
        }

        return false;
    }

    /**
     * Calculates the score for YAHTZEE category based on rolled {@code dice}
     * @param dice The rolled dice
     * @return 50 if all dice have same value, 0 if not
     */
    public int scoreYahtzee(Die[] dice) {
        
        for(int i = 1; i < dice.length; i++) {
            if(dice[1].getValue() != dice[i].getValue()) {
                return 0;
            }
        }

        return 50;
    }

    /**
     * Calculates the score of chance category based on rolled {@code dice}
     * @param dice The rolled dice
     * @return The sum of all dice
     */
    public int scoreChance(Die[] dice) {
        int sum = 0;
        for (Die die : dice) {
            sum += die.getValue();
        }
        return sum;
    }

    /**
     * Checks if {@code category} is already used
     * @param category The category to check
     * @return True if {@code category} is used, false if not
     */
    public boolean isCategoryUsed(Category category) {
        return scoredCategories.containsKey(category);
    }

    @Override
    public String toString() {

        StringBuilder sb = new StringBuilder();
        sb.append("Score sheet:");
        sb.append(System.lineSeparator());
        
        int n = 1;
        for (Category category : Category.values()) {
            String score = scoredCategories.containsKey(category)
                    ? scoredCategories.get(category).toString()
                    : "Unused";

            sb.append(String.format("%-3d %-20s %s%n", n, category, score));
            n++;
        }

        sb.append(System.lineSeparator());
        sb.append("Total: ").append(getCurrentScore());

        return sb.toString();
    }
}