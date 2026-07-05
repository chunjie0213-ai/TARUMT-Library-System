package entity;

import java.time.LocalDate;

/**
 * @author Tan Chun Jie
 * Description: Entity class representing a single book loan transaction in the library system.
 */
public class Loan {

    // ── Fields ────────────────────────────────────────────────────────────────

    /** Unique identifier for this loan transaction (e.g. TXN202603220001). */
    private String transactionId;

    /** The user (Student or Staff) who borrowed the book. */
    private User user;

    /**
     * ID of whoever processed this transaction.
     * "Self" when a student/staff borrows via self-service;
     * a Librarian ID (e.g. "L01") when processed at the desk.
     */
    private String processedBy;

    /** ID of the book that was borrowed. */
    private String bookId;

    /** The calendar date on which the book was borrowed. */
    private LocalDate borrowDate;

    /** The calendar date by which the book must be returned. */
    private LocalDate dueDate;

    /** The date the book was returned; null if not yet returned. */
    private LocalDate returnDate;

    /** Current status of this loan: "Borrowed", "Returned", or "Overdue". */
    private String status;

    /** Accumulated overdue fine in Ringgit Malaysia (RM). 0.0 if not overdue. */
    private double fineAmount;

    // ── Constructors ──────────────────────────────────────────────────────────

    /**
     * Creates a new Loan for a fresh borrowing event.
     * Status defaults to "Borrowed", return date to null, and fine to 0.
     *
     * @param transactionId Unique transaction identifier.
     * @param user          The user borrowing the book.
     * @param processedBy   "Self" for self-service, or the Librarian ID.
     * @param bookId        ID of the borrowed book.
     * @param borrowDate    Date the book was borrowed.
     * @param dueDate       Date the book is due for return.
     */
    public Loan(String transactionId, User user, String processedBy,
            String bookId, LocalDate borrowDate, LocalDate dueDate) {
        this.transactionId = transactionId;
        this.user = user;
        this.processedBy = processedBy;
        this.bookId = bookId;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = null;
        this.status = "Borrowed";
        this.fineAmount = 0.0;
    }

    /**
     * Recreates a Loan from stored data (e.g. loaded from file).
     * All fields including return date, status, and fine are provided.
     *
     * @param transactionId Unique transaction identifier.
     * @param user          The user associated with this loan.
     * @param processedBy   "Self" or the Librarian ID who processed it.
     * @param bookId        ID of the book on loan.
     * @param borrowDate    Date of borrowing.
     * @param dueDate       Date the book was/is due.
     * @param returnDate    Date returned (null if still on loan).
     * @param status        Loan status ("Borrowed", "Returned", or "Overdue").
     * @param fineAmount    Overdue fine in RM.
     */
    public Loan(String transactionId, User user, String processedBy,
            String bookId, LocalDate borrowDate, LocalDate dueDate,
            LocalDate returnDate, String status, double fineAmount) {
        this.transactionId = transactionId;
        this.user = user;
        this.processedBy = processedBy;
        this.bookId = bookId;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.status = status;
        this.fineAmount = fineAmount;
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    /** @return The unique transaction ID for this loan. */
    public String getTransactionId() {
        return transactionId;
    }

    /** @return The ID of the user who borrowed the book. */
    public String getUserId() {
        return user.getId();
    }

    /** @return The full User object associated with this loan. */
    public User getUser() {
        return user;
    }

    /** @return "Self" if self-service, or the Librarian ID who processed this. */
    public String getProcessedBy() {
        return processedBy;
    }

    /** @return The book ID that was borrowed. */
    public String getBookId() {
        return bookId;
    }

    /** @return The date this book was borrowed. */
    public LocalDate getBorrowDate() {
        return borrowDate;
    }

    /** @return The date this book is due for return. */
    public LocalDate getDueDate() {
        return dueDate;
    }

    /** @return The date this book was returned, or null if still on loan. */
    public LocalDate getReturnDate() {
        return returnDate;
    }

    /**
     * @return The current status of this loan ("Borrowed", "Returned", or
     *         "Overdue").
     */
    public String getStatus() {
        return status;
    }

    /** @return The overdue fine amount in RM (0.0 if none). */
    public double getFineAmount() {
        return fineAmount;
    }

    // ── Setters ───────────────────────────────────────────────────────────────

    /** @param returnDate The date the book was actually returned. */
    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    /** @param status The new status for this loan. */
    public void setStatus(String status) {
        this.status = status;
    }

    /** @param fineAmount The calculated overdue fine in RM. */
    public void setFineAmount(double fineAmount) {
        this.fineAmount = fineAmount;
    }

    /** @param dueDate The new due date (e.g. after a renewal). */
    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    /** @param processedBy Updated processor (e.g. if re-processed at desk). */
    public void setProcessedBy(String processedBy) {
        this.processedBy = processedBy;
    }

    // ── Display ───────────────────────────────────────────────────────────────

    /**
     * Returns a fixed-width formatted string representation of this loan,
     * suitable for displaying in tabular console output.
     *
     * @return A formatted string with all loan fields.
     */
    @Override
    public String toString() {
        String fineStr = String.format("RM%.2f", fineAmount);
        if ("Overdue".equals(status) && returnDate == null) {
            fineStr = String.format("(Est) RM%.2f", fineAmount);
        }
        return String.format(
                "%-18s %-10s %-10s %-10s %-12s %-12s %-12s %-10s %s",
                transactionId, getUserId(), processedBy, bookId,
                formatDate(borrowDate), formatDate(dueDate), formatDate(returnDate),
                status, fineStr);
    }

    /**
     * Formats a LocalDate as "dd/MM/yyyy", or returns "N/A" if the date is null.
     *
     * @param date The date to format.
     * @return Formatted date string or "N/A".
     */
    private String formatDate(LocalDate date) {
        if (date == null)
            return "N/A";
        return String.format("%02d/%02d/%04d",
                date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }
}
