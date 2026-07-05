package boundary;

import controller.BorrowingController;
import controller.PaymentController;
import entity.Fine;
import entity.Loan;
import entity.Payment;
import utility.QueryUtility;
import utility.TimeUtility;

import java.time.LocalDate;

/**
 * @author Tan Zheng Yang
 * Description: UI class that handles fine viewing, payments, and collection reporting.
 */
public class PaymentUI {

    private PaymentController paymentCtrl;
    private BorrowingController borrowCtrl;

    private String currentLibrarianId = null;

    public PaymentUI() {
        borrowCtrl = new BorrowingController();
        paymentCtrl = new PaymentController();
        // Automatically scan borrowings and synchronise overdue fines
        paymentCtrl.autoCalculateFines(borrowCtrl);
    }

    public PaymentUI(String libId) {
        this();
        this.currentLibrarianId = libId;
    }

    // We comment out the original empty processPayment to avoid confusion
    // private void processPayment() { ... }

    public void processPayment(String presetMemberId) {
        System.out.println("\n--- Process Fine Payment ---");
        String memberId = presetMemberId;
        if (memberId == null) {
            while (true) {
                memberId = QueryUtility.promptPattern("Enter User ID (or 0 to cancel): ", "(?i)^2\\d{6}$|^P\\d+$|^0$",
                        "Invalid User ID format.");
                if (memberId.equals("0")) {
                    System.out.println("Action cancelled. Escaping to menu...");
                    return;
                }
                if (borrowCtrl.isValidUser(memberId.toUpperCase())) {
                    memberId = memberId.toUpperCase();
                    break;
                }
                System.out.println("\u001B[31mERROR: User ID is not registered in the system.\u001B[0m");
            }
        } else {
            System.out.println("User ID: " + memberId);
        }

        // Show outstanding fines for this user
        Fine[] out = paymentCtrl.getOutstandingFines();
        Fine[] userFines = new Fine[out.length];
        int count = 0;
        for (Fine f : out) {
            if (f.getMemberId().equalsIgnoreCase(memberId)) {
                userFines[count++] = f;
            }
        }

        if (count == 0) {
            System.out.println("This user has no outstanding fines.");
            return;
        }

        controller.BookResourceController brCtrl = new controller.BookResourceController();
        System.out.println("\nOutstanding Fines for " + memberId + ":");
        System.out.println(
                "-------------------------------------------------------------------------------------------");
        System.out.printf("%-4s %-45s %-10s   %-12s %-12s%n",
                "No.", "Book Title", "Amount", "Reason", "Issue Date");
        System.out.println(
                "-------------------------------------------------------------------------------------------");
        for (int i = 0; i < count; i++) {
            Fine f = userFines[i];
            String title = "N/A";
            if (!f.getTransactionId().equals("N/A")) {
                Loan l = borrowCtrl.getByTransactionId(f.getTransactionId());
                if (l != null) {
                    entity.BookResource b = brCtrl.getBookById(l.getBookId());
                    if (b != null)
                        title = b.getTitle();
                }
            }
            String displayTitle = title.equals("N/A") ? f.getFineId()
                    : (title.length() > 42 ? title.substring(0, 39) + "..." : title);
            String dateStr = f.getIssueDate() == null ? "N/A" : utility.TimeUtility.formatDate(f.getIssueDate());

            System.out.printf("%-4d %-45s RM%8.2f   %-12s %-12s%n",
                    (i + 1), displayTitle, f.getAmount(), f.getReason(), dateStr);
        }
        System.out.println(
                "-------------------------------------------------------------------------------------------");

        Fine fine = null;
        while (true) {
            String input = QueryUtility.promptNonEmpty("\nSelect a fine to pay (1-" + count + ") or 0 to cancel: ");
            try {
                int sel = Integer.parseInt(input);
                if (sel == 0) {
                    System.out.println("Action cancelled. Escaping to menu...");
                    return;
                }
                if (sel > 0 && sel <= count) {
                    fine = userFines[sel - 1];
                    break;
                } else {
                    System.out.println("ERROR: Please select a valid number between 1 and " + count + ".");
                }
            } catch (NumberFormatException e) {
                System.out.println("\u001B[31mERROR: Invalid number format.\u001B[0m");
            }
        }
        if ("Paid".equals(fine.getStatus()) || "Waived".equals(fine.getStatus())) {
            System.out.println("This fine is already settled.");
            return;
        }

        System.out.printf("Outstanding Amount: RM%.2f%n", fine.getAmount());

        System.out.println("\n+------------------------------------+");
        System.out.println("|          Payment Methods           |");
        System.out.println("+------------------------------------+");
        System.out.println("| 1. Online Banking                  |");
        System.out.println("| 2. Credit Card                     |");
        System.out.println("| 3. QR Payment                      |");
        System.out.println("| 4. Cash                            |");
        System.out.println("| 5. To exit payment                 |");
        System.out.println("+------------------------------------+");

        String methodChoice = QueryUtility.promptPattern("\nEnter your choice (1-5): ", "^[1-5]$",
                "Please select a valid option (1-5).");
        if ("5".equals(methodChoice)) {
            System.out.println("Payment cancelled.");
            return;
        }

        String method = "";
        switch (methodChoice) {
            case "1":
                method = "Online";
                break;
            case "2":
                method = "Card";
                break;
            case "3":
                method = "QR";
                break;
            case "4":
                method = "Cash";
                break;
        }

        double amountPaid = fine.getAmount();

        if ("Cash".equals(method)) {
            double amountTendered;
            while (true) {
                String amountStr = QueryUtility.promptNonEmpty("Enter Tendered Amount (RM): ");
                try {
                    amountTendered = Double.parseDouble(amountStr);

                    if (amountTendered < fine.getAmount()) {
                        System.out.printf(
                                "ERROR: Exact or full amount required (RM%.2f). No partial payments allowed.%n",
                                fine.getAmount());
                        continue;
                    }

                    amountPaid = fine.getAmount();
                    double change = amountTendered - amountPaid;
                    if (change > 0) {
                        // Omitted repetitive print, it is displayed outside the loop
                    }
                    break;
                } catch (NumberFormatException e) {
                    System.out.println("ERROR: Invalid number format.");
                }
            }

            double change = amountTendered - fine.getAmount();
            if (change > 0) {
                System.out.printf(">>> Change to Return: RM%.2f <<<%n", change);
            }
        } else if ("Card".equals(method)) {
            System.out.println("\n=== Credit Card Payment ===");
            String cardNo = QueryUtility.promptPattern("Enter card number (16 digits, no spaces): ", "^\\d{16}$",
                    "Card number must be exactly 16 digits.");
            String expiry = QueryUtility.promptPattern("Expiry date (MM/YY): ", "^(0[1-9]|1[0-2])/\\d{2}$",
                    "Expiry date must be in MM/YY format.");
            String cvv = QueryUtility.promptPattern("CVV (3 or 4 digits): ", "^\\d{3,4}$",
                    "CVV must be 3 or 4 digits.");

            System.out.println("\nPayment Details:");
            // Only show first 4 and last 4 digits as per the screenshot requirement
            System.out.println("Card: " + cardNo.substring(0, 4) + "****" + cardNo.substring(12));
            System.out.println("Expiry: " + expiry + " | CVV: " + "*".repeat(cvv.length()));

            System.out.println("\nPayment processed successfully!");
        } else if ("Online".equals(method)) {
            System.out.println("\n+--------------------+");
            System.out.println("|        BANK        |");
            System.out.println("+--------------------+");
            System.out.println("|1. Maybank2u        |");
            System.out.println("|2. CIMB             |");
            System.out.println("|3. Public Bank      |");
            System.out.println("|4. RHB              |");
            System.out.println("|5. Ambank           |");
            System.out.println("|6. UOB              |");
            System.out.println("|7. Bank islam       |");
            System.out.println("|8. HSBC online      |");
            System.out.println("|9. Bank rakyat      |");
            System.out.println("+--------------------+");
            System.out.println();

            String bank = QueryUtility.promptPattern("Select your preferred bank (1-9): ", "^[1-9]$",
                    "Please select a valid option (1-9).");
            QueryUtility.promptNonEmpty("Username: ");
            QueryUtility.promptPatternCS("Password: ",
                    "^(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&*(),.?\":{}|<>]).{6,}$",
                    "Password must be at least 6 characters and include uppercase, lowercase, and symbols.");
            System.out.println("\nLogging into " + bank + "...");
        } else if ("QR".equals(method)) {
            System.out.println("\n##################################");
            System.out.println("##    ##   ##########   ##      ##");
            System.out.println("##    ##   ##      ##   ##      ##");
            System.out.println("## ######  ##      ##   ## ###### ");
            System.out.println("## ######  ##      ##   ##      ##");
            System.out.println("##      ## ## #### ##   ##      ##");
            System.out.println("##################################");
            System.out.println("##    ##   ##      ##   ##      ##");
            System.out.println("#### ##  #### #### ##   ######  ##");
            System.out.println("## ######  ##      ##   ##      ##");
            System.out.println("##      ## ## #### ##   ## #### ##");
            System.out.println("##################################");
            System.out.println("##      ## ##      ##   ##      ##");
            System.out.println("## ######  ## #### ##   ######  ##");
            System.out.println("##      ## ##      ##   ##      ##");
            System.out.println("##################################");
            System.out.println("\nScan this QR code to pay.");
            utility.DisplayUtility.pressEnterToContinue();
            System.out.println("\nPayment processed successfully!");
        }

        String libId = currentLibrarianId;
        if (libId == null) {
            libId = "SYSTEM";
        }

        Payment p = paymentCtrl.processPayment(fine.getFineId(), amountPaid, method, libId, borrowCtrl);
        if (p != null) {
            System.out.println("\nPayment successfully");
            displayPrinterReceipt(p);
        } else {
            System.out.println("\u001B[31m\nERROR: " + paymentCtrl.getLastError() + "\u001B[0m");
        }
    }

