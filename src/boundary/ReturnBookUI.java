package boundary;

import controller.BorrowingController;
import controller.BookResourceController;
import entity.Fine;
import entity.Loan;
import utility.DisplayUtility;
import utility.QueryUtility;
import utility.TimeUtility;
import entity.BookResource;

/**
 * @author Tan Chun Jie
 * Description: UI class that handles two operations:
 * (1) Returning a borrowed book and calculating any overdue fine.
 * (2) Renewing (extending) the due date of an active loan.
 */
public class ReturnBookUI {

    /** The shared controller used to execute return and renew operations. */
    private BorrowingController controller;

    /**
     * Creates a ReturnBookUI with the given controller.
     *
     * @param controller The borrowing controller to delegate business logic to.
     */
    public ReturnBookUI(BorrowingController controller) {
        this.controller = controller;
    }

    /**
     * Runs the return-a-book workflow:
     * 1. Prompt for the user's ID and list their active loans.
     * 2. Let the user select which book to return.
     * 3. Confirm with a librarian ID and process the return.
     * 4. Display any overdue fine and offer inline payment.
     */
    public void returnBook() {
        returnBook(null, null);
    }

    public void returnBook(String presetProcessedBy) {
        returnBook(null, presetProcessedBy);
    }

    public void returnBook(String presetUserId, String presetProcessedBy) {
        System.out.println("\n--- Return a Book ---");

        // Prompt for a valid student or staff ID
        String userId = presetUserId;
        if (userId == null) {
            while (true) {
                userId = QueryUtility.promptPattern(
                        "Enter User ID (Student: 2xxxxxx, Staff: S...): ",
                        "(?i)^2\\d{6}$|^[sS]\\d{3}$",
                        "User ID must be a Student ID (7 digits starting with 2) or Staff ID (starts with S followed by 3 digits).");
                if (controller.isValidUser(userId))
                    break;
                System.out.println("ERROR: User ID is not registered.");
            }
        } else {
            System.out.println("User ID: " + userId);
        }

        // Retrieve all active (non-returned) loans for this user
        Loan[] active = controller.getActiveBorrowingsByUserId(userId);

        if (active.length == 0) {
            System.out.println("\nUser has no active borrowings.");
            DisplayUtility.pressEnterToContinue();
            return;
        }

        // Display the list of active loans with overdue breakdown
        java.time.LocalDate today = java.time.LocalDate.now();

        System.out.println("\nActive Borrowings for " + userId + ":");
        System.out.println("=================================================================================");
        for (int i = 0; i < active.length; i++) {
            Loan r = active[i];

            // Resolve book title
            entity.BookResource book = new BookResourceController().getBookById(r.getBookId());
            String bookTitle = (book != null) ? book.getTitle() : r.getBookId();

            // Calculate overdue days
            long overdueDays = 0;
            if (today.isAfter(r.getDueDate())) {
                overdueDays = java.time.temporal.ChronoUnit.DAYS.between(r.getDueDate(), today);
            }
            double fineAmt = overdueDays * BorrowingController.FINE_PER_DAY;

            System.out.printf("%d. %s%n", (i + 1), bookTitle);
            System.out.printf("   Borrow Date : %s%n", TimeUtility.formatDate(r.getBorrowDate()));
            System.out.printf("   Due Date    : %s%n", TimeUtility.formatDate(r.getDueDate()));
            System.out.printf("   Processed By: %s%n", r.getProcessedBy().equals("Self") ? "Self" : r.getProcessedBy());
            if (overdueDays > 0) {
                System.out.printf("   Overdue Days: %d day(s)%n", overdueDays);
                System.out.printf("   Fine Amount : RM%.2f  (Formula: %d days x RM%.2f/day)%n",
                        fineAmt, overdueDays, BorrowingController.FINE_PER_DAY);
            } else {
                System.out.println("   Status      : On time");
            }
            System.out.println("---------------------------------------------------------------------------------");
        }

        // Use the logged-in librarian ID or prompt if not available
        String libId;
        if (presetProcessedBy != null) {
            libId = presetProcessedBy.toUpperCase();
        } else {
            while (true) {
                libId = QueryUtility.promptPattern("Enter Librarian ID: ", "(?i)^L\\d+$", "Invalid Librarian ID.");
                if (controller.isValidLibrarian(libId.toUpperCase())) {
                    libId = libId.toUpperCase();
                    break;
                }
                System.out.println("ERROR: Librarian ID is not registered.");
            }
        }

        // Multi-book return loop
        while (true) {

            // Validated selection loop — only accept 0 or 1..active.length
            int sel = -1;
            while (true) {
                String input = QueryUtility
                        .promptNonEmpty("\nSelect a book to return (1-" + active.length + ") or 0 to cancel: ");
                try {
                    sel = Integer.parseInt(input);
                    if (sel == 0) {
                        break; // User chose to cancel
                    } else if (sel >= 1 && sel <= active.length) {
                        break; // Valid selection
                    } else {
                        System.out.println(
                                "ERROR: Please enter a number between 1 and " + active.length + ", or 0 to cancel.");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("ERROR: Please enter a valid number.");
                }
            }

            if (sel == 0) {
                System.out.println("Return cancelled.");
                break;
            }

            // Process the return via controller
            Loan target = active[sel - 1];
            try {
                // Pre-check for damage to bundle with overdue fine
                double damageFine = 0.0;
                String finalStatus = "Returned";
                
                if (QueryUtility.promptYn("\nIs the book damaged? (Y/N): ")) {
                    System.out.println("\nSelect Damage Degree:");
                    System.out.println("1. Minor (20% of book price)");
                    System.out.println("2. Major (50% of book price)");
                    System.out.println("3. Structural (100% of book price)");
                    int degree = QueryUtility.promptInt("Enter Choice (1-3): ", 1, 3);
                    
                    double multiplier = 0.0;
                    String degreeStr = "";
                    switch (degree) {
                        case 1: multiplier = 0.20; degreeStr = "Minor"; break;
                        case 2: multiplier = 0.50; degreeStr = "Major"; break;
                        case 3: multiplier = 1.00; degreeStr = "Structural"; break;
                    }
                    
                    BookResource bookObj = new BookResourceController().getBookById(target.getBookId());
                    double bookPrice = (bookObj != null) ? bookObj.getPrice() : 0.0;
                    
                    if (bookPrice > 0) {
                        damageFine = bookPrice * multiplier;
                        if (damageFine < 10.0) {
                            damageFine = 10.0;
                        }
                    } else {
                        // price is 0.0 or less
                        System.out.println("\n\u001B[31m[CRITICAL] Book price is missing (RM 0.00).\u001B[0m");
                        damageFine = QueryUtility.promptAmount("Please enter manual damage assessment (Min RM 10.00, or 0 to cancel): ", 10.0, true);
                        if (damageFine == -1.0) {
                            System.out.println("Action cancelled. Returning to main menu...");
                            return;
                        }
                    }

                    // ASSET SYNC: If totally destroyed (Structural), remove from total quantity
                    if ("Structural".equals(degreeStr) && bookObj != null) {
                        BookResourceController brCtrlInternal = new BookResourceController();
                        brCtrlInternal.updateBook(bookObj.getBookId(), null, null, null, null, 0, bookObj.getQuantity() - 1, -1, -1.0);
                        brCtrlInternal.logDiscard(bookObj.getBookId(), "Structural Damage (Return)", "Librarian/Auto");
                        System.out.println("\n\u001B[33m[SYSTEM NOTE]: This book is unusable and has been removed from library assets.\u001B[0m");
                    }

                    finalStatus = "Returned-Damaged (" + degreeStr + ")";
                    System.out.printf("   Damage Assessment: RM%.2f (%s)%n", damageFine, degreeStr);
                }

                // Preview the COMBINED fine BEFORE committing the return
                double overduePreview = controller.previewFine(target.getTransactionId());
                double totalFine = overduePreview + damageFine;

                if (totalFine > 0) {
                    // Inform the user there is a fine to settle first
                    System.out.printf("%nTotal fine to settle: RM%.2f%n", totalFine);
                    if (overduePreview > 0) System.out.printf("   - Overdue: RM%.2f%n", overduePreview);
                    if (damageFine > 0) System.out.printf("   - Damage:  RM%.2f%n", damageFine);
                    
                    System.out.println("\nPlease settle the fine to complete the return.");

                    // Open payment module — user must pay before return is finalised
                    controller.PaymentController payCtrl = new controller.PaymentController();
                    
                    // SYNC Logic: We must ensure a fine record exists with the combined amount
                    // If it already exists (Overdue), we might need to update it, 
                    // or just let autoCalculate handles it if we update Loan.fineAmount first.
                    // Actually, let's update the Loan record in BorrowingController first.
                    
                    // Step A: Update the loan with the combined amount and status so autoCalculate sees it
                    controller.updateLoanStatus(target.getTransactionId(), finalStatus);
                    // (We also need to set the fine amount on the loan object in memory/disk)
                    // I will add a helper in BorrowingController for this.
                    controller.setLoanFineAmount(target.getTransactionId(), totalFine);

                    payCtrl.autoCalculateFines(controller); // ensure fine record exists in payment system
                    
                    System.out.println("  [System] Updating penalty records... Please pay the fine below.");
                    new PaymentUI(libId).processPayment(userId, target.getTransactionId());

                    controller.PaymentController freshCtrl = new controller.PaymentController();
                    boolean fineStillOwed = false;
                    for (Fine f : freshCtrl.getOutstandingFines()) {
                        if (target.getTransactionId().equals(f.getTransactionId())) {
                            fineStillOwed = true;
                            break;
                        }
                    }

                    if (fineStillOwed) {
                        System.out.println("\nFine not settled. Book return cancelled. Please pay the fine to return the book.");
                    } else {
                        // Fine settled — now finalize
                        Loan result = controller.returnBook(target.getTransactionId(), libId, damageFine, finalStatus);
                        if (result != null) {
                            System.out.println("\nSUCCESS: Book returned and records updated!");
                        } else {
                            System.out.println("\nERROR: " + controller.getLastError());
                        }
                    }
                } else {
                    // No fine — return immediately
                    Loan result = controller.returnBook(target.getTransactionId(), libId, 0.0, "Returned");
                    if (result != null) {
                        System.out.println("\nSUCCESS: Book returned!");
                    } else {
                        System.out.println("\nERROR: " + controller.getLastError());
                    }
                }
            } catch (Exception e) {
                System.out.println("\n[DEBUG] An error occurred: " + e.getMessage());
                e.printStackTrace();
            }

            // Re-fetch to check remaining loans
            active = controller.getActiveBorrowingsByUserId(userId);
            if (active.length == 0) {
                System.out.println("\nAll books have been returned.");
                break;
            }

            // Ask whether to return another book
            // Ask whether to return another book
            if (!QueryUtility.promptYn("\nReturn another book? (Y/N): ")) {
                break;
            }
        }
        DisplayUtility.pressEnterToContinue();
    }

    /**
     * Runs the renew-borrowing-period workflow:
     * 1. Prompt for the user's ID and list their active loans.
     * 2. Let the user select which book to renew.
     * 3. Extend the due date and display the new due date.
     */
    public void renewBook() {
        renewBook(null);
    }

    public void renewBook(String presetUserId) {
        System.out.println("\n--- Renew Borrowing Period ---");

        // Prompt for a valid student or staff ID
        String userId = presetUserId;
        if (userId == null) {
            while (true) {
                userId = QueryUtility.promptPattern(
                        "Enter User ID (Student: 2xxxxxx, Staff: S...): ",
                        "(?i)^2\\d{6}$|^[sS]\\d{3}$",
                        "User ID must be a Student ID (7 digits starting with 2) or Staff ID (starts with S followed by 3 digits).");
                if (controller.isValidUser(userId))
                    break;
                System.out.println("ERROR: User ID is not registered.");
            }
        } else {
            System.out.println("User ID: " + userId);
        }

        // Retrieve all active loans for this user
        Loan[] active = controller.getActiveBorrowingsByUserId(userId);

        if (active.length == 0) {
            System.out.println("\nUser has no active borrowings.");
            DisplayUtility.pressEnterToContinue();
            return;
        }

        // Display active loans
        System.out.println("\nActive Borrowings for " + userId + ":");
        for (int i = 0; i < active.length; i++) {
            Loan r = active[i];
            System.out.println(
                    (i + 1) + ". [Book: " + r.getBookId() + "] Due: " + TimeUtility.formatDate(r.getDueDate()));
        }

        // Ask the user which loan to renew
        String input = QueryUtility
                .promptNonEmpty("\nSelect a book to renew (1-" + active.length + ") or 0 to cancel: ");
        try {
            int sel = Integer.parseInt(input);
            if (sel > 0 && sel <= active.length) {
                Loan target = active[sel - 1]; // The selected loan

                // Extend the loan via the controller
                Loan result = controller.renewBook(target.getTransactionId());
                if (result != null) {
                    System.out.println("\nSUCCESS: Borrowing period extended!");
                    System.out.println("New Due Date: " + utility.TimeUtility.formatDate(result.getDueDate()));
                } else {
                    System.out.println("\nERROR: " + controller.getLastError());
                }
            }
        } catch (Exception e) {
            // Ignore invalid/cancelled input
        }
        DisplayUtility.pressEnterToContinue();
    }
}
