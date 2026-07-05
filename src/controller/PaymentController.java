package controller;

import adt.ADTInterface;

import dao.FineDAO;
import dao.PaymentDAO;
import entity.Fine;
import entity.Loan;
import entity.Payment;
import java.time.LocalDate;

/**
 * @author Tan Zheng Yang
 * Description: Controller for the Fine & Payment module, managing fine assessments, payments, and collection statistics.
 */
public class PaymentController {

    // Store fines use an Abstract Data Type (ADT) with ID as key
    private ADTInterface<String, Fine> fines;
    // Store payments using an Abstract Data Type (ADT) with ID as key
    private ADTInterface<String, Payment> payments;

    // Counter to generate next fine ID (e.g., F001, F002)
    private int fineCounter = 1;
    // Counter to generate next payment ID (e.g., P001, P002)
    private int paymentCounter = 1;

    // Stores the last error message encountered
    private String lastError = "";

    // Constructor to set up the controller
    public PaymentController() {
        // Load existing fines and payments from storage
        fines = FineDAO.loadAll();
        payments = PaymentDAO.loadAll();

        // Loop through all fines to find the highest number for the fine counter
        for (Fine f : fines.getAll()) {
            try {
                int seq = Integer.parseInt(f.getFineId().substring(1)); // Extract number from string like "F001"
                if (seq >= fineCounter)
                    fineCounter = seq + 1; // Set counter to the next available number
            } catch (Exception e) {
                // Ignore any formatting errors in ID
            }
        }
        
        // Loop through all payments to find the highest number for the payment counter
        for (Payment p : payments.getAll()) {
            try {
                int seq = Integer.parseInt(p.getPaymentId().substring(1)); // Extract number from string like "P001"
                if (seq >= paymentCounter)
                    paymentCounter = seq + 1; // Set counter to the next available number
            } catch (Exception e) {
                // Ignore any formatting errors in ID
            }
        }
    }

    // ── Concurrency Sync ──────────────────────────────────────────────────────
    // Reloads data from files to keep data in sync, in case changes occurred elsewhere
    public void sync() {
        fines = FineDAO.loadAll();
        payments = PaymentDAO.loadAll();

        // Reset counters before recalculating them
        fineCounter = 1;
        paymentCounter = 1;

        // Recalculate the next fine counter
        for (Fine f : fines.getAll()) {
            try {
                int seq = Integer.parseInt(f.getFineId().substring(1)); // Extract number from string like "F001"
                if (seq >= fineCounter)
                    fineCounter = seq + 1;
            } catch (Exception e) {}
        }
        
        // Recalculate the next payment counter
        for (Payment p : payments.getAll()) {
            try {
                int seq = Integer.parseInt(p.getPaymentId().substring(1)); // Extract number from string like "P001"
                if (seq >= paymentCounter)
                    paymentCounter = seq + 1;
            } catch (Exception e) {}
        }
    }

    // Returns the latest error message if an operation failed
    public String getLastError() {
        return lastError;
    }

    // Gets a Fine object using its ID
    public Fine getFineById(String fineId) {
        sync(); // Always sync to get the latest data
        return fines.get(fineId);
    }