    /**
     * Called from ReturnBookUI. Shows ONLY the Overdue fine tied to the
     * specific transaction being returned — no Lost/Broken, no other books.
     */
    public void processPayment(String memberId, String transactionId) {
        System.out.println("\n--- Process Fine Payment ---");
        System.out.println("User ID: " + memberId);

        Fine[] out = paymentCtrl.getOutstandingFines();
        Fine[] txnFines = new Fine[out.length];
        int count = 0;
        for (Fine f : out) {
            if (f.getMemberId().equalsIgnoreCase(memberId)
                    && f.getTransactionId().equals(transactionId)) {
                txnFines[count++] = f;
            }
        }

        if (count == 0) {
            System.out.println("No outstanding fine found for this transaction.");
            return;
        }

        controller.BookResourceController brCtrl = new controller.BookResourceController();
        System.out.println("\nOutstanding Fine for this book:");
        System.out.println(
                "-------------------------------------------------------------------------------------------");
        System.out.printf("%-4s %-45s %-10s   %-12s %-12s%n",
                "No.", "Book Title", "Amount", "Reason", "Issue Date");
        System.out.println(
                "-------------------------------------------------------------------------------------------");
        for (int i = 0; i < count; i++) {
            Fine f = txnFines[i];
            String title = "N/A";
            Loan l = borrowCtrl.getByTransactionId(f.getTransactionId());
            if (l != null) {
                entity.BookResource b = brCtrl.getBookById(l.getBookId());
                if (b != null)
                    title = b.getTitle();
            }
            String displayTitle = title.length() > 42 ? title.substring(0, 39) + "..." : title;
            String dateStr = f.getIssueDate() == null ? "N/A" : utility.TimeUtility.formatDate(f.getIssueDate());
            System.out.printf("%-4d %-45s RM%8.2f   %-12s %-12s%n",
                    (i + 1), displayTitle, f.getAmount(), f.getReason(), dateStr);
        }
        System.out.println(
                "-------------------------------------------------------------------------------------------");

        Fine fine = null;
        while (true) {
            String input = QueryUtility.promptNonEmpty("\nSelect a fine to pay (1-" + count + ") or 0 to cancel: ");
            try {
                int sel = Integer.parseInt(input);
                if (sel == 0) {
                    System.out.println("Action cancelled.");
                    return;
                }
                if (sel > 0 && sel <= count) {
                    fine = txnFines[sel - 1];
                    break;
                } else
                    System.out.println("ERROR: Please select a valid number between 1 and " + count + ".");
            } catch (NumberFormatException e) {
                System.out.println("\u001B[31mERROR: Invalid number format.\u001B[0m");
            }
        }

        System.out.printf("Outstanding Amount: RM%.2f%n", fine.getAmount());

        System.out.println("\n+------------------------------------+");
        System.out.println("|          Payment Methods           |");
        System.out.println("+------------------------------------+");
        System.out.println("| 1. Online Banking                  |");
        System.out.println("| 2. Credit Card                     |");
        System.out.println("| 3. QR Payment                      |");
        System.out.println("| 4. Cash                            |");
        System.out.println("| 5. To exit payment                 |");
        System.out.println("+------------------------------------+");

        String methodChoice = QueryUtility.promptPattern("\nEnter your choice (1-5): ", "^[1-5]$",
                "Please select a valid option (1-5).");
        if ("5".equals(methodChoice)) {
            System.out.println("Payment cancelled.");
            return;
        }

        String method = "";
        switch (methodChoice) {
            case "1":
                method = "Online";
                break;
            case "2":
                method = "Card";
                break;
            case "3":
                method = "QR";
                break;
            case "4":
                method = "Cash";
                break;
        }

        double amountPaid = fine.getAmount();
        double amountTendered = amountPaid;

        if ("Cash".equals(method)) {
            while (true) {
                String amountStr = QueryUtility.promptNonEmpty("Enter Tendered Amount (RM): ");
                try {
                    amountTendered = Double.parseDouble(amountStr);
                    if (amountTendered < fine.getAmount()) {
                        System.out.printf("ERROR: Exact or full amount required (RM%.2f).%n", fine.getAmount());
                        continue;
                    }
                    amountPaid = fine.getAmount();
                    double change = amountTendered - amountPaid;
                    if (change > 0)
                        System.out.printf("Change to give: RM%.2f%n", change);
                    break;
                } catch (NumberFormatException e) {
                    System.out.println("ERROR: Invalid number format.");
                }
            }
            double change = amountTendered - fine.getAmount();
            if (change > 0)
                System.out.printf(">>> Change to Return: RM%.2f <<<%n", change);
        } else if ("Card".equals(method)) {
            System.out.println("\n=== Credit Card Payment ===");
            String cardNo = QueryUtility.promptPattern("Enter card number (16 digits, no spaces): ", "^\\d{16}$",
                    "Card number must be exactly 16 digits.");
            String expiry = QueryUtility.promptPattern("Expiry date (MM/YY): ", "^(0[1-9]|1[0-2])/\\d{2}$",
                    "Expiry date must be in MM/YY format.");
            String cvv = QueryUtility.promptPattern("CVV (3 or 4 digits): ", "^\\d{3,4}$",
                    "CVV must be 3 or 4 digits.");
            System.out.println("Card: " + cardNo.substring(0, 4) + "****" + cardNo.substring(12));
            System.out.println("Expiry: " + expiry + " | CVV: " + "*".repeat(cvv.length()));
        } else if ("Online".equals(method)) {
            System.out.println("\n+--------------------+");
            System.out.println("|        BANK        |");
            System.out.println("+--------------------+");
            System.out.println("|1. Maybank2u        |");
            System.out.println("|2. CIMB             |");
            System.out.println("|3. Public Bank      |");
            System.out.println("|4. RHB              |");
            System.out.println("|5. Ambank           |");
            System.out.println("|6. UOB              |");
            System.out.println("|7. Bank islam       |");
            System.out.println("|8. HSBC online      |");
            System.out.println("|9. Bank rakyat      |");
            System.out.println("+--------------------+");
            String bank = QueryUtility.promptPattern("Select your preferred bank (1-9): ", "^[1-9]$",
                    "Please select a valid option (1-9).");
            QueryUtility.promptNonEmpty("Username: ");
            QueryUtility.promptPatternCS("Password (mix of A-z, 0-9, and symbols, min 6): ",
                    "^(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&*(),.?\":{}|<>]).{6,}$",
                    "Password must be at least 6 characters and include uppercase, lowercase, and symbols.");
            System.out.println("\nLogging into bank " + bank + "...");
        } else if ("QR".equals(method)) {
            System.out.println("\n##################################");
            System.out.println("##    ##   ##########   ##      ##");
            System.out.println("##    ##   ##      ##   ##      ##");
            System.out.println("## ######  ##      ##   ## ###### ");
            System.out.println("## ######  ##      ##   ##      ##");
            System.out.println("##################################");
            System.out.println("\nScan this QR code to pay.");
            utility.DisplayUtility.pressEnterToContinue();
        }

        Payment p = paymentCtrl.processPayment(fine.getFineId(), amountPaid, method, currentLibrarianId, borrowCtrl);
        if (p != null) {
            System.out.println("\nPayment successfully");
            displayPrinterReceipt(p);
        } else {
            System.out.println("\u001B[31m\nERROR: " + paymentCtrl.getLastError() + "\u001B[0m");
        }
    }

