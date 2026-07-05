package boundary;

import controller.BorrowingController;
import controller.BookResourceController;
import entity.BookResource;
import entity.Loan;
import utility.DisplayUtility;
import utility.QueryUtility;
import utility.TimeUtility;

/**
 * @author Tan Chun Jie
 * Description: UI class that handles reporting and history viewing with paginated views.
 */
public class ReportUI {

    private BorrowingController controller;
    private BookResourceController bookCtrl;

    public ReportUI(BorrowingController controller, BookResourceController bookCtrl) {
        this.controller = controller;
        this.bookCtrl = bookCtrl;
    }

    // ── View All Borrowing History ────────────────────────────────────────────

    public void viewAllHistory() {
        Loan[] all = controller.getAllRecords();
        if (all.length == 0) {
            System.out.println("\nNo borrowing records found.");
            DisplayUtility.pressEnterToContinue();
            return;
        }
        displayPaginatedReport(all, "ALL BORROWING HISTORY REPORT");
    }

    // ── Search by User ID ─────────────────────────────────────────────────────

    public void searchByUserId() {
        System.out.println("\n--- Search Borrowing History by User ID ---");
        String userId;
        while (true) {
            userId = QueryUtility.promptPattern(
                    "Enter User ID (Student: 2xxxxxx, Staff: S...): ",
                    "(?i)^2\\d{6}$|^[sS]\\d{3}$",
                    "User ID must be a Student ID (7 digits starting with 2) or Staff ID (starts with S followed by 3 digits).");
            if (controller.isValidUser(userId))
                break;
            System.out.println("ERROR: User ID is not registered.");
        }

        Loan[] records = controller.getByUserId(userId);
        if (records.length == 0) {
            System.out.println("\nNo records found for User ID: " + userId);
            DisplayUtility.pressEnterToContinue();
            return;
        }
        displayPaginatedReport(records, "BORROWING HISTORY FOR " + userId.toUpperCase());
    }

    // ── Search by Transaction ID ──────────────────────────────────────────────

    public void searchByTransactionId() {
        System.out.println("\n--- Search Borrowing History by Transaction ID ---");
        String txnId = QueryUtility.promptNonEmpty("Enter Transaction ID: ");
        Loan r = controller.getByTransactionId(txnId.toUpperCase());
        if (r == null) {
            System.out.println("\nNo record found for Transaction ID: " + txnId.toUpperCase());
            DisplayUtility.pressEnterToContinue();
            return;
        }
        displayPaginatedReport(new Loan[]{r}, "TRANSACTION RECORD: " + txnId.toUpperCase());
    }

    // ── View Overdue Books Report ─────────────────────────────────────────────

    public void viewOverdueReport() {
        Loan[] overdue = controller.getOverdueRecords();
        if (overdue.length == 0) {
            System.out.println("\nNo overdue books at this time.");
            DisplayUtility.pressEnterToContinue();
            return;
        }
        displayPaginatedReport(overdue, "OVERDUE BOOKS REPORT");
    }

    // ── View Active Borrowings ────────────────────────────────────────────────

    public void viewActiveBorrowings() {
        Loan[] active = controller.getActiveBorrowings();
        if (active.length == 0) {
            System.out.println("\nNo active borrowings at this time.");
            DisplayUtility.pressEnterToContinue();
            return;
        }
        displayPaginatedReport(active, "ACTIVE BORROWINGS REPORT");
    }

    // ── View Popular Books ────────────────────────────────────────────────────

    public void viewPopularBooks() {
        String[][] popular = controller.getPopularBooks(5);
        if (popular.length == 0) {
            System.out.println("\nNo borrowing data available.");
            DisplayUtility.pressEnterToContinue();
            return;
        }
        
        String title = "TOP 5 POPULAR BOOKS";
        System.out.println("\n=====================================================================================");
        int paddingLength = (85 - title.length()) / 2;
        System.out.println(" ".repeat(Math.max(0, paddingLength)) + title);
        System.out.println("=====================================================================================");
        System.out.printf("%-5s | %-12s | %-15s | %-45s%n", "Rank", "Borrow Cnt", "Book ID", "Title");
        System.out.println("------|--------------|-----------------|---------------------------------------------");
        for (int i = 0; i < popular.length; i++) {
            BookResource book = bookCtrl.getBookById(popular[i][0]);
            String bookTitle = book != null ? book.getTitle() : "Unknown";
            System.out.printf("%-5d | %-12s | %-15s | %-45s%n", (i+1), popular[i][1], popular[i][0], bookTitle);
        }
        System.out.println("=====================================================================================");
        DisplayUtility.pressEnterToContinue();
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    private void displayPaginatedReport(Loan[] records, String reportTitle) {
        int pageSize = 10;
        int totalPages = (int) Math.ceil((double) records.length / pageSize);
        if (totalPages == 0) totalPages = 1;
        int currentPage = 1;

        while (true) {
            System.out.println("\n=============================================================================================================================");
            int paddingLength = (125 - reportTitle.length()) / 2;
            System.out.println(" ".repeat(Math.max(0, paddingLength)) + reportTitle.toUpperCase());
            System.out.println("=============================================================================================================================");
            String pageInfo = "Page " + currentPage + " of " + totalPages + " (Total: " + records.length + " records)";
            int pagePadding = (125 - pageInfo.length()) / 2;
            System.out.println(" ".repeat(Math.max(0, pagePadding)) + pageInfo);
            System.out.println("=============================================================================================================================");
            
            System.out.printf("%-4s | %-18s | %-10s | %-10s | %-12s | %-12s | %-12s | %-9s | %-8s%n",
                    "No.", "Transaction ID", "User ID", "Book ID", "Borrow Date", "Due Date", "Return Date", "Status", "Fine(RM)");
            System.out.println("-----|--------------------|------------|------------|--------------|--------------|--------------|-----------|---------");
            
            int startIndex = (currentPage - 1) * pageSize;
            int endIndex = Math.min(startIndex + pageSize, records.length);
            
            for (int i = startIndex; i < endIndex; i++) {
                Loan r = records[i];
                String returnDate = r.getReturnDate() != null ? TimeUtility.formatDate(r.getReturnDate()) : "N/A";
                System.out.printf("%-4d | %-18s | %-10s | %-10s | %-12s | %-12s | %-12s | %-9s | RM %-5.2f%n",
                        (i + 1),
                        r.getTransactionId(),
                        r.getUserId(),
                        r.getBookId(),
                        TimeUtility.formatDate(r.getBorrowDate()),
                        TimeUtility.formatDate(r.getDueDate()),
                        returnDate,
                        r.getStatus(),
                        r.getFineAmount());
            }
            
            System.out.println("=============================================================================================================================");
            System.out.println("Navigation Options:");
            if (currentPage < totalPages) {
                System.out.println("Type 'n' for next page");
            }
            if (currentPage > 1) {
                System.out.println("Type 'p' for previous page");
            }
            System.out.println("Type 'q' or '0' to quit selection");
            System.out.println("=============================================================================================================================");
            String input = QueryUtility.promptNonEmpty("Your choice: ").trim().toLowerCase();
            
            if (input.equals("q") || input.equals("0")) {
                break;
            } else if (input.equals("n") && currentPage < totalPages) {
                currentPage++;
            } else if (input.equals("p") && currentPage > 1) {
                currentPage--;
            } else {
                System.out.println("Invalid choice. Please try again.");
                DisplayUtility.pressEnterToContinue();
            }
        }
    }
}
