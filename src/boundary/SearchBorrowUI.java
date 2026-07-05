package boundary;

import controller.BookResourceController;
import controller.BorrowingController;
import entity.BookResource;
import entity.Loan;
import utility.DisplayUtility;
import utility.QueryUtility;

/**
 * @author Tan Chun Jie
 *         Description: UI class providing a self-service search and borrow
 *         interface with paginated results.
 */
public class SearchBorrowUI {

    private final BorrowingController borrowCtrl;
    private final BookResourceController bookCtrl;
    private final String currentUserId;
    private final String processedBy;

    // Use "Self" so the Borrowing DAO logs the action correctly
    private static final String PROCESSED_BY_SELF = "Self";

    public SearchBorrowUI(BorrowingController borrowCtrl, BookResourceController bookCtrl, String currentUserId) {
        this(borrowCtrl, bookCtrl, currentUserId, PROCESSED_BY_SELF);
    }

    public SearchBorrowUI(BorrowingController borrowCtrl, BookResourceController bookCtrl, String currentUserId,
            String processedBy) {
        this.borrowCtrl = borrowCtrl;
        this.bookCtrl = bookCtrl;
        this.currentUserId = currentUserId;
        this.processedBy = processedBy;
    }

    public boolean startSearch() {
        System.out.println("\n--- Search & Borrow Books ---");
        System.out.println("1. Search by Title");
        System.out.println("2. Search by Author");
        System.out.println("3. Search by Genre");
        System.out.println("0. Back");
        System.out.print("Enter choice: ");

        int choice = -1;
        try {
            choice = Integer.parseInt(QueryUtility.scanner.nextLine());
        } catch (Exception e) {
            System.out.println("\u001B[31mInvalid input.\u001B[0m");
            return false;
        }

        String field = "";
        switch (choice) {
            case 1:
                field = "title";
                break;
            case 2:
                field = "author";
                break;
            case 3:
                field = "genre";
                break;
            case 0:
                return false;
            default:
                System.out.println("\u001B[31mInvalid choice.\u001B[0m");
                return false;
        }

        String keyword = QueryUtility.promptNonEmpty("Enter search keyword (or partial): ");
        BookResource[] results = bookCtrl.searchBooks(field, keyword);

        if (results.length == 0) {
            System.out.println("\nNo books found matching your search.");
            DisplayUtility.pressEnterToContinue();
            return false;
        }

        return displayPaginatedResults(results);
    }

    private boolean displayPaginatedResults(BookResource[] results) {
        final int pageSize = 10;
        int totalPages = (int) Math.ceil((double) results.length / pageSize);
        int currentPage = 1;

        while (true) {
            // PROACTIVE REFRESH: Sync files once per UI draw so that returning to this menu
            // shows live stock
            bookCtrl.sync();

            int startIndex = (currentPage - 1) * pageSize;
            int endIndex = Math.min(startIndex + pageSize, results.length);

            System.out.println("\n--- Search Results (Page " + currentPage + " of " + totalPages + ") ---");
            DisplayUtility.printDivider(85);
            System.out.printf("  %-4s %-10s %-30s %-20s %-10s%n", "No.", "Book ID", "Title", "Author", "Available");
            DisplayUtility.printDivider(85);

            for (int i = startIndex; i < endIndex; i++) {
                BookResource b = results[i];
                String title = b.getTitle();
                if (title.length() > 27) {
                    title = title.substring(0, 24) + "...";
                }
                String author = b.getAuthor();
                if (author.length() > 17) {
                    author = author.substring(0, 14) + "...";
                }

                // Fetch the absolute newest state of the book for printing
                BookResource liveBook = bookCtrl.getBookById(b.getBookId());
                if (liveBook == null)
                    liveBook = b; // Fallback gracefully

                String availStr = (liveBook.getAvailableCopies() > 0) ? String.valueOf(liveBook.getAvailableCopies())
                        : "\u001B[31mOut of Stock\u001B[0m";

                System.out.printf("  %-4d %-10s %-30s %-20s %-10s%n",
                        (i + 1), b.getBookId(), title, author, availStr);
            }
            DisplayUtility.printDivider(85);

            System.out.println("\nOptions:");
            System.out.println("  [1-" + results.length + "] Enter the row number to Borrow that book immediately.");
            if (currentPage > 1) {
                System.out.println("  [P] Previous Page");
            }
            if (currentPage < totalPages) {
                System.out.println("  [N] Next Page");
            }
            System.out.println("  [0] Back to Menu");

            String input = QueryUtility.promptNonEmpty("Enter option: ").trim().toUpperCase();

            if (input.equals("0")) {
                return false;
            } else if (input.equals("P") && currentPage > 1) {
                currentPage--;
            } else if (input.equals("N") && currentPage < totalPages) {
                currentPage++;
            } else {
                try {
                    int sel = Integer.parseInt(input);
                    if (sel >= 1 && sel <= results.length) {
                        BookResource selectedBook = results[sel - 1];
                        return handleBorrowSelection(selectedBook);
                    } else {
                        System.out.println("\u001B[31mInvalid selection.\u001B[0m");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("\u001B[31mInvalid input.\u001B[0m");
                }
            }
        }
    }

    private boolean handleBorrowSelection(BookResource book) {
        // PROACTIVE REFRESH: Sync with the latest database state in case another CMD
        // window borrowed this book
        bookCtrl.sync();
        BookResource liveBook = bookCtrl.getBookById(book.getBookId());

        System.out.println("\n--- Borrow Book ---");
        System.out.println("Selected Book: " + liveBook.getTitle() + " (ID: " + liveBook.getBookId() + ")");

        if (liveBook.getAvailableCopies() <= 0) {
            System.out.println(
                    "\u001B[31mERROR: This book was just borrowed by another user and is now out of stock.\u001B[0m");
            DisplayUtility.pressEnterToContinue();
            return false;
        }

        // Check if user is blocked due to unpaid fines
        controller.PaymentController payCtrl = new controller.PaymentController();
        payCtrl.autoCalculateFines(borrowCtrl); // PROACTIVE: Sync overdue status before block check
        if (payCtrl.isBorrowingBlocked(currentUserId)) {
            System.out.println("\n\u001B[31m[SYSTEM BLOCK]: Borrowing denied!\u001B[0m");
            System.out.println("ERROR: You have outstanding unpaid fines.");
            System.out.println("-> Please settle ALL fines via the Payment Menu before borrowing.\n");
            DisplayUtility.pressEnterToContinue();
            return false;
        }

        if (QueryUtility.promptYn("Confirm borrow this book? (Y/N): ")) {
            Loan l = borrowCtrl.borrowBook(currentUserId, processedBy, book.getBookId());
            if (l != null) {
                System.out.println("\n\u001B[32mSUCCESS: Book borrowed successfully!\u001B[0m");
                System.out.println("Due Date: " + utility.TimeUtility.formatDate(l.getDueDate()));
                DisplayUtility.pressEnterToContinue();
                return true;
            } else {
                System.out.println("\n\u001B[31mERROR: " + borrowCtrl.getLastError() + "\u001B[0m");
            }
        } else {
            System.out.println("Borrowing cancelled.");
        }
        DisplayUtility.pressEnterToContinue();
        return false;
    }
}