    public void issueFine() {
        controller.BookResourceController brCtrl = new controller.BookResourceController(); // Reusable controller
        System.out.println("\n--------- Issue New Fine --------- ");
        String memberId;
        while (true) {
            memberId = QueryUtility.promptPattern("Enter User ID (or 0 to cancel): ", "(?i)^2\\d{6}$|^P\\d+$|^0$",
                    "Invalid User ID format.");
            if (memberId.equals("0")) {
                System.out.println("Action cancelled. Escaping to menu...");
                return;
            }
            if (borrowCtrl.isValidUser(memberId.toUpperCase())) {
                memberId = memberId.toUpperCase();
                break;
            }
            System.out.println("ERROR: User ID is not registered in the system.");
        }
        String txnId = "N/A";
        Loan[] userLoans = borrowCtrl.getAllRecords();
        // Count loans for this specific member
        int userLoanCount = 0;
        for (Loan l : userLoans) {
            if (l.getUserId().equalsIgnoreCase(memberId)) {
                userLoanCount++;
            }
        }

        if (userLoanCount == 0) {
            System.out.println(
                    "ERROR: This user has no borrowing records. Fines must be strictly tied to a specific borrowing transaction.");
            return;
        }

        System.out.println("\nSelect Related Transaction ID:");
        System.out.println("---------------------------------------------------------------------------------------------------------");
        System.out.printf("%-4s %-18s %-32s %-12s %-10s%n", "No.", "Transaction ID", "Book Title", "Borrowed Date", "Status");
        System.out.println("---------------------------------------------------------------------------------------------------------");
        
        Loan[] filteredLoans = new Loan[userLoanCount];
        int index = 0;

        for (Loan l : userLoans) {
            if (l.getUserId().equalsIgnoreCase(memberId)) {
                filteredLoans[index] = l;
                
                // Fetch title for display (limit to 32 chars for alignment)
                String title = "N/A";
                entity.BookResource b = brCtrl.getBookById(l.getBookId());
                if (b != null) {
                    title = b.getTitle();
                    if (title.length() > 32) title = title.substring(0, 29) + "...";
                }
                
                System.out.printf("%-4d [%-16s] %-32s %-12s %-10s%n", 
                        (index + 1), l.getTransactionId(), title, TimeUtility.formatDate(l.getBorrowDate()), l.getStatus());
                index++;
            }
        }
        System.out.println("---------------------------------------------------------------------------------------------------------");

        while (true) {
            String choice = QueryUtility
                    .promptNonEmpty("Select a transaction (1-" + userLoanCount + ") or 0 to Cancel: ");
            try {
                int c = Integer.parseInt(choice);
                if (c == 0) {
                    System.out.println("Action cancelled. Escaping to menu...");
                    return;
                } else if (c > 0 && c <= userLoanCount) {
                    txnId = filteredLoans[c - 1].getTransactionId();
                    break;
                }
            } catch (NumberFormatException e) {
            }
            System.out.println("ERROR: Please select a valid option.");
        }

        System.out.println("\nSelect Fine Reason:");
        System.out.println("1. Lost");
        System.out.println("2. Damaged");
        System.out.println("3. Other");
        String reasonStr;
        while (true) {
            String reasonOpt = QueryUtility.promptPattern("Choice (1-3): ", "^[1-3]$", "Invalid option.");
            if (reasonOpt.equals("1")) {
                reasonStr = "Lost";
                break;
            } else if (reasonOpt.equals("2")) {
                System.out.println("\nDetailed Damage Assessment:");
                System.out.println("1. Damage 20% (Minor: Charge 20%)");
                System.out.println("2. Damage 40% (Major: Charge 40%)");
                System.out.println("3. Damage 60% (Structural/Total Loss: Charge 60%)");
                String sub = QueryUtility.promptPattern("Choice (1-3): ", "^[1-3]$", "Invalid option.");
                if ("1".equals(sub)) reasonStr = "Damaged (Minor: 20%)";
                else if ("2".equals(sub)) reasonStr = "Damaged (Major: 40%)";
                else reasonStr = "Damaged (Structural: 60%)";
                break;
            } else {
                reasonStr = QueryUtility.promptNonEmpty("Enter specific reason: ");
                break;
            }
        }

        double amount = 0.0;
        String calcLabel = "N/A";
        Loan l = null;
        entity.BookResource b = null;

        if (reasonStr.equals("Lost") || reasonStr.startsWith("Damaged")) {
            l = borrowCtrl.getByTransactionId(txnId);
            if (l != null) {
                b = brCtrl.getBookById(l.getBookId());
                if (b != null && b.getPrice() > 0) {
                    if (reasonStr.equals("Lost")) {
                        amount = b.getPrice();
                        calcLabel = String.format("RM %.2f x 100%% (Lost Book)", b.getPrice());
                    } else if (reasonStr.contains("20%")) {
                        amount = b.getPrice() * 0.2;
                        calcLabel = String.format("RM %.2f x 20%% (Minor Damage)", b.getPrice());
                    } else if (reasonStr.contains("40%")) {
                        amount = b.getPrice() * 0.4;
                        calcLabel = String.format("RM %.2f x 40%% (Major Damage)", b.getPrice());
                    } else if (reasonStr.contains("60%")) {
                        amount = b.getPrice() * 0.6; // 60%
                        calcLabel = String.format("RM %.2f x 60%% (Structural/Total Loss)", b.getPrice());
                    }
                    
                    // Defense in Depth: Even if price is low (e.g. RM 5), enforce RM 10 minimum for damage
                    if (amount < 10.0) {
                        amount = 10.0;
                        calcLabel += " (Minimum RM 10.00 Applied)";
                    }
                } else if (b != null) {
                    // price is 0.0 or less
                    System.out.println("\n\u001B[31m[CRITICAL] Book price is missing (RM 0.00).\u001B[0m");
                    amount = QueryUtility.promptAmount("Please enter manual assessment (Min RM 10.00, or 0 to cancel): ", 10.0, true);
                    if (amount == -1.0) {
                        System.out.println("Action cancelled.");
                        return;
                    }
                    calcLabel = "Manual Assessment (Zero-Price Book)";
                }
            }
            if (amount <= 0) {
                // Final fallback for missing loan or book
                amount = 10.0;
                calcLabel = "Default Baseline (Record Missing)";
            }
        } else {
            while (true) {
                String amtStr = QueryUtility.promptNonEmpty("Enter Fine Amount (RM): ");
                try {
                    amount = Double.parseDouble(amtStr);
                    if (amount < 1.0) {
                        System.out.println("ERROR: Fine amount must be at least RM 1.00.");
                        continue;
                    }
                    if (amount > 150.0) {
                        System.out.println("ERROR: Fine amount exceeds the RM 150.00 safety limit. Please verify.");
                        continue;
                    }
                    break;
                } catch (NumberFormatException e) {
                    System.out.println("ERROR: Invalid number format. Please enter a valid decimal number.");
                }
            }
            calcLabel = "Manual Assessment (Other Reason)";
        }

        // Display Calculation Breakdown & Punishment Description
        System.out.println("\nFine Calculation Summary:");
        System.out.println("---------------------------");
        System.out.println("Logic Used : " + calcLabel);
        System.out.println("Total Fine : RM " + String.format("%.2f", amount));
        System.out.println("---------------------------");
        System.out.println("\u001B[31m[SYSTEM WARNING]: This member's borrowing status is now BLOCKED until this fine is settled.\u001B[0m\n");

        String libId = currentLibrarianId;
        if (libId == null) {
            while (true) {
                libId = QueryUtility.promptPattern("Enter Issued By (Librarian ID): ", "(?i)^L\\d+$",
                        "Invalid Librarian ID format.");
                if (borrowCtrl.isValidLibrarian(libId.toUpperCase())) {
                    libId = libId.toUpperCase();
                    break;
                }
                System.out.println("ERROR: Librarian ID is not registered.");
            }
        } else {
            System.out.println("Issued By (Librarian ID): " + libId);
        }

        Fine f = paymentCtrl.issueFine(memberId, txnId, amount, reasonStr, libId, borrowCtrl);
        if (f != null) {
            System.out.println("\nSUCCESS: Fine issued.");
            
            // Custom Requirement: Decrease total quantity if Lost or Damaged (60%)
            if (reasonStr.equals("Lost") || reasonStr.contains("60%")) {
                l = borrowCtrl.getByTransactionId(txnId);
                if (l != null) {
                    b = brCtrl.getBookById(l.getBookId());
                    if (b != null && b.getQuantity() > 0) {
                        // total inventory: quantity = quantity - 1
                        brCtrl.updateBook(b.getBookId(), null, null, null, null, 0, b.getQuantity() - 1, -1, -1.0);
                        
                        // Also update the loan status to "Lost" or "Damaged (60%)" to close the transaction
                        borrowCtrl.updateLoanStatus(txnId, reasonStr);
                        
                        // LOG ASSET DISCARD
                        brCtrl.logDiscard(b.getBookId(), reasonStr + " (Manual)", "Librarian/" + memberId);

                        System.out.println("\n\u001B[33m[SYSTEM NOTE]: This book copy has been officially removed from library assets.\u001B[0m");
                        System.out.println("\u001B[33m[SYSTEM NOTE]: Total Inventory for '" + b.getTitle() + "' decreased to " + (b.getQuantity()) + ".\u001B[0m");
                        System.out.println("\u001B[33m[SYSTEM NOTE]: Related borrowing record (" + txnId + ") has been marked as '" + reasonStr + "' and closed.\u001B[0m");
                        
                        // ADDITIONAL LIBRARIAN PROMPT (RED ALERT)
                        System.out.println("\n\u001B[31;1;4m[CRITICAL ALERT: BORROWING BLOCKED]\u001B[0m");
                        System.out.println("\u001B[31mThe user's borrowing privileges have been revoked immediately due to this unpaid fine.\u001B[0m");
                        System.out.println("\u001B[31mAdvise the student to settle the RM " + String.format("%.2f", f.getAmount()) + " fine via 'Process Fine Payment' to lift the block.\u001B[0m");
                    }
                }
            }

            System.out.println(
                    "---------------------------------------------------------------------------------------------------------------");
            System.out.printf("%-15s %-12s %-18s %-13s %-12s %-12s %-12s %-10s%n", "Fine ID", "User ID", "Transaction",
                    "Amount", "Reason", "Issue Date", "Payment Date", "Status");
            System.out.println(
                    "---------------------------------------------------------------------------------------------------------------");
            System.out.println(f.toString());
            System.out.println(
                    "-------------------------------------------------------------------------------------------------------------");

            // Check if user should be blocked
            if (paymentCtrl.isBorrowingBlocked(memberId)) {
                System.out.println("\nWARNING: User " + memberId
                        + " has exceeded the fine threshold and should be blocked from borrowing.");
            }
        } else {
            System.out.println("\nERROR: " + paymentCtrl.getLastError());
        }
    }

