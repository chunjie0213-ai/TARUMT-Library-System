package boundary;

import controller.BookResourceController;
import entity.BookResource;
import utility.DisplayUtility;
import utility.QueryUtility;

/**
 * @author Joshua Lau Hao Jie
 *         Description: UI class for the Book/Resource Management module,
 *         handling cataloguing and inventory operations.
 */
public class BookResourceUI {

    // ── Column widths used throughout ─────────────────────────────────────────
    private static final int COL_ID = 8;
    private static final int COL_TITLE = 32;
    private static final int COL_AUTHOR = 22;
    private static final int COL_AVAIL = 12;
    private static final int COL_PRICE = 10;
    private static final int COL_TOTAL = 6;
    private static final int DIVIDER_WIDTH = COL_ID + COL_TITLE + COL_AUTHOR + COL_AVAIL + COL_PRICE + COL_TOTAL + 6;

    // ── State ─────────────────────────────────────────────────────────────────

    private final BookResourceController controller;
    private String currentRole = ""; // set after login; drives menu branching

    // ── Constructor ───────────────────────────────────────────────────────────

    public BookResourceUI() {
        controller = new BookResourceController();
    }

    // ── Entry point ───────────────────────────────────────────────────────────

    public void addBook() {
        System.out.println("\n--- Add New Book ---");

        // Book ID is auto-generated — the librarian does not enter it manually
        String id = controller.generateNextBookId();
        System.out.println("  Book ID (auto): " + id);

        String title = QueryUtility.promptNonEmpty("Title        : ");
        String author = QueryUtility.promptNonEmpty("Author       : ");
        String genre = QueryUtility.promptNonEmpty("Genre        : ");
        String publisher = QueryUtility.promptNonEmpty("Publisher    : ");
        int year = promptInt("Publication Year: ", 1000, java.time.Year.now().getValue());
        int qty = promptInt("Total Quantity  : ", 1, 9999);
        double price = promptDouble("Unit Price (RM) : ", 0.0, 9999.99);

        // Auto-calculate available copies (equal to total for new books)
        int avail = qty;

        if (controller.addBook(id, title, author, genre, publisher, year, qty, avail, price)) {
            System.out.println("  Book added successfully!");
        } else {
            System.out.println("\u001B[31m  [Error] " + controller.getLastError() + "\u001B[0m");
        }
    }

    // ── Edit ──────────────────────────────────────────────────────────────────