    /**
     * Requirement: Auto-calculate overdue fines (e.g., RM 0.50/day)
     * Syncs with BorrowingController to generate Fine objects for overdue loans.
     */
    public void autoCalculateFines(BorrowingController bc) {
        sync(); // Always sync data to avoid conflicts
        // 1. First refresh the status of all active loans so overdue ones have updated fine amounts
        bc.getOverdueRecords();

        // 2. Scan ALL records and generate/update formal Fines if the book is Overdue, Returned, or Damaged
        Loan[] allLoans = bc.getAllRecords();
        for (Loan r : allLoans) {
            String status = r.getStatus(); // Check loan status (e.g., "Returned-Damaged", "Overdue")
            // Expanded check: handle both standard 'Returned' and various 'Returned-Damaged' prefixes
            if ((status.startsWith("Returned") || "Overdue".equals(status)) && r.getFineAmount() > 0) {
                
                // DEFENSE: Check if ANY unpaid fine already exists for this specific transaction.
                // We no longer filter by reason="Overdue" to prevent conflict with merged fines.
                boolean exists = false;
                for (Fine f : fines.getAll()) {
                    if (r.getTransactionId().equals(f.getTransactionId()) && "Unpaid".equals(f.getStatus())) {

                        // SYNC: Update the existing fine amount if the loan's calculated penalty has increased
                        if (r.getFineAmount() > f.getAmount()) {
                            f.setAmount(r.getFineAmount()); // Update with a newly calculated larger fine
                            // If the loan now includes damage, update the reason if it was just "Overdue"
                            if (status.contains("Damaged") && "Overdue".equals(f.getReason())) {
                                f.setReason("Merged (Overdue + Damaged)");
                            }
                        }
                        exists = true; // Mark as found to avoid duplicate fine creation
                        break;
                    }
                }
                // Create a new Fine if no pending record exists for this transaction
                if (!exists) {
                    // Generate a new ID, formatting the number tightly (e.g. F015)
                    String newFineId = String.format("F%03d", fineCounter++);
                    // Check if it's damaged or just overdue
                    String reason = status.contains("Damaged") ? "Merged (Overdue + Damaged)" : "Overdue";
                    // Initialize a new Fine using the details from Loan
                    Fine fine = new Fine(newFineId, r.getUserId(), r.getTransactionId(),
                            r.getFineAmount(), reason, LocalDate.now(), null, "Unpaid", "SYSTEM");
                    fines.add(newFineId, fine); // Add fine into our list
                }
            }
        }
        FineDAO.saveAll(fines); // Persist any new/updated fines by saving to file
    }

    /**
     * Requirement: Issue fines for lost/damaged books
     * Takes member details, transaction, and reasons to create a targeted fine.
     */
    public Fine issueFine(String memberId, String transactionId, double amount, String reason, String issuedBy,
            BorrowingController bc) {
        sync(); // Reload the data
        // DEFENSE: Verification and Validation checks
        if (bc != null) {
            // Check if user exists before issuing fine
            if (!bc.isValidUser(memberId)) {
                lastError = "User ID " + memberId + " not found.";
                return null;
            }
            // Check if librarian has rights to issue
            if (!bc.isValidLibrarian(issuedBy)) {
                lastError = "Librarian ID " + issuedBy + " not authorized.";
                return null;
            }
            // Non-applicable ("N/A") transactions mean the fine is general; otherwise validate transaction:
            if (!transactionId.equalsIgnoreCase("N/A")) {
                Loan loan = bc.getByTransactionId(transactionId);
                // Cannot issue fine to a non-existing transaction
                if (loan == null) {
                    lastError = "Transaction ID " + transactionId + " not found.";
                    return null;
                }
                // Member ID must match the borrower in the transaction
                if (!loan.getUserId().equalsIgnoreCase(memberId)) {
                    lastError = "Transaction " + transactionId + " does not belong to User " + memberId;
                    return null;
                }

                // SEMANTIC: Prevent duplicate fines for the same transaction and logical reason
                for (Fine f : fines.getAll()) {
                    if (f.getTransactionId().equals(transactionId) && !"Paid".equals(f.getStatus()) && !"Waived".equals(f.getStatus())) {
                        
                        // Rule 1: Exact same reason already exists and is unpaid
                        if (f.getReason().equalsIgnoreCase(reason)) {
                            lastError = "A " + reason + " fine already exists for this transaction and is yet to be settled.";
                            return null;
                        }
                        
                        // Rule 2: Mutually exclusive logic (Lost vs Damaged)
                        // Checks if the book is already marked as lost/damaged to prevent contradicting fines
                        boolean hasLost = f.getReason().toLowerCase().contains("lost");
                        boolean hasDamaged = f.getReason().toLowerCase().contains("damaged");
                        boolean newIsLost = reason.toLowerCase().contains("lost");
                        boolean newIsDamaged = reason.toLowerCase().contains("damaged");
                        
                        // Impossible for a book to be both "lost" and "damaged" in the same transaction
                        if ((hasLost && newIsDamaged) || (hasDamaged && newIsLost)) {
                            lastError = "Logical Error: A book cannot be both 'Lost' and 'Damaged' at the same time.";
                            return null;
                        }
                    }
                }
            }
        }

        // Amount cannot be lower than RM 1 for non-overdue fines
        if (amount < 1.0) {
            lastError = "Fine amount must be at least RM 1.00 for lost or damaged books.";
            return null;
        }
        // Safety guard: Prevents issuing excessive fines accidentally
        if (amount > 150.0) {
            lastError = "Fine amount exceeds RM 150.00 safety threshold.";
            return null;
        }
        // Require a valid, non-blank reason explicitly detailing why the fine is given
        if (reason == null || reason.trim().isEmpty()) {
            lastError = "Fine reason cannot be empty.";
            return null;
        }
        
        // Generate new ID and instantiate Fine
        String newFineId = String.format("F%03d", fineCounter++);
        Fine fine = new Fine(newFineId, memberId, transactionId, amount, reason, LocalDate.now(), null, "Unpaid",
                issuedBy);
        fines.add(newFineId, fine); // Add internally
        FineDAO.saveAll(fines);     // Record it in the file

        return fine;
    }