    public void waiveFine() {
        System.out.println("\n---------- Waive Fine ----------");
        String memberId;
        while (true) {
            memberId = QueryUtility.promptPattern("Enter User ID (or 0 to cancel): ", "(?i)^2\\d{6}$|^P\\d+$|^0$",
                    "Invalid User ID format.");
            if (memberId.equals("0")) {
                System.out.println("Action cancelled. Escaping to menu...");
                return;
            }
            if (borrowCtrl.isValidUser(memberId.toUpperCase())) {
                memberId = memberId.toUpperCase();
                break;
            }
            System.out.println("ERROR: User ID is not registered in the system.");
        }

        // Show outstanding fines for this user
        Fine[] out = paymentCtrl.getOutstandingFines();
        Fine[] userFines = new Fine[out.length];
        int count = 0;
        for (Fine f : out) {
            if (f.getMemberId().equalsIgnoreCase(memberId)) {
                userFines[count++] = f;
            }
        }

        if (count == 0) {
            System.out.println("This user has no outstanding fines.");
            return;
        }

        controller.BookResourceController brCtrl = new controller.BookResourceController();
        System.out.println("\nOutstanding Fines for " + memberId + ":");
        System.out.println(
                "-------------------------------------------------------------------------------------------");
        System.out.printf("%-4s %-45s %-10s   %-12s %-12s%n",
                "No.", "Book Title", "Amount", "Reason", "Issue Date");
        System.out.println(
                "-------------------------------------------------------------------------------------------");
        for (int i = 0; i < count; i++) {
            Fine f = userFines[i];
            String title = "N/A";
            if (!f.getTransactionId().equals("N/A")) {
                Loan l = borrowCtrl.getByTransactionId(f.getTransactionId());
                if (l != null) {
                    entity.BookResource b = brCtrl.getBookById(l.getBookId());
                    if (b != null)
                        title = b.getTitle();
                }
            }
            String displayTitle = title.equals("N/A") ? f.getFineId()
                    : (title.length() > 42 ? title.substring(0, 39) + "..." : title);
            String dateStr = f.getIssueDate() == null ? "N/A" : utility.TimeUtility.formatDate(f.getIssueDate());

            System.out.printf("%-4d %-45s RM%8.2f   %-12s %-12s%n",
                    (i + 1), displayTitle, f.getAmount(), f.getReason(), dateStr);
        }
        System.out.println(
                "-------------------------------------------------------------------------------------------");

        Fine fine = null;
        String fineId = "";
        while (true) {
            String input = QueryUtility.promptNonEmpty("\nSelect a fine to waive (1-" + count + ") or 0 to cancel: ");
            try {
                int sel = Integer.parseInt(input);
                if (sel == 0) {
                    System.out.println("Action cancelled. Escaping to menu...");
                    return;
                }
                if (sel > 0 && sel <= count) {
                    fine = userFines[sel - 1];
                    fineId = fine.getFineId();
                    break;
                } else {
                    System.out.println("ERROR: Please select a valid number between 1 and " + count + ".");
                }
            } catch (NumberFormatException e) {
                System.out.println("ERROR: Invalid number format.");
            }
        }
        String adminId = currentLibrarianId;
        if (adminId == null || adminId.isEmpty()) {
            adminId = "SYSTEM";
        }

        if (paymentCtrl.waiveFine(fineId.toUpperCase(), adminId, borrowCtrl)) {
            System.out.println("\nSUCCESS: Fine " + fineId + " has been waived by Librarian " + adminId + ".");
        } else {
            System.out.println("\nERROR: " + paymentCtrl.getLastError());
        }
    }

