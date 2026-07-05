package boundary;

import controller.BookResourceController;
import controller.BorrowingController;
import controller.PaymentController;
import controller.UserController;
import entity.*;

/**
 * @author Ng Chi Hao
 * Description: UI class for normal user (Student/Staff) specific
 *         operations.
 */

public class NormalUserUI {

    private final UserController userCtrl;
    private final PaymentController payCtrl;
    private final BorrowingController borrowCtrl;
    private final BookResourceController bookCtrl;

    public NormalUserUI(UserController userCtrl, PaymentController payCtrl, BorrowingController borrowCtrl,
            BookResourceController bookCtrl) {
        this.userCtrl = userCtrl;
        this.payCtrl = payCtrl;
        this.borrowCtrl = borrowCtrl;
        this.bookCtrl = bookCtrl;
    }

    public void viewProfile() {
        User user = userCtrl.getCurrentUser();
        System.out.println("\n--- My Profile ---");
        System.out.println("  ID: " + user.getId());
        System.out.println("  Name: " + user.getName());
        System.out.println("  " + user.getDisplayInfo());
        double unpaid = payCtrl.getTotalUnpaidFines(user.getId());
        if (unpaid > 0) {
            System.out.println("\n  \u001B[31m[!] ALERT: You have RM " + String.format("%.2f", unpaid)
                    + " in unpaid fines. Borrowing is blocked.\u001B[0m");
        }
    }

    public void viewMyFines() {
        String userId = userCtrl.getCurrentUser().getId();
        payCtrl.autoCalculateFines(borrowCtrl);
        Fine[] myFines = payCtrl.getFinesByUserId(userId, "Unpaid");
        System.out.println("\n=======================================================");
        System.out.println("           MY OUTSTANDING FINES (UNPAID)               ");
        System.out.println("=======================================================");
        if (myFines.length == 0) {
            System.out.println("No outstanding fines. Your account is clear!");
            return;
        }
        System.out.printf("%-10s %-25s %-10s %-12s%n", "ID", "Book Title", "Amount", "Reason");
        System.out.println("-------------------------------------------------------");
        for (Fine f : myFines) {
            String title = "Unknown Book";
            Loan l = borrowCtrl.getByTransactionId(f.getTransactionId());
            if (l != null) {
                BookResource b = bookCtrl.getBookById(l.getBookId());
                if (b != null)
                    title = b.getTitle();
            }
            if (title.length() > 22)
                title = title.substring(0, 19) + "...";
            System.out.printf("%-10s %-25s RM%-8.2f %-12s%n",
                    f.getFineId(), title, f.getAmount(), f.getReason());
        }
        System.out.println("-------------------------------------------------------");
        System.out.println("Total Balance Owed: RM " + String.format("%.2f", payCtrl.getTotalUnpaidFines(userId)));
        System.out.println("Please visit the Librarian Desk to settle your fines.");
    }

    public void viewMyPaymentHistory() {
        String userId = userCtrl.getCurrentUser().getId();
        Payment[] history = payCtrl.getPaymentHistory(userId);
        System.out.println("\n=======================================================");
        System.out.println("               MY PAYMENT HISTORY                      ");
        System.out.println("=======================================================");
        if (history.length == 0) {
            System.out.println("No payment records found.");
            return;
        }
        System.out.printf("%-10s %-12s %-10s %-12s%n", "Pay ID", "Date", "Amount", "Method");
        System.out.println("-------------------------------------------------------");

        for (Payment p : history) {
            System.out.printf("%-10s %-12s RM%-8.2f %-12s%n",
                    p.getPaymentId(), p.getPaymentDate(), p.getAmountPaid(), p.getPaymentMethod());
        }
        System.out.println("-------------------------------------------------------");
    }
}