    /**
     * Requirement: Process fine payments (full only)
     * Handles payment processing for a specific fine by a member.
     */
    public Payment processPayment(String fineId, double amountPaid, String paymentMethod, String processedBy,
            BorrowingController bc) {
        sync(); // Always sync data to have latest updates
        // Search for the specific fine to be paid
        Fine fine = fines.get(fineId);
        if (fine == null) {
            lastError = "Fine ID " + fineId + " not found."; // Unknown fine
            return null;
        }
        
        // Cannot pay a fine that is already resolved (Paid / Waived)
        if ("Paid".equals(fine.getStatus()) || "Waived".equals(fine.getStatus())) {
            lastError = "This fine is already settled.";
            return null;
        }

        // SEMANTIC: Date logic check - You can't pay before fine is issued
        if (LocalDate.now().isBefore(fine.getIssueDate())) {
            lastError = "System date error: Current date is before the fine issue date.";
            return null;
        }

        // DEFENSE: Validate amount
        if (amountPaid <= 0) {
            lastError = "Payment amount must be greater than zero."; // Has to be a positive payment
            return null;
        }
        
        // Ensure paid amount exactly matches fine amount since partial payments are not allowed
        if (Math.abs(amountPaid - fine.getAmount()) > 0.001) {
            lastError = String.format("Full payment required. Expected RM%.2f (Tendered: RM%.2f)", fine.getAmount(),
                    amountPaid);
            return null;
        }

        // DEFENSE: Validate librarian - ensure a recognized staff processed this
        if (bc != null && !bc.isValidLibrarian(processedBy)) {
            lastError = "Librarian ID " + processedBy + " is not authorized or not found.";
            return null;
        }

        // Generate a new Payment ID and create a new Payment object
        String payId = String.format("P%03d", paymentCounter++);
        Payment payment = new Payment(payId, fineId, amountPaid, LocalDate.now(), paymentMethod, processedBy);
        payments.add(payId, payment); // Add payment details internally
        PaymentDAO.saveAll(payments); // Persist payments to storage

        // Update the Fine status from "Unpaid" to "Paid"
        fine.setStatus("Paid");
        fine.setPaymentDate(LocalDate.now());
        FineDAO.saveAll(fines); // Persist fines

        // SYNC: Transition the borrowing record status to 'Settled' to release the slot IF all fines cleared
        // This makes sure if the user had multiple fines for one loan, the loan doesn't become "Settled" too early
        if (bc != null && !fine.getTransactionId().equals("N/A")) {
            boolean hasOtherUnpaidFines = false;
            // Check through all fines 
            for (Fine f : fines.getAll()) {
                // Determine if this loan transaction has any other pending fines to be paid
                if (f.getTransactionId().equals(fine.getTransactionId()) && "Unpaid".equals(f.getStatus())) {
                    hasOtherUnpaidFines = true;
                    break;
                }
            }
            // If all fines for this transaction are cleared, update the actual loan to 'Settled' status
            if (!hasOtherUnpaidFines) {
                bc.updateLoanStatus(fine.getTransactionId(), "Settled");
            }
        }

        return payment;
    }