    public void viewOutstandingFines(String memberId) {
        System.out.println("\n--- Outstanding Fines for User: " + memberId + " ---");
        Fine[] out = paymentCtrl.getOutstandingFines();
        int count = 0;
        for (Fine f : out) {
            if (f.getMemberId().equalsIgnoreCase(memberId))
                count++;
        }
        if (count == 0) {
            System.out.println("No outstanding fines.");
            return;
        }

        // We need to fetch book titles. We can use BorrowingController to get the loan,
        // then BookResourceController to get the title.
        controller.BookResourceController brCtrl = new controller.BookResourceController();

        System.out.println(
                "---------------------------------------------------------------------------------");
        System.out.printf("%-45s %-10s   %-12s %-12s%n",
                "Book Title", "Amount", "Reason", "Issue Date");
        System.out.println(
                "---------------------------------------------------------------------------------");
        for (Fine f : out) {
            if (f.getMemberId().equalsIgnoreCase(memberId)) {
                String title = "N/A";
                if (!f.getTransactionId().equals("N/A")) {
                    Loan l = borrowCtrl.getByTransactionId(f.getTransactionId());
                    if (l != null) {
                        entity.BookResource b = brCtrl.getBookById(l.getBookId());
                        if (b != null)
                            title = b.getTitle();
                    }
                }

                String dateStr = f.getIssueDate() == null ? "N/A" : utility.TimeUtility.formatDate(f.getIssueDate());

                String truncatedTitle = title.length() > 42 ? title.substring(0, 39) + "..." : title;
                System.out.printf("%-45s RM%8.2f   %-12s %-12s%n",
                        truncatedTitle, f.getAmount(), f.getReason(), dateStr);
            }
        }
        System.out.println(
                "---------------------------------------------------------------------------------");
    }