    public void editBook() {
        System.out.println("\n--- Edit Book ---");
        String id = QueryUtility.promptNonEmpty("Enter Book ID to edit: ").toUpperCase();

        BookResource b = controller.getBookById(id);
        if (b == null) {
            System.out.println("  [Error] " + controller.getLastError());
            return;
        }

        printBookDetail(b);
        System.out.println("  (Leave blank / enter 0 to keep the existing value)\n");

        String title = promptOptional("Title        [" + b.getTitle() + "]: ");
        String author = promptOptional("Author       [" + b.getAuthor() + "]: ");
        String genre = promptOptional("Genre        [" + b.getGenre() + "]: ");
        String publisher = promptOptional("Publisher    [" + b.getPublisher() + "]: ");

        System.out.print("Publication Year [" + b.getYear() + "] (0 to keep): ");
        int year = parseIntOrZero(QueryUtility.scanner.nextLine().trim());

        System.out.print("Total Quantity   [" + b.getQuantity() + "] (-1 to keep): ");
        int qty = parseIntOrNeg(QueryUtility.scanner.nextLine().trim());

        // Available copies is now auto-calculated based on delta of total quantity
        int avail = -1;

        System.out.print("Unit Price (RM)  [" + String.format("%.2f", b.getPrice()) + "] (-1 to keep): ");
        double price = parseDoubleOrNeg(QueryUtility.scanner.nextLine().trim());

        if (controller.updateBook(id,
                (title.isEmpty() || title.equals("0")) ? null : title,
                (author.isEmpty() || author.equals("0")) ? null : author,
                (genre.isEmpty() || genre.equals("0")) ? null : genre,
                (publisher.isEmpty() || publisher.equals("0")) ? null : publisher,
                year, qty, avail, price)) {
            System.out.println("  Book updated successfully!");
        } else {
            System.out.println("  [Error] " + controller.getLastError());
        }
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    public void deleteBook() {
        System.out.println("\n--- Delete Book ---");
        String id = QueryUtility.promptNonEmpty("Enter Book ID to delete: ").toUpperCase();

        BookResource b = controller.getBookById(id);
        if (b == null) {
            System.out.println("  [Error] " + controller.getLastError());
            return;
        }

        // Check for active loans before deleting
        if (b.getBorrowedCopies() > 0) {
            System.out.println("\n\u001B[31m  [Error] Cannot delete book '" + id + "'.\u001B[0m");
            System.out.println("  There are currently " + b.getBorrowedCopies() + " copies on loan.");
            System.out.println("  Return all copies before deleting the book from the system.");
            DisplayUtility.pressEnterToContinue();
            return;
        }

        printBookDetail(b);
        String confirm = QueryUtility.promptNonEmpty(
                "  Are you sure you want to PERMANENTLY delete this book? (yes/no): ");
        if (!"yes".equalsIgnoreCase(confirm)) {
            System.out.println("  Deletion cancelled.");
            return;
        }

        if (controller.deleteBook(id)) {
            System.out.println("  Book deleted successfully.");
        } else {
            System.out.println("  [Error] " + controller.getLastError());
        }
    }

    // ── Search ────────────────────────────────────────────────────────────────

    public void searchBook() {
        String id = QueryUtility.promptNonEmpty("Enter Book ID: ").toUpperCase();
        BookResource b = controller.getBookById(id);
        if (b == null) {
            System.out.println("  [Not Found] " + controller.getLastError());
            return;
        }
        printBookDetail(b);
        DisplayUtility.pressEnterToContinue();
    }

    // =========================================================================
    // REPORTING / DISPLAY
    // =========================================================================

    /** Displays the full book catalogue in a formatted table. */
    public void viewCatalog() {
        BookResource[] all = controller.getAllBooks();
        System.out.println("\n" + "=".repeat(DIVIDER_WIDTH));
        System.out.println("  BOOK CATALOG  [" + all.length + " title(s)]");
        System.out.println("=".repeat(DIVIDER_WIDTH));
        printCatalogHeader();
        for (BookResource b : all)
            printCatalogRow(b);
        System.out.println("=".repeat(DIVIDER_WIDTH));
        DisplayUtility.pressEnterToContinue();
    }

    /** Displays a filtered catalog grouped by a user-selected genre. */
    public void viewByGenre() {
        String[] genres = controller.getAllGenres();
        if (genres.length == 0) {
            System.out.println("  No genres found in the catalogue.");
            return;
        }

        System.out.println("\n--- Available Genres ---");
        for (int i = 0; i < genres.length; i++) {
            System.out.println("  " + (i + 1) + ". " + genres[i]);
        }

        String query = QueryUtility.promptNonEmpty("Enter genre to filter (exact name): ");
        BookResource[] results = controller.getBooksByGenre(query);

        if (results.length == 0) {
            System.out.println("  No books found in genre '" + query + "'.");
            return;
        }

        System.out.println("\n  Books in genre: " + query + "  [" + results.length + " title(s)]");
        printCatalogHeader();
        for (BookResource b : results)
            printCatalogRow(b);
        DisplayUtility.printDivider(DIVIDER_WIDTH);
        DisplayUtility.pressEnterToContinue();
    }

    /** Displays a filtered catalog by author name (partial match). */
    public void viewByAuthor() {
        String query = QueryUtility.promptNonEmpty("Enter author name (or partial text): ");
        BookResource[] results = controller.getBooksByAuthor(query);

        if (results.length == 0) {
            System.out.println("  No books found matching author '" + query + "'.");
            return;
        }

        System.out.println("\n  Books matching author: " + query
                + "  [" + results.length + " title(s)]");
        printCatalogHeader();
        for (BookResource b : results)
            printCatalogRow(b);
        DisplayUtility.printDivider(DIVIDER_WIDTH);
        DisplayUtility.pressEnterToContinue();
    }

    /**
     * Displays books whose available copies are at or below the low-stock
     * threshold.
     */
    public void viewLowStockAlert() {
        BookResource[] lowStock = controller.getLowStockBooks();

        System.out.println("\n" + "!".repeat(DIVIDER_WIDTH));
        System.out.println("  LOW-STOCK ALERT  "
                + "(available copies <= " + BookResourceController.LOW_STOCK_THRESHOLD + ")");
        System.out.println("!".repeat(DIVIDER_WIDTH));

        if (lowStock.length == 0) {
            System.out.println("  All books are adequately stocked. No action required.");
        } else {
            printCatalogHeader();
            for (BookResource b : lowStock) {
                printCatalogRow(b);
                if (b.getAvailableCopies() == 0) {
                    System.out.println("    *** OUT OF STOCK ***");
                }
            }
            System.out.println("  Total low-stock titles: " + lowStock.length);
        }

        System.out.println("!".repeat(DIVIDER_WIDTH));
        DisplayUtility.pressEnterToContinue();
    }

    /** Displays a full inventory summary report (ADMIN). */
    public void viewInventorySummary() {
        System.out.println("\n" + "=".repeat(50));
        System.out.println("  BOOK INVENTORY SUMMARY REPORT");
        System.out.println("=".repeat(50));
        System.out.printf("  %-32s %d%n", "Total distinct titles:", controller.getTotalTitles());
        System.out.printf("  %-32s %d%n", "Total physical copies:", controller.getTotalCopies());
        System.out.printf("  %-32s %d%n", "Currently available:", controller.getTotalAvailable());
        System.out.printf("  %-32s %d%n", "Currently on loan:", controller.getTotalBorrowed());
        System.out.println("=".repeat(50));

        System.out.println("\n  Breakdown by genre:");
        DisplayUtility.printDivider(40);
        for (String genre : controller.getAllGenres()) {
            BookResource[] inGenre = controller.getBooksByGenre(genre);
            System.out.printf("  %-28s  %d title(s)%n", genre, inGenre.length);
        }

        System.out.println("\n  Breakdown by author:");
        DisplayUtility.printDivider(40);
        for (String author : controller.getAllAuthors()) {
            BookResource[] byAuthor = controller.getBooksByAuthor(author);
            System.out.printf("  %-28s  %d title(s)%n", author, byAuthor.length);
        }

        System.out.println("=".repeat(50));
        DisplayUtility.pressEnterToContinue();
    }

    // =========================================================================
    // DISPLAY HELPERS
    // =========================================================================

    /** Prints the catalog table header row. */
    private void printCatalogHeader() {
        DisplayUtility.printDivider(DIVIDER_WIDTH);
        System.out.printf("  %-" + COL_ID + "s %-" + COL_TITLE + "s %-"
                + COL_AUTHOR + "s %-" + COL_AVAIL + "s %-" + COL_PRICE + "s %-" + COL_TOTAL + "s%n",
                "Book ID", "Title", "Author", "Available", "Price", "Total");
        DisplayUtility.printDivider(DIVIDER_WIDTH);
    }

    /** Prints a single catalog row for the given book. */
    private void printCatalogRow(BookResource b) {
        String availStr = b.isFullyBorrowed()
                ? "OUT OF STOCK"
                : b.getAvailableCopies() + "/" + b.getQuantity();
        System.out.printf("  %-" + COL_ID + "s %-" + COL_TITLE + "s %-"
                + COL_AUTHOR + "s %-" + COL_AVAIL + "s %-" + COL_PRICE + "s %-" + COL_TOTAL + "s%n",
                b.getBookId(),
                DisplayUtility.pad(b.getTitle(), COL_TITLE),
                DisplayUtility.pad(b.getAuthor(), COL_AUTHOR),
                availStr,
                String.format("RM%.2f", b.getPrice()),
                b.getQuantity());
    }

    /** Prints full details for a single book (used after search). */
    private void printBookDetail(BookResource b) {
        System.out.println("\n  ─── Book Details ──────────────────────────────");
        System.out.println("  Book ID        : " + b.getBookId());
        System.out.println("  Title          : " + b.getTitle());
        System.out.println("  Author         : " + b.getAuthor());
        System.out.println("  Genre          : " + b.getGenre());
        System.out.println("  Publisher      : " + b.getPublisher());
        System.out.println("  Year           : " + b.getYear());
        System.out.println("  Quantity       : " + b.getQuantity());
        System.out.println("  Available      : " + b.getAvailableCopies());
        System.out.println("  Currently Lent : " + b.getBorrowedCopies());
        System.out.println("  Unit Price     : RM" + String.format("%.2f", b.getPrice()));
        System.out.println("  ───────────────────────────────────────────────");
    }

    // =========================================================================
    // INPUT HELPERS
    // =========================================================================

    /**
     * Prompts the user for an integer within the given range.
     * Re-prompts until valid input is received.
     */
    private int promptInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                int v = Integer.parseInt(QueryUtility.scanner.nextLine().trim());
                if (v >= min && v <= max)
                    return v;
                System.out.println("  Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a valid integer.");
            }
        }
    }

    /**
     * Reads a line of text; returns it trimmed, or an empty string if the user
     * just pressed Enter (signals "keep the current value").
     */
    private String promptOptional(String prompt) {
        System.out.print(prompt);
        return QueryUtility.scanner.nextLine().trim();
    }

    /** Parses a string as int; returns 0 on failure (signals "keep current"). */
    private int parseIntOrZero(String s) {
        try {
            return Integer.parseInt(s); // used for year
        } catch (Exception e) {
            return 0;
        }
    }

    /** Parses a string as int; returns -1 on failure (signals "keep current"). */
    private int parseIntOrNeg(String s) {
        try {
            return Integer.parseInt(s); // used for quantity
        } catch (Exception e) {
            return -1;
        }
    }

    /** Prompts for a double within range. */
    private double promptDouble(String prompt, double min, double max) {
        while (true) {
            System.out.print(prompt);
            try {
                double v = Double.parseDouble(QueryUtility.scanner.nextLine().trim());
                if (v >= min && v <= max)
                    return v;
                System.out.println("  Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a valid decimal number.");
            }
        }
    }

    /**
     * Parses a string as double; returns -1 on failure (signals "keep current").
     */
    private double parseDoubleOrNeg(String s) {
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return -1.0;
        }
    }

    // ── Standalone test entry point ───────────────────────────────────────────

    /**
     * Allows the Book/Resource Management module to be launched standalone
     * without going through BorrowingUI.
     *
     * @param args Command-line arguments (not used).
     */
}