    /**
     * Requirement: Waive fines (with admin approval)
     * Forgives a fine securely so it isn't required to be paid.
     */
    public boolean waiveFine(String fineId, String approvedByLibrarianId, BorrowingController bc) {
        sync(); // Reload data
        Fine fine = fines.get(fineId);
        if (fine == null) {
            lastError = "Fine ID " + fineId + " not found.";
            return false;
        }
        
        // Cannot waive an already settled or waived fine
        if ("Paid".equals(fine.getStatus()) || "Waived".equals(fine.getStatus())) {
            lastError = "Fine is already settled or waived. Cannot waive again.";
            return false;
        }

        // SEMANTIC: Date logic check
        if (LocalDate.now().isBefore(fine.getIssueDate())) {
            lastError = "System date error: Current date is before the fine issue date.";
            return false;
        }

        // DEFENSE: Librarian check - only certain librarians can waive fines
        if (bc != null && !bc.isValidLibrarian(approvedByLibrarianId)) {
            lastError = "Librarian ID " + approvedByLibrarianId + " not authorized to waive fines.";
            return false;
        }

        // Set the fine's status to "Waived" and mark today as the decision date
        fine.setStatus("Waived");
        fine.setPaymentDate(LocalDate.now());
        FineDAO.saveAll(fines);

        // SYNC: Transition the borrowing record status to 'Settled' to release the slot IF all fines cleared
        if (bc != null && !fine.getTransactionId().equals("N/A")) {
            boolean hasOtherUnpaidFines = false;
            // Similar to payment, check if any more unpaid fines restrict the particular loan
            for (Fine f : fines.getAll()) {
                if (f.getTransactionId().equals(fine.getTransactionId()) && "Unpaid".equals(f.getStatus())) {
                    hasOtherUnpaidFines = true;
                    break;
                }
            }
            // Settled if no further unpaid fines exist
            if (!hasOtherUnpaidFines) {
                bc.updateLoanStatus(fine.getTransactionId(), "Settled");
            }
        }

        // Log waiving as a special $0 payment by the admin/librarian
        String payId = String.format("P%03d", paymentCounter++);
        Payment payment = new Payment(payId, fineId, 0.0, LocalDate.now(), "Waived", approvedByLibrarianId);
        payments.add(payId, payment); // Add zero-amount payment internally
        PaymentDAO.saveAll(payments); // Save the log physically
        
        return true;
    }

    /**
     * Requirement: Ensure data consistency - Update member status if fines exceed threshold.
     * Calculates the total amount of unpaid fines for a specific member.
     */
    public double getTotalUnpaidFines(String memberId) {
        sync(); // Refresh data
        double total = 0.0; // Start with total 0
        for (Fine f : fines.getAll()) { // Look through every fine
            // If the fine belongs to the user and has not been paid
            if (f.getMemberId().equalsIgnoreCase(memberId) && "Unpaid".equals(f.getStatus())) {
                total += f.getAmount(); // Add its amount to the total
            }
        }
        return total; // Return the full total
    }

    /**
     * Checks if a member should be prevented from borrowing any more books because of unpaid fines.
     */
    public boolean isBorrowingBlocked(String memberId) {
        sync(); // Refresh data
        // Block borrowing if the member has ANY unpaid fines (Amount > 0.0)
        return getTotalUnpaidFines(memberId) > 0.0;
    }

    // ── Queries for Reporting ────────────────────────────────────────────────

    /**
     * Returns an array of all currently unpaid fines in the system.
     */
    public Fine[] getOutstandingFines() {
        sync(); // Refresh data
        int count = 0;
        // Count how many fines are still "Unpaid"
        for (Fine f : fines.getAll()) {
            if ("Unpaid".equals(f.getStatus()))
                count++;
        }
        
        // Setup an array matching the exact count
        Fine[] result = new Fine[count];
        int i = 0;
        // Fill the array with the unpaid fines
        for (Fine f : fines.getAll()) {
            if ("Unpaid".equals(f.getStatus()))
                result[i++] = f;
        }
        return result;
    }