    public void viewOutstandingFines() {
        System.out.println("\n--- Outstanding Fines Table ---");
        Fine[] out = paymentCtrl.getOutstandingFines();
        if (out.length == 0) {
            System.out.println("No outstanding fines.");
            return;
        }

        controller.BookResourceController brCtrl = new controller.BookResourceController();

        System.out.println(
                "----------------------------------------------------------------------------------");
        System.out.printf("%-45s %-10s   %-12s %-12s%n",
                "Book Title", "Amount", "Reason", "Issue Date");
        System.out.println(
                "----------------------------------------------------------------------------------");
        for (Fine f : out) {
            // NEW: Filter out non-active users for Real-time Snapshot
            if (!borrowCtrl.isValidUser(f.getMemberId())) continue;

            String title = "N/A";
            if (!f.getTransactionId().equals("N/A")) {
                Loan l = borrowCtrl.getByTransactionId(f.getTransactionId());
                if (l != null) {
                    entity.BookResource b = brCtrl.getBookById(l.getBookId());
                    if (b != null)
                        title = b.getTitle();
                }
            }

            String dateStr = f.getIssueDate() == null ? "N/A" : utility.TimeUtility.formatDate(f.getIssueDate());

            String truncatedTitle = title.length() > 42 ? title.substring(0, 39) + "..." : title;
            System.out.printf("%-45s RM%8.2f   %-12s %-12s%n",
                    truncatedTitle, f.getAmount(), f.getReason(), dateStr);
        }
        System.out.println(
                "----------------------------------------------------------------------------------");
    }

    public void viewPaymentHistory() {
        System.out.println("\n--- User Payment History ---");
        String memberId;
        while (true) {
            memberId = QueryUtility.promptPattern("Enter User ID (or 0 to cancel): ", "(?i)^2\\d{6}$|^P\\d+$|^0$",
                    "Invalid User ID format.");
            if (memberId.equals("0")) {
                System.out.println("Action cancelled. Escaping to menu...");
                return;
            }
            if (borrowCtrl.isValidUser(memberId.toUpperCase())) {
                memberId = memberId.toUpperCase();
                break;
            }
            System.out.println("ERROR: User ID is not registered in the system.");
        }

        Payment[] history = paymentCtrl.getPaymentHistory(memberId);
        if (history.length == 0) {
            System.out.println("No payments found for User " + memberId);
            return;
        }

        System.out.println(
                "------------------------------------------------------------------------------------------");
        System.out.printf("%-18s %-15s %-10s   %-12s %-15s %-15s%n",
                "Payment ID", "Fine ID", "Amount", "Pay Date", "Method", "Processed By");
        System.out.println(
                "------------------------------------------------------------------------------------------");
        for (Payment p : history) {
            System.out.println(p.toString());
        }
        System.out.println(
                "------------------------------------------------------------------------------------------");
    }

