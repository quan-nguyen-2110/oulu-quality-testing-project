package com.sqt;

import java.util.Scanner;
import java.util.NoSuchElementException;

public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);
        PlayerInput input = new PlayerInput(scanner);
        boolean running = true;

        System.out.println("WELCOME TO YAHTZEE");
        System.out.println("========================");

        while (running) {

            System.out.println("Enter 1 to start a new game");
            System.out.println("Enter 0 to exit");
            System.out.print("Selected: ");

            try {
                String choice = scanner.nextLine();
                switch (choice) {

                    case "0":
                        running = false;
                        System.out.println("Exiting yahtzee!");
                        break;

                    case "1":
                        int playerCount = selectPlayerCount(scanner);
                        Player[] players = new Player[playerCount];
                        for(int i = 0; i < players.length; i++) {
                            players[i] = new Player(i + 1);
                        }

                        Game yahtzeeGame = new Game(System.nanoTime(), input, players);
                        yahtzeeGame.startGame();
                        break;

                    default:
                        System.out.println();
                        System.out.println("Invalid input! Select option from below...");
                        break;
                }

            } catch (NoSuchElementException e) {
                System.out.println();
                System.out.println("Input suspended. Exiting game...");
                running = false;
            }
        }
    }

    /**
     * Read how many players a game should have
     * @param scanner
     * @return number of players selected
     */
    public static int selectPlayerCount(Scanner scanner) {

        System.out.println("Select how many players (1-4)");

        while (true) {
            System.out.print("Selected: ");
            String line = scanner.nextLine().trim();

            try {
                int count = Integer.parseInt(line);
                if (count >= 1 && count <= 4) {
                    return count;
                }
                else {
                    System.out.println("Invalid input. Choose between 1-4 players.");
                }   

            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Choose between 1-4 players.");
            }
        }
    }
}