    /**
     * Returns an array of all fines ever issued (paid, unpaid, or waived).
     */
    public Fine[] getAllFines() {
        sync(); // Refresh data
        int size = fines.size(); // Get the size of all fine records
        Fine[] arr = new Fine[size];
        int i = 0;
        
        // Dump all fines into the resulting array
        for (Fine f : fines.getAll()) {
            arr[i++] = f;
        }
        return arr;
    }

    /**
     * Finds fines for a specific user. Can optionally filter by their status.
     * @param status "Paid", "Unpaid", "Waived", or null for all.
     */
    public Fine[] getFinesByUserId(String memberId, String status) {
        sync(); // Refresh data
        int count = 0;
        // First count how many fines match the user ID and status filter
        for (Fine f : fines.getAll()) {
            if (f.getMemberId().equalsIgnoreCase(memberId) && (status == null || f.getStatus().equals(status)))
                count++;
        }
        
        // Prepare array 
        Fine[] result = new Fine[count];
        int i = 0;
        // Collect those exact matching fines into the array
        for (Fine f : fines.getAll()) {
            if (f.getMemberId().equalsIgnoreCase(memberId) && (status == null || f.getStatus().equals(status)))
                result[i++] = f;
        }
        return result;
    }

    /**
     * Gets a history of all payments made by a specific user.
     */
    public Payment[] getPaymentHistory(String memberId) {
        sync(); // Refresh data
        int count = 0;
        // Iterate through payments to find payments for specific member fines
        for (Payment p : payments.getAll()) {
            Fine f = fines.get(p.getFineId());
            // Double check if the fine exists and belongs to the requested member
            if (f != null && f.getMemberId().equalsIgnoreCase(memberId))
                count++; 
        }
        
        // Build result array
        Payment[] result = new Payment[count];
        int i = 0;
        // Insert matched payments into array
        for (Payment p : payments.getAll()) {
            Fine f = fines.get(p.getFineId());
            if (f != null && f.getMemberId().equalsIgnoreCase(memberId))
                result[i++] = p;
        }
        return result;
    }

    /**
     * Returns an array of all payments ever made.
     */
    public Payment[] getAllPayments() {
        sync(); // Refresh data
        int size = payments.size();
        Payment[] arr = new Payment[size];
        int i = 0;
        
        // Gather all existing payments
        for (Payment p : payments.getAll()) {
            arr[i++] = p;
        }
        return arr;
    }

    /**
     * Returns all payments that occurred on an exact given date.
     */
    public Payment[] getPaymentsByDate(LocalDate target) {
        sync(); // Refresh data
        if (target == null)
            return new Payment[0]; // If no date provided, return nothing
            
        int count = 0;
        // Count payments that match the given date
        for (Payment p : payments.getAll()) {
            if (target.equals(p.getPaymentDate()))
                count++;
        }
        
        // Add them to the array
        Payment[] res = new Payment[count];
        int i = 0;
        for (Payment p : payments.getAll()) {
            if (target.equals(p.getPaymentDate()))
                res[i++] = p;
        }
        return res;
    }

    /**
     * Reports on payments received during a specific month in a given year.
     */
    public Payment[] getPaymentsByMonth(int month, int year) {
        sync(); // Refresh data
        // Error handling for invalid date structures
        if (month < 1 || month > 12 || year < 2000)
            return new Payment[0]; 
            
        int count = 0;
        // Hunt for payments within the specific month and year interval
        for (Payment p : payments.getAll()) {
            LocalDate d = p.getPaymentDate();
            if (d != null && d.getMonthValue() == month && d.getYear() == year)
                count++;
        }
        
        // Format the corresponding elements into an array
        Payment[] res = new Payment[count];
        int i = 0;
        for (Payment p : payments.getAll()) {
            LocalDate d = p.getPaymentDate();
            if (d != null && d.getMonthValue() == month && d.getYear() == year)
                res[i++] = p;
        }
        return res;
    }

}