package com.sqt;

public class Die {

    private int value = 1;

    public Die() {}

    /**
     * Get the value of the die
     * @return Value of the die
     */
    public int getValue() {
        return value;
    }

    /**
     * Set the value of the die.
     * @param value New value
     */
    public void setValue(int value) {
        this.value = value;
    }

    private static String[] toASCII(Die die) {
        switch (die.getValue()) {
            case 1:
                return new String[] {
                        "+-----+",
                        "|     |",
                        "|  O  |",
                        "|     |",
                        "+-----+"
                };

            case 2:
                return new String[] {
                        "+-----+",
                        "|O    |",
                        "|     |",
                        "|    O|",
                        "+-----+"
                };

            case 3:
                return new String[] {
                        "+-----+",
                        "|O    |",
                        "|  O  |",
                        "|    O|",
                        "+-----+"
                };

            case 4:
                return new String[] {
                        "+-----+",
                        "|O   O|",
                        "|     |",
                        "|O   O|",
                        "+-----+"
                };

            case 5:
                return new String[] {
                        "+-----+",
                        "|O   O|",
                        "|  O  |",
                        "|O   O|",
                        "+-----+"
                };

            case 6:
                return new String[] {
                        "+-----+",
                        "|O   O|",
                        "|O   O|",
                        "|O   O|",
                        "+-----+"
                };

            default:
                throw new IllegalStateException(
                        "Invalid dice value: " + die.getValue());
        }
    }

    /**
     * Creates and returns a visual String representation of all dice where the dice are next to each other.
     * @param dice - the dice to format
     * @return Formatted String where all dice are next to each other.
     */
    public static String getASCIIDice(Die[] dice) {

        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < dice.length; i++) {
            sb.append(String.format("   D%-4d ", i + 1));
        }
        sb.append(System.lineSeparator());

        for (int line = 0; line < 5; line++) {
            for (Die die : dice) {
                sb.append(String.format("%-7s", toASCII(die)[line]));
                sb.append("   ");
            }
            sb.append(System.lineSeparator());
        }

        return sb.toString();
    }
}
