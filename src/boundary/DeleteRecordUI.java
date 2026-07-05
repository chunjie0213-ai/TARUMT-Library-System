package boundary;

import controller.BorrowingController;
import entity.Loan;
import utility.DisplayUtility;
import utility.QueryUtility;

/**
 * @author Tan Chun Jie
 * Description: UI class that handles permanent deletion of a borrowing record.
 */
public class DeleteRecordUI {

    /** The shared controller used to look up and delete records. */
    private BorrowingController controller;

    /**
     * Creates a DeleteRecordUI with the given controller.
     *
     * @param controller The borrowing controller to delegate delete logic to.
     */
    public DeleteRecordUI(BorrowingController controller) {
        this.controller = controller;
    }

    /**
     * Runs the delete-record workflow:
     * 1. Prompt for a valid transaction ID.
     * 2. Display the found record for review.
     * 3. Ask for confirmation before permanently deleting.
     */
    public void deleteRecord() {
        System.out.println("\n--- Delete Borrowing Record ---");

        // Prompt for a transaction ID in the format TXN + 12 digits (e.g.
        // TXN202603210001)
        String txnId = QueryUtility.promptPattern(
                "Enter Transaction ID (e.g. TXN202603210001): ",
                "(?i)^TXN\\d{12}$",
                "Transaction ID must start with 'TXN' followed by 12 digits.");

        // Look up the record in the system
        Loan r = controller.getByTransactionId(txnId);

        if (r == null) {
            // No record found for the given transaction ID
            System.out.println("\nERROR: Record [" + txnId + "] not found.");
        } else {
            // Display the found record so the user can review before deleting
            System.out.println("\nRecord Found:");
            DisplayUtility.printRecordHeader();
            System.out.println(r);
            DisplayUtility.printDivider(110);

            // Ask for explicit confirmation to prevent accidental deletion
            if (QueryUtility.promptYn("\nAre you SURE you want to permanently delete this record? (Y/N): ")) {
                // Proceed with deletion
                if (controller.deleteRecord(txnId)) {
                    System.out.println("\nSUCCESS: Record deleted.");
                }
            } else {
                System.out.println("\nDeletion cancelled.");
            }
        }

        DisplayUtility.pressEnterToContinue();
    }
}