    public void generateReports() {
        System.out.println("\n--- Collection Reports ---");
        System.out.println("1. Daily Collection Report");
        System.out.println("2. Monthly Collection Report");
        System.out.println("3. Waived Fines Audit Report");
        System.out.println("4. Discarded Assets Report (Inventory Loss)");
        System.out.println("0. Return to Menu");
        String opt = QueryUtility.promptPattern("Select option (0-4): ", "^[0-4]$", "Please select 0-4.");
        if ("0".equals(opt))
            return;

        if ("3".equals(opt)) {
            viewWaivedFinesReport();
            return;
        }
        
        if ("4".equals(opt)) {
            viewDiscardedAssetsReport();
            return;
        }

        if ("1".equals(opt)) {
            while (true) {
                System.out.println("\n--- Daily Collection Report ---");
                String dayStr = QueryUtility.promptPattern("Enter Day (1-31) or 0 to cancel: ", "^(0?[0-9]|[12][0-9]|3[01])$", "Day must be 1-31.");
                if ("0".equals(dayStr)) return;

                String monthStr = QueryUtility.promptPattern("Enter Month (1-12) or 0 to cancel: ", "^(0?[0-9]|1[0-2])$", "Month must be 1-12.");
                if ("0".equals(monthStr)) return;

                String yearStr = QueryUtility.promptPattern("Enter Year (yyyy) or 0 to cancel: ", "^(20\\d{2}|0)$", "Year must be yyyy (e.g. 2026).");
                if ("0".equals(yearStr)) return;

                int day = Integer.parseInt(dayStr);
                int month = Integer.parseInt(monthStr);
                int year = Integer.parseInt(yearStr);

                try {
                    LocalDate target = LocalDate.of(year, month, day);
                    if (target.isAfter(LocalDate.now())) {
                        System.out.println("\u001B[31mERROR: Future dates are not allowed for collection reports. Please try again.\u001B[0m");
                        continue;
                    }

                    // PAYMENT METHOD FILTER
                    System.out.println("\nFilter by Payment Method?");
                    System.out.println("1. Cash   2. Card   3. Online   4. QR   0. Show All");
                    String filterOpt = QueryUtility.promptPattern("Select (0-4): ", "^[0-4]$", "Please select 0-4.");
                    String targetMethod = null;
                    if ("1".equals(filterOpt)) targetMethod = "Cash";
                    else if ("2".equals(filterOpt)) targetMethod = "Card";
                    else if ("3".equals(filterOpt)) targetMethod = "Online";
                    else if ("4".equals(filterOpt)) targetMethod = "QR";

                    Payment[] reportData = paymentCtrl.getPaymentsByDate(target);

                    System.out.println("\n--- Daily Collection Report for " + TimeUtility.formatDate(target) + (targetMethod == null ? "" : " [" + targetMethod + " Only]") + " ---");
                    System.out.println("-------------------------------------------------------------------------------------------");
                    System.out.printf("%-18s %-15s %-10s   %-12s %-15s %-15s%n",
                            "Payment ID", "Fine ID", "Amount", "Pay Date", "Method", "Processed By");
                    System.out.println("-------------------------------------------------------------------------------------------");
                    
                    double overdueSub = 0.0, damageSub = 0.0, otherSub = 0.0;
                    double m_cash = 0, m_card = 0, m_online = 0, m_qr = 0;
                    
                    int displayedCount = 0;
                    double displayedTotal = 0.0;

                    for (Payment p : reportData) {
                        double amt = p.getAmountPaid();
                        String method = p.getPaymentMethod();
                        
                        // Global Totals for Summary
                        if ("Cash".equalsIgnoreCase(method)) m_cash += amt;
                        else if ("Card".equalsIgnoreCase(method)) m_card += amt;
                        else if ("Online".equalsIgnoreCase(method)) m_online += amt;
                        else if ("QR".equalsIgnoreCase(method)) m_qr += amt;

                        // Filter display
                        if (targetMethod != null && !targetMethod.equalsIgnoreCase(method)) continue;

                        System.out.println(p.toString());
                        displayedTotal += amt;
                        displayedCount++;
                        
                        // Categorize based on Fine reason
                        String reason = "Other";
                        Fine f = paymentCtrl.getFineById(p.getFineId());
                        if (f != null) {
                            reason = f.getReason();
                        }
                        
                        if (reason.contains("Overdue")) overdueSub += amt;
                        else if (reason.contains("Damaged") || reason.contains("Lost") || reason.contains("Structural")) damageSub += amt;
                        else otherSub += amt;
                    }
                    
                    System.out.println("-------------------------------------------------------------------------------------------");
                    System.out.printf("Summary Breakdown (All Methods for this Day):%n");
                    System.out.printf("  - Cash: RM%8.2f | Card: RM%8.2f | Online: RM%8.2f | QR: RM%8.2f%n", m_cash, m_card, m_online, m_qr);
                    System.out.println("-------------------------------------------------------------------------------------------");
                    System.out.printf("Category Breakdown (Filtered View):%n");
                    System.out.printf("  - Overdue Fines:     RM%8.2f%n", overdueSub);
                    System.out.printf("  - Damage/Lost Fines: RM%8.2f%n", damageSub);
                    System.out.printf("  - Other/Manual:      RM%8.2f%n", otherSub);
                    System.out.printf("\nFiltered Total: RM%.2f from %d payment(s).%n", displayedTotal, displayedCount);
                    break;
                } catch (java.time.DateTimeException e) {
                    System.out.println("\u001B[31mERROR: Invalid calendar date (e.g., February 30th or non-leap year). Please try again.\u001B[0m");
                } catch (Exception e) {
                    System.out.println("ERROR: Could not process report. " + e.getMessage());
                }
            }
        } else if ("2".equals(opt)) {
            while (true) {
                String monthStr = QueryUtility.promptPattern("Enter Month (1-12) or 0 to cancel: ",
                        "^(0?[1-9]|1[0-2]|0)$",
                        "Invalid month. Please enter 1-12.");
                if ("0".equals(monthStr))
                    return;

                String yearStr = QueryUtility.promptPattern("Enter Year (yyyy): ", "^20\\d{2}$",
                        "Invalid year format. Use yyyy (e.g. 2026).");

                int month = Integer.parseInt(monthStr);
                int year = Integer.parseInt(yearStr);

                if (LocalDate.of(year, month, 1).isAfter(LocalDate.now().withDayOfMonth(1))) {
                    System.out.println("\u001B[31mERROR: Future periods are not allowed for collection reports. Please try again.\u001B[0m");
                    continue;
                }

                // PAYMENT METHOD FILTER
                System.out.println("\nFilter by Payment Method?");
                System.out.println("1. Cash   2. Card   3. Online   4. QR   0. Show All");
                String filterOpt = QueryUtility.promptPattern("Select (0-4): ", "^[0-4]$", "Please select 0-4.");
                String targetMethod = null;
                if ("1".equals(filterOpt)) targetMethod = "Cash";
                else if ("2".equals(filterOpt)) targetMethod = "Card";
                else if ("3".equals(filterOpt)) targetMethod = "Online";
                else if ("4".equals(filterOpt)) targetMethod = "QR";

                Payment[] reportData = paymentCtrl.getPaymentsByMonth(month, year);
                System.out.println("\n--- Monthly Collection Report for " + month + "/" + year + (targetMethod == null ? "" : " [" + targetMethod + " Only]") + " ---");
                System.out.println("-------------------------------------------------------------------------------------------");
                System.out.printf("%-18s %-15s %-10s   %-12s %-15s %-15s%n",
                        "Payment ID", "Fine ID", "Amount", "Pay Date", "Method", "Processed By");
                System.out.println("-------------------------------------------------------------------------------------------");
                
                double overdueSub = 0.0, damageSub = 0.0, otherSub = 0.0;
                double m_cash = 0, m_card = 0, m_online = 0, m_qr = 0;
                int displayedCount = 0;
                double displayedTotal = 0.0;

                for (Payment p : reportData) {
                    double amt = p.getAmountPaid();
                    String method = p.getPaymentMethod();

                    // Global Totals
                    if ("Cash".equalsIgnoreCase(method)) m_cash += amt;
                    else if ("Card".equalsIgnoreCase(method)) m_card += amt;
                    else if ("Online".equalsIgnoreCase(method)) m_online += amt;
                    else if ("QR".equalsIgnoreCase(method)) m_qr += amt;

                    // Filter
                    if (targetMethod != null && !targetMethod.equalsIgnoreCase(method)) continue;

                    System.out.println(p.toString());
                    displayedTotal += amt;
                    displayedCount++;
                    
                    // Categorize
                    String reason = "Other";
                    Fine f = paymentCtrl.getFineById(p.getFineId());
                    if (f != null) reason = f.getReason();
                    
                    if (reason.contains("Overdue")) overdueSub += amt;
                    else if (reason.contains("Damaged") || reason.contains("Lost") || reason.contains("Structural")) damageSub += amt;
                    else otherSub += amt;
                }
                
                System.out.println("-------------------------------------------------------------------------------------------");
                System.out.printf("Summary Breakdown (All Methods for this Month):%n");
                System.out.printf("  - Cash: RM%8.2f | Card: RM%8.2f | Online: RM%8.2f | QR: RM%8.2f%n", m_cash, m_card, m_online, m_qr);
                System.out.println("-------------------------------------------------------------------------------------------");
                System.out.printf("Category Breakdown (Filtered View):%n");
                System.out.printf("  - Overdue Fines:     RM%8.2f%n", overdueSub);
                System.out.printf("  - Damage/Lost Fines: RM%8.2f%n", damageSub);
                System.out.printf("  - Other/Manual:      RM%8.2f%n", otherSub);
                System.out.printf("\nFiltered Total: RM%.2f from %d payment(s).%n", displayedTotal, displayedCount);
                break;
            }
        }
    }

