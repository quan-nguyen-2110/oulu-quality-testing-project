package com.sqt;

import java.util.HashSet;
import java.util.Scanner;
import java.util.Set;

import com.sqt.ScoreSheet.Category;

public class PlayerInput {

    private final Scanner scanner;

    /**
     * Constructs a new PlayerInput that utilizes the given {@code scanner} for reading the player's input.
     * @param scanner Scanner used for reading input
     */
    public PlayerInput(Scanner scanner) {
        this.scanner = scanner;
    }

    /**
     * Get a selection of dice to reroll based on player's input.
     * @return set of integers representing the selected dice.  
     * If player cancels the reroll (selects nothing), then empty set is returned.
     */
    public Set<Integer> getDiceToReroll() {
        while (true) {
            String input = scanner.nextLine().trim();
            Set<Integer> result = parseRerollSelection(input);

            if (result != null) {
                return result;
            }

            System.out.println("Invalid input. Try again.");
        }
    }

    /**
     * Attempts to parse the given {@code input} 
     * to create a set representing the reroll selection.
     * 
     * @param input String representing the reroll selection
     * @return Set of integers representing selected dice (can be empty if nothing is selected) 
     * or null if {@code input} is invalid
     */
    static Set<Integer> parseRerollSelection(String input) {

        if (input.isEmpty()) {
            return Set.of();
        }

        Set<Integer> selected = new HashSet<>();

        for (String token : input.split("[\\s,]+")) {
            try {
                int number = Integer.parseInt(token);

                if (number < 1 || number > 5) {
                    return null;
                }

                if (!selected.add(number)) {
                    return null;
                }
            } catch (NumberFormatException e) {
                return null;
            }
        }

        return selected;
    }

    /**
     * Get an int value representing the menu choice based on player input.
     * @return value representing chosen menu option
     */
    public int getMenuChoice() {
        while (true) {
            System.out.print("Select action by choosing a number: ");
            String line = scanner.nextLine().trim();

            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input.");
            }
        }
    }

    /**
     * Get a scoring category based on player input.
     * @return Selected category or null if selection was cancelled
     */
    public Category getScoringCategory() {

        while (true) {
            System.out.print("Selected category: ");
            String line = scanner.nextLine();

            if (line.trim().isEmpty()) {
                System.out.println("Canceled category selection...");
                return null;
            }

            Category category = parseScoringCategory(line);
            if (category != null) {
                return category;
            }

            System.out.println("Invalid input.");
        }
    }

    /**
     * Attempts to parse the {@code input} to get a scoring category.
     * @param input Input representing the chosen category
     * @return Chosen category or null if input is invalid or empty
     */
    static Category parseScoringCategory(String input) {
        if (input == null || input.trim().isEmpty()) {
            return null;
        }

        try {
            int choice = Integer.parseInt(input.trim());
            // Category choices are presented to the player in the order they are declared in the enum
            if (choice >= 1 && choice <= Category.values().length) {
                return Category.values()[choice - 1];
            }
        } catch (NumberFormatException e) {
            // Invalid input
        }

        return null;
    }

    /**
     * Wait for nextLine()
     */
    public void getEnter() {
        scanner.nextLine();
    }
}
