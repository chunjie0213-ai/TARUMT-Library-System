package utility;

/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Utility class providing reusable console display helpers and formatting.
 */
public class DisplayUtility {

    /**
     * Pads or truncates a string to exactly the given width.
     * Null input is treated as an empty string.
     *
     * @param s     The string to format.
     * @param width The desired column width in characters.
     * @return A string of exactly {@code width} characters.
     */
    public static String pad(String s, int width) {
        if (s == null)
            s = ""; // Treat null as empty string
        if (s.length() >= width)
            return s.substring(0, width); // Truncate if too long
        return String.format("%-" + width + "s", s); // Left-align and pad with spaces
    }

    /**
     * Prints a horizontal divider line of the specified length to the console.
     *
     * @param length The number of dash characters to print.
     */
    public static void printDivider(int length) {
        System.out.println("-".repeat(length));
    }

    /**
     * Pauses execution and waits for the user to press Enter before continuing.
     * Used after displaying information so the user can read it before the menu
     * reappears.
     */
    public static void pressEnterToContinue() {
        System.out.print("\nPress Enter to continue...");
        QueryUtility.scanner.nextLine(); // Wait for Enter key
    }

    /**
     * Prints the column header row and a divider for the loan records table.
     * Column widths match those used in {@link entity.Loan#toString()}.
     */
    public static void printRecordHeader() {
        printDivider(110);
        System.out.printf("%-18s %-10s %-10s %-10s %-12s %-12s %-12s %-10s %s%n",
                "Transaction ID", "User ID", "Librarian", "Book ID",
                "Borrow Date", "Due Date", "Return Date", "Status", "Fine");
        printDivider(110);
    }
}