    public void viewWaivedFinesReport() {
        System.out.println("\n--- Waived Fines Audit Report ---");
        Fine[] allFines = paymentCtrl.getAllFines();
        Payment[] allPayments = paymentCtrl.getAllPayments();
        controller.UserController userCtrl = new controller.UserController();

        int count = 0;

        System.out.println("---------------------------------------------------------------------------------------------------------------------------------");
        System.out.printf("%-10s %-15s %-12s %-25s %-15s %-25s%n",
                "Fine ID", "Member ID", "Original", "Reason", "Issue Date", "Approved By");
        System.out.println("---------------------------------------------------------------------------------------------------------------------------------");

        for (Fine f : allFines) {
            if ("Waived".equals(f.getStatus())) {
                String approvedBy = "Unknown Librarian";

                // Dynamic Cross-reference: Find the specific 'Waive' record in Payment table
                for (Payment p : allPayments) {
                    if (p.getFineId().equals(f.getFineId()) && "Waived".equalsIgnoreCase(p.getPaymentMethod())) {
                        String libId = p.getProcessedBy() != null ? p.getProcessedBy().trim() : "N/A";
                        entity.User user = userCtrl.getUserById(libId);
                        if (user != null) {
                            approvedBy = String.format("%s (%s)", libId, user.getName());
                        } else {
                            // If user folder doesn't have this ID (e.g. legacy data P09), stay as ID
                            approvedBy = libId;
                        }
                        break;
                    }
                }

                // DATA SANITIZATION: Remove tabs and trim to prevent 'shifting' in console
                String fId = f.getFineId().trim().replace("\t", " ");
                String mId = f.getMemberId().trim().replace("\t", " ");
                String reason = f.getReason().trim().replace("\t", " ");
                String dateStr = utility.TimeUtility.formatDate(f.getIssueDate()).trim();
                String amountStr = String.format("RM %.2f", f.getAmount());
                approvedBy = approvedBy.trim().replace("\t", " ");

                // Limit length to 25 to prevent layout breaking
                if (approvedBy.length() > 25) approvedBy = approvedBy.substring(0, 22) + "...";

                System.out.printf("%-10s %-15s %-12s %-25s %-15s %-25s%n",
                        fId, mId, amountStr, reason, dateStr, approvedBy);
                count++;
            }
        }

        if (count == 0) {
            System.out.println("No waived fines found in history.");
        }
        System.out.println("-----------------------------------------------------------------------------------------------------------");
        System.out.println("Total Waived Records: " + count);
    }

    public void viewDiscardedAssetsReport() {
        System.out.println("\n--- Discarded Assets Report (Inventory Loss) ---");
        controller.BookResourceController brCtrl = new controller.BookResourceController();
        java.util.List<String> logs = brCtrl.getDiscardLogs();
        
        System.out.println("-----------------------------------------------------------------------------------------------------------");
        System.out.printf("%-12s %-10s %-40s %-20s %-15s%n", 
                "Date", "Book ID", "Title", "Reason", "By Librarian");
        System.out.println("-----------------------------------------------------------------------------------------------------------");
        
        for (String log : logs) {
            String[] parts = log.split("\\|"); // Format: Date|ID|Title|Reason|Lib
            if (parts.length >= 5) {
                String truncatedTitle = parts[2].length() > 37 ? parts[2].substring(0, 37) + "..." : parts[2];
                System.out.printf("%-12s %-10s %-40s %-20s %-15s%n", 
                        parts[0], parts[1], truncatedTitle, parts[3], parts[4]);
            }
        }
        
        if (logs.isEmpty()) {
            System.out.println("No discarded assets found in history.");
        }
        System.out.println("-----------------------------------------------------------------------------------------------------------");
        System.out.println("Total Discarded Assets: " + logs.size());
    }

    public void viewHighestFines() {
        // Find user with highest total unpaid fines
        System.out.println("\n---------- Users with Highest Fines ----------");
        Fine[] out = paymentCtrl.getOutstandingFines();

        // Simple distinct extraction and aggregation
        // Uses arrays as ADT tools might be limited
        String[] uniqueIds = new String[out.length];
        double[] amounts = new double[out.length];
        int uniqueCount = 0;

        for (Fine f : out) {
            // NEW: Filter out non-active users for Real-time Snapshot
            if (!borrowCtrl.isValidUser(f.getMemberId())) continue;

            int foundIdx = -1;
            for (int i = 0; i < uniqueCount; i++) {
                if (uniqueIds[i].equals(f.getMemberId())) {
                    foundIdx = i;
                    break;
                }
            }
            if (foundIdx == -1) {
                uniqueIds[uniqueCount] = f.getMemberId();
                amounts[uniqueCount] = f.getAmount();
                uniqueCount++;
            } else {
                amounts[foundIdx] += f.getAmount();
            }
        }

        // Sort descending
        for (int i = 0; i < uniqueCount - 1; i++) {
            for (int j = 0; j < uniqueCount - i - 1; j++) {
                if (amounts[j] < amounts[j + 1]) {
                    double t = amounts[j];
                    amounts[j] = amounts[j + 1];
                    amounts[j + 1] = t;
                    String ts = uniqueIds[j];
                    uniqueIds[j] = uniqueIds[j + 1];
                    uniqueIds[j + 1] = ts;
                }
            }
        }

        if (uniqueCount == 0) {
            System.out.println("No fines recorded.");
            return;
        }

        System.out.println("Top 5 Users with Highest Unpaid Fines:");
        int limit = Math.min(5, uniqueCount);
        for (int i = 0; i < limit; i++) {
            System.out.printf("%d. User ID: %-10s | Total Fine: RM%.2f%n", (i + 1), uniqueIds[i], amounts[i]);
        }
    }

    private void displayPrinterReceipt(Payment p) {
        String dateStr = utility.TimeUtility.formatDate(p.getPaymentDate());

        String bookTitle = "N/A";
        String memberId = "Unknown";
        Fine fine = paymentCtrl.getFineById(p.getFineId());
        if (fine != null) {
            memberId = fine.getMemberId();
            if (!fine.getTransactionId().equals("N/A")) {
                Loan l = borrowCtrl.getByTransactionId(fine.getTransactionId());
                if (l != null) {
                    controller.BookResourceController brCtrl = new controller.BookResourceController();
                    entity.BookResource b = brCtrl.getBookById(l.getBookId());
                    if (b != null)
                        bookTitle = b.getTitle();
                }
            }
        }

        System.out.println("\n=======================================================");
        System.out.println("                  PAYMENT RECEIPT");
        System.out.println("=======================================================");
        System.out.printf("Receipt ID    : %s%n", p.getPaymentId());
        System.out.printf("Date          : %s%n", dateStr);
        System.out.printf("Processed By  : %s%n", p.getProcessedBy());
        System.out.println("-------------------------------------------------------");
        System.out.printf("User ID       : %s%n", memberId);
        System.out.printf("Fine ID       : %s%n", p.getFineId());
        if (!bookTitle.equals("N/A")) {
            System.out.printf("Book Title    : %s%n", bookTitle);
        }
        System.out.printf("Method        : %s%n", p.getPaymentMethod());
        System.out.println("-------------------------------------------------------");
        System.out.printf("AMOUNT PAID   : RM %.2f%n", p.getAmountPaid());
        System.out.println("=======================================================\n");
    }
}