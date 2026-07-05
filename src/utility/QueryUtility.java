package utility;

import java.util.Scanner;

/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Utility class providing reusable console input methods and validation logic.
 */
public class QueryUtility {

    /**
     * A single shared Scanner instance reading from standard input (System.in).
     * Shared across all classes to prevent multiple scanners conflicting.
     */
    public static final Scanner scanner = new Scanner(System.in);
    private static final String RED = "\u001B[31m";
    private static final String RESET = "\u001B[0m";

    /**
     * Prints an error message with a red [Error] prefix.
     *
     * @param message The error message to display.
     */
    public static void printError(String message) {
        System.out.println(RED + "[Error] " + message + RESET);
    }

    /**
     * Prompts the user repeatedly until they enter a non-empty string.
     *
     * @param message The prompt message to display.
     * @return The trimmed, non-empty input string.
     */
    public static String promptNonEmpty(String message) {
        String input;
        do {
            System.out.print(message);
            input = scanner.nextLine().trim();
            if (input.isEmpty())
                System.out.println("\u001B[31m[Error] Input cannot be empty. Please try again.\u001B[0m");
        } while (input.isEmpty()); // Keep looping until valid input is given
        return input;
    }

    /**
     * Prompts the user repeatedly until they enter a string that matches
     * the given regular expression pattern.
     * The returned value is automatically converted to upper case.
     *
     * @param message The prompt message to display.
     * @param regex   The regular expression the input must match.
     * @param hint    An error message shown when the pattern does not match.
     * @return The validated input string, converted to upper case.
     */
    public static String promptPattern(String message, String regex, String hint) {
        return promptPatternCS(message, regex, hint).toUpperCase();
    }

    /**
     * Prompts for a name, formatting it as Title Case (e.g. jOhn dOe -› John Doe).
     */
    public static String promptName(String message, String regex, String hint) {
        String input = promptPatternCS(message, regex, hint).toLowerCase();
        StringBuilder res = new StringBuilder();
        String[] words = input.split(" ");
        for (String word : words) {
            if (word.length() > 0) {
                res.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) {
                    res.append(word.substring(1));
                }
                res.append(" ");
            }
        }
        return res.toString().trim();
    }

    /**
     * Case-sensitive version of promptPattern.
     * Useful for passwords or identifiers where case matters.
     */
    public static String promptPatternCS(String message, String regex, String hint) {
        String input = "";
        boolean isValid = false;
        
        while (!isValid) {
            System.out.print(message);
            input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                printError("Input cannot be empty. Please try again.");
            } else if (!input.matches(regex)) {
                printError(hint);
            } else {
                isValid = true; // Loop will now naturally end
            }
        }
        return input;
    }

    /**
     * Shared helper for year input validation (1-4).
     *
     * @param message   The prompt message.
     * @param allowSkip Whether to allow empty input (skipping).
     * @return The validated year (1-4).
     */
    public static int promptYear(String message, boolean allowSkip) {
        int year = 1;
        boolean valid = false;
        do {
            System.out.print(message);
            String yearStr = scanner.nextLine().trim();
            if (yearStr.isEmpty() && allowSkip) {
                valid = true;
            } else if (yearStr.isEmpty()) {
                printError("Input cannot be empty.");
            } else {
                try {
                    year = Integer.parseInt(yearStr);
                    if (year >= 1 && year <= 4) {
                        valid = true;
                    } else {
                        printError("Year of study must be between 1 and 4.");
                    }
                } catch (Exception e) {
                    printError("Please enter a valid number (1-4).");
                }
            }
        } while (!valid);
        return year;
    }

    /**
     * Prompts for a Y/N confirmation. Reprompts until valid input is received.
     *
     * @param message The prompt message to display.
     * @return true if 'y' or 'Y', false if 'n' or 'N'.
     */
    public static boolean promptYn(String message) {
        boolean isValid = false;
        boolean result = false;
        
        while (!isValid) {
            System.out.print(message);
            String input = scanner.nextLine().trim().toLowerCase();
            
            if (input.equals("y")) {
                result = true;
                isValid = true;
            } else if (input.equals("n")) {
                result = false;
                isValid = true;
            } else {
                printError("Invalid input. Please enter 'Y' for Yes or 'N' for No.");
            }
        }
        return result;
    }

    /**
     * Prompts for an integer within a specific range.
     */
    public static int promptInt(String message, int min, int max) {
        int finalValue = 0;
        boolean isValid = false;
        
        while (!isValid) {
            String input = promptNonEmpty(message);
            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    finalValue = value;
                    isValid = true;
                } else {
                    printError("Please enter a number between " + min + " and " + max + ".");
                }
            } catch (NumberFormatException e) {
                printError("Please enter a valid integer.");
            }
        }
        return finalValue;
    }

    /**
     * Prompts for a monetary amount with minimum validation and '0 to cancel' exit path.
     * @param message The prompt message.
     * @param min The minimum allowed value (if not 0).
     * @param allowCancel If true, input '0' returns -1.0 to signal cancellation.
     * @return The amount, or -1.0 if cancelled.
     */
    public static double promptAmount(String message, double min, boolean allowCancel) {
        double finalAmount = 0.0;
        boolean isValid = false;
        
        while (!isValid) {
            System.out.print(message);
            String input = scanner.nextLine().trim();
            
            if (input.isEmpty()) {
                printError("Input cannot be empty.");
                continue;
            }
            
            try {
                double value = Double.parseDouble(input);
                if (allowCancel && value == 0) {
                    finalAmount = -1.0; // Signal cancellation
                    isValid = true;
                } else if (value >= min) {
                    finalAmount = value;
                    isValid = true;
                } else {
                    printError(String.format("Amount must be at least RM %.2f (or 0 to cancel).", min));
                }
            } catch (NumberFormatException e) {
                printError("Please enter a valid decimal number.");
            }
        }
        return finalAmount;
    }
}
