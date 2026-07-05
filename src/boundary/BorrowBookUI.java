package boundary;

import controller.BorrowingController;

import utility.QueryUtility;

/**
 * @author Tan Chun Jie
 * Description: UI class that handles the process of borrowing a book.
 * Prompts the user for their ID, librarian ID, and book ID,
 * then calls the controller to record the borrowing.
 */
public class BorrowBookUI {

    /** The shared controller used to execute the borrow operation. */
    private BorrowingController controller;

    /**
     * Creates a BorrowBookUI with the given controller.
     *
     * @param controller The borrowing controller to delegate business logic to.
     */
    public BorrowBookUI(BorrowingController controller) {
        this.controller = controller;
    }

    public void borrowBook() {
        borrowBook(null, null);
    }

    /**
     * Runs the borrow-a-book workflow.
     * @param presetUserId Pre-filled user ID, or null to prompt the user.
     * @param presetProcessedBy Pre-filled processedBy (e.g. librarian ID or "Self").
     */
    public void borrowBook(String presetUserId, String presetProcessedBy) {
        System.out.println("\n--- Borrow a Book ---");

        // Prompt for a valid student ID (2xxxxxxx) or staff ID (P...)
        String userId = presetUserId;
        if (userId == null) {
            while (true) {
                userId = QueryUtility.promptPattern(
                        "Enter User ID (Student: 2xxxxxx, Staff: S...): ",
                        "(?i)^2\\d{6}$|^[sS]\\d{3}$",
                        "User ID must be a Student ID (7 digits starting with 2) or Staff ID (starts with S followed by 3 digits).");
                if (controller.isValidUser(userId))
                    break;
                System.out.println("ERROR: User ID is not registered in the system.");
            }
        } else {
             System.out.println("User ID: " + userId);
        }

        // --- CROSS-MODULE VALIDATION: Check if user is blocked due to unpaid fines ---
        controller.PaymentController payCtrl = new controller.PaymentController();
        payCtrl.autoCalculateFines(controller); // PROACTIVE: Sync overdue status before block check
        if (payCtrl.isBorrowingBlocked(userId)) {
            System.out.println("\n[SYSTEM BLOCK]: Borrowing denied!");
            System.out.println("ERROR: User " + userId + " has outstanding unpaid fines.");
            System.out.println("-> ALL fines must be settled via the 'LIBRARY PAYMENT SYSTEM' before borrowing.\n");
            utility.DisplayUtility.pressEnterToContinue();
            return;
        }

        String libId = presetProcessedBy;
        if (libId == null) {
            // Prompt for a valid librarian ID (L followed by digits, e.g. L01)
            while (true) {
                libId = QueryUtility.promptPattern(
                        "Enter Librarian ID (e.g. L01)            : ",
                        "(?i)^L\\d+$",
                        "Librarian ID must start with 'L' followed by numbers.");
                if (controller.isValidLibrarian(libId.toUpperCase())) {
                    libId = libId.toUpperCase();
                    break;
                }
                System.out.println("ERROR: Librarian ID is not registered.");
            }
        }

        // Multi-book borrow loop
        while (true) {
            boundary.SearchBorrowUI searchUi = new boundary.SearchBorrowUI(controller, new controller.BookResourceController(), userId, libId);
            boolean borrowed = searchUi.startSearch();

            if (borrowed) {
                // Ask if the user wants to borrow another book
                if (!QueryUtility.promptYn("\nBorrow another book? (Y/N): ")) {
                    break;
                }
            } else {
                break;
            }
        }
    }
}
