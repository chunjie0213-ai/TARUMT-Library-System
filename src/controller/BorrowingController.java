package controller;

/**
 * @author Tan Chun Jie
 * Description: Controller for the Borrowing & Returning module, managing loan lifecycles and business logic.
 */

import adt.LinkedHashMap;
import adt.ADTInterface;
import dao.BorrowingDAO;
import dao.BookResourceDAO;
import entity.BookResource;
import entity.Loan;
import entity.User;
import entity.Librarian;
import utility.UuidUtility;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class BorrowingController {

    // ── Constants ─────────────────────────────────────────────────────────────

    /** Maximum number of days a book can be borrowed before it is overdue. */
    public static final int BORROW_LIMIT_DAYS = 14;

    /** Maximum number of books a single user can borrow at one time. */
    public static final int MAX_BOOKS_PER_USER = 5;

    /** Fine charged per overdue day, in Ringgit Malaysia (RM). */
    public static final double FINE_PER_DAY = 0.50;

    // ── Fields ────────────────────────────────────────────────────────────────

    /** In-memory store of all loan records, keyed by transaction ID. */
    private ADTInterface<String, Loan> records;

    /** In-memory store of all loan records grouped by User ID for O(1) lookup. */
    private ADTInterface<String, ADTInterface<String, Loan>> recordsByUser;

    /** In-memory store of all books, keyed by book ID. */
    private ADTInterface<String, BookResource> books;

    /** In-memory store of all valid users. */
    private ADTInterface<String, User> users;

    // Removed librarians map since users holds everyone.

    /**
     * Auto-incrementing sequence number used to generate unique transaction IDs.
     */
    private int txnCounter = 1;

    /** Holds the most recent error message produced by a failed operation. */
    private String lastError = "";

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Loads all saved loan records from the data file and restores
     * the transaction counter to the next available sequence number.
     */
    public BorrowingController() {
        // Load persisted borrowing records from file via DAO
        records = BorrowingDAO.loadAll();
        books = BookResourceDAO.loadAll(); // Load book inventory
        users = dao.UserDAO.loadAll(); // Load registered students and staff
        // Librarians now loaded seamlessly into users
        txnCounter = 1;
        recordsByUser = new LinkedHashMap<>(); // Initialise user map for O(1) lookups

        // Scan every existing record to find the highest sequence number used,
        // and populate the secondary recordsByUser map for fast user queries.
        for (Loan r : toArray()) {
            String id = r.getTransactionId();
            try {
                // Transaction IDs end with a 4-digit sequence number (e.g. TXN202603220001)
                int seq = Integer.parseInt(id.substring(id.length() - 4));
                if (seq >= txnCounter)
                    txnCounter = seq + 1; // Advance counter past the highest seen
            } catch (Exception e) {
                // Skip records whose ID format cannot be parsed
            }

            // Populate recordsByUser
            ADTInterface<String, Loan> userMap = recordsByUser.get(r.getUserId());
            if (userMap == null) {
                userMap = new LinkedHashMap<>();
                recordsByUser.add(r.getUserId(), userMap);
            }
            userMap.add(r.getTransactionId(), r);
        }
    }

    // ── Concurrency Sync ──────────────────────────────────────────────────────

    /**
     * Reloads data from files to ensure multiple JVM instances do not overwrite
     * each other's changes or work with stale data.
     */
    public void sync() {
        records = BorrowingDAO.loadAll();
        books = BookResourceDAO.loadAll();
        users = dao.UserDAO.loadAll();
        txnCounter = 1;
        recordsByUser = new LinkedHashMap<>();

        for (Loan r : toArray()) {
            String id = r.getTransactionId();
            try {
                int seq = Integer.parseInt(id.substring(id.length() - 4));
                if (seq >= txnCounter)
                    txnCounter = seq + 1;
            } catch (Exception e) {
            }

            ADTInterface<String, Loan> userMap = recordsByUser.get(r.getUserId());
            if (userMap == null) {
                userMap = new LinkedHashMap<>();
                recordsByUser.add(r.getUserId(), userMap);
            }
            userMap.add(r.getTransactionId(), r);
        }
    }

    // ── Public Accessors ──────────────────────────────────────────────────────

    /**
     * Returns the error message set by the most recent failed operation.
     *
     * @return A human-readable error description.
     */
    public String getLastError() {
        return lastError;
    }

    public boolean isValidUser(String userId) {
        sync();
        return users.get(userId) != null;
    }

    public boolean isValidLibrarian(String librarianId) {
        sync();
        User u = users.get(librarianId);
        return u instanceof Librarian;
    }

    public boolean isValidBook(String bookId) {
        sync();
        return books.get(bookId) != null;
    }

    public boolean isBookAvailable(String bookId) {
        sync();
        BookResource book = books.get(bookId);
        return book != null && book.getAvailableCopies() > 0;
    }

    // ── Core Operations ───────────────────────────────────────────────────────

    /**
     * Records a new book borrowing transaction.
     *
     * @param userId      ID of the user borrowing the book (Student or Staff).
     * @param processedBy "Self" if the user is borrowing independently,
     *                    or a Librarian ID if processed at the desk.
     * @param bookId      ID of the book being borrowed.
     * @return The created {@link Loan} on success, or {@code null} on failure.
     */
    public Loan borrowBook(String userId, String processedBy, String bookId) {
        sync(); // ensure fresh data before borrowing
        // DEFENSE: Reject if user has outstanding fines (Hardening: No Happy Path)
        PaymentController pc = new PaymentController(); // Load current fines
        pc.autoCalculateFines(this); // PROACTIVE: Ensure all overdue fines are generated before checking block
        if (pc.isBorrowingBlocked(userId)) {
            lastError = "User " + userId
                    + " is blocked from borrowing due to outstanding unpaid fines. Please settle all fines first.";
            return null;
        }

        // Reject if the user has already borrowed the maximum allowed number of books
        if (countActiveBorrowings(userId) >= MAX_BOOKS_PER_USER) {
            lastError = "User " + userId + " has reached the limit of " + MAX_BOOKS_PER_USER + " books.";
            return null;
        }

        // --- NEW LOGIC: Block duplicate borrowing by Title (Cross-record verification)
        // ---
        BookResource targetBook = books.get(bookId);
        if (targetBook != null) {
            String targetTitle = targetBook.getTitle();
            for (Loan r : toArray()) {
                // If user has an active (non-returned) loan with the SAME title
                if (r.getUserId().equals(userId) && !"Returned".equals(r.getStatus())
                        && !"Lost".equals(r.getStatus()) && !"Damaged (60%)".equals(r.getStatus())) {

                    BookResource existingBook = books.get(r.getBookId());
                    if (existingBook != null && existingBook.getTitle().equalsIgnoreCase(targetTitle)) {
                        lastError = "You already have this book ('" + targetTitle + "') in your possession.\n" +
                                "-> You must return it first before borrowing another copy.\n" +
                                "-> If you need more time, please use the 'Return/Renew Book' menu to renew it.";
                        return null;
                    }
                }
            }
        }

        // Validate book availability (Ensures data consistency and inventory tracking)
        BookResource book = books.get(bookId);
        if (book == null) {
            lastError = "Book with ID " + bookId + " does not exist in the library.";
            return null;
        }
        if (book.getAvailableCopies() <= 0) {
            lastError = "Book " + bookId + " is currently out of stock.";
            return null;
        }

        // Generate a unique transaction ID and calculate the due date
        String txnId = UuidUtility.generateTransactionId(txnCounter++);
        LocalDate today = LocalDate.now();
        LocalDate due = today.plusDays(BORROW_LIMIT_DAYS);

        // Validate user exists in student.dat / staff.dat
        User user = users.get(userId);
        if (user == null) {
            lastError = "User with ID " + userId + " is not an actively registered student or staff member.";
            return null;
        }

        // Validate processor: allow "Self" for self-service; enforce librarian ID for
        // desk transactions
        if (!"Self".equalsIgnoreCase(processedBy) && !isValidLibrarian(processedBy)) {
            lastError = "Librarian ID " + processedBy + " is not an actively registered librarian.";
            return null;
        }

        // Build the loan record, save it, and persist to file
        Loan record = new Loan(txnId, user, processedBy, bookId, today, due);
        records.add(txnId, record);

        // Add to secondary User map for fast O(1) lookups
        ADTInterface<String, Loan> userMap = recordsByUser.get(userId);
        if (userMap == null) {
            userMap = new LinkedHashMap<>();
            recordsByUser.add(userId, userMap);
        }
        userMap.add(txnId, record);

        // Decrease the available book quantity and save books
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        BookResourceDAO.saveAll(books);

        BorrowingDAO.saveAll(records);

        return record;
    }

    /**
     * Marks an active loan as returned, records the return date,
     * and calculates any overdue fine.
     *
     * @param transactionId ID of the loan to return.
     * @param processedBy   "Self" if the user is returning independently,
     *                      or a Librarian ID if processed at the desk.
     * @return The updated {@link Loan}, or {@code null} if not found or already
     *         returned.
     */
    public Loan returnBook(String transactionId, String processedBy, double damageFine, String finalStatus) {
        sync(); // ensure latest state
        Loan r = records.get(transactionId);

        // Cannot return a loan that does not exist or is already returned
        if (r == null || "Returned".equals(r.getStatus()) || "Settled".equals(r.getStatus()))
            return null;

        // Validate processor: allow "Self" or a valid librarian ID
        if (!"Self".equalsIgnoreCase(processedBy) && !isValidLibrarian(processedBy)) {
            lastError = "Librarian ID " + processedBy + " is not an actively registered librarian.";
            return null;
        }

        // Update the loan with return information
        r.setReturnDate(LocalDate.now());
        r.setStatus(finalStatus != null ? finalStatus : "Returned");

        double overdueFine = calcFine(r.getDueDate(), r.getReturnDate(), r.getBookId());
        r.setFineAmount(overdueFine + damageFine); // Calculate combined fine

        // Increase book available quantity
        BookResource book = books.get(r.getBookId());
        if (book != null) {
            book.setAvailableCopies(book.getAvailableCopies() + 1);
            BookResourceDAO.saveAll(books);

        }

        BorrowingDAO.saveAll(records); // Persist the changes

        return r;
    }

    /**
     * Extends the due date of an active (non-returned) loan by
     * {@link #BORROW_LIMIT_DAYS}.
     *
     * @param transactionId ID of the loan to renew.
     * @return The updated {@link Loan}, or {@code null} if not found or not in
     *         "Borrowed" status.
     */
    public Loan renewBook(String transactionId) {
        sync(); // reload fresh state
        Loan r = records.get(transactionId);

        // Can only renew a loan that is currently in "Borrowed" status
        if (r == null || (!"Borrowed".equals(r.getStatus()) && !"Overdue".equals(r.getStatus()))) {
            lastError = "Record not found or already returned.";
            return null;
        }
        if ("Overdue".equals(r.getStatus())) {
            lastError = "Overdue books cannot be renewed.";
            return null;
        }

        // Ensure the book is not reserved by another user
        BookResource book = books.get(r.getBookId());
        if (book != null && book.isReserved()) {
            lastError = "Cannot renew; book " + r.getBookId() + " is currently reserved.";
            return null;
        }

        // Push the due date forward by another borrow period
        r.setDueDate(r.getDueDate().plusDays(BORROW_LIMIT_DAYS));
        BorrowingDAO.saveAll(records); // Persist the new due date

        return r;
    }

    /**
     * Calculates the overdue fine for a loan WITHOUT committing the return.
     * Used by the UI to preview the fine amount before processing payment.
     *
     * @param transactionId ID of the loan to preview.
     * @return The fine amount in RM (0.0 if not overdue or loan not found).
     */
    public double previewFine(String transactionId) {
        sync();
        Loan r = records.get(transactionId);
        if (r == null || "Returned".equals(r.getStatus()))
            return 0.0;
        return calcFine(r.getDueDate(), LocalDate.now(), r.getBookId());
    }

    /**
     * Looks up a single loan record by its transaction ID.
     *
     * @param transactionId The ID to look up.
     * @return The matching {@link Loan}, or {@code null} if not found.
     */
    public Loan getByTransactionId(String transactionId) {
        sync();
        return records.get(transactionId);
    }

    /**
     * Returns all loans for a specific user that have not yet been returned.
     *
     * @param userId The user's ID (case-insensitive).
     * @return Array of active {@link Loan} objects; empty array if none found.
     */
    public Loan[] getActiveBorrowingsByUserId(String userId) {
        sync();
        ADTInterface<String, Loan> userMap = recordsByUser.get(userId);
        if (userMap == null)
            return new Loan[0];

        // First pass: count matching records to size the result array
        int count = 0;
        for (Loan r : userMap.getAll()) {
            if (!"Returned".equals(r.getStatus()))
                count++;
        }

        // Second pass: fill the result array with matching records
        Loan[] result = new Loan[count];
        int idx = 0;
        for (Loan r : userMap.getAll()) {
            if (!"Returned".equals(r.getStatus()))
                result[idx++] = r;
        }
        return result;
    }

    /**
     * Returns all loan records (active and returned) belonging to a specific user.
     *
     * @param userId The user's ID (exact match, case-sensitive).
     * @return Array of all {@link Loan} objects for that user.
     */
    public Loan[] getByUserId(String userId) {
        sync();
        ADTInterface<String, Loan> userMap = recordsByUser.get(userId);
        if (userMap == null)
            return new Loan[0];

        // O(1) array construction from user map
        int size = userMap.size();
        Loan[] result = new Loan[size];
        int idx = 0;
        for (Loan r : userMap.getAll()) {
            result[idx++] = r;
        }
        return result;
    }

    /**
     * Returns all loans that are currently active (not yet returned).
     *
     * @return Array of active {@link Loan} objects.
     */
    public Loan[] getActiveBorrowings() {
        sync();
        // Count active records
        int count = 0;
        for (Loan r : toArray()) {
            if (!"Returned".equals(r.getStatus()))
                count++;
        }

        // Fill result array
        Loan[] result = new Loan[count];
        int idx = 0;
        for (Loan r : toArray()) {
            if (!"Returned".equals(r.getStatus()))
                result[idx++] = r;
        }
        return result;
    }

    /**
     * Returns all loans that are currently overdue (past due date, not returned).
     * This method also refreshes each loan's status before filtering.
     *
     * @return Array of overdue {@link Loan} objects.
     */
    public Loan[] getOverdueRecords() {
        sync();
        // Refresh the status of every active loan before filtering
        int count = 0;
        for (Loan r : toArray()) {
            refreshStatus(r); // Updates status to "Overdue" if needed
            if ("Overdue".equals(r.getStatus()))
                count++;
        }

        BorrowingDAO.saveAll(records); // Persist status updates

        // Fill with overdue loans
        Loan[] result = new Loan[count];
        int idx = 0;
        for (Loan r : toArray()) {
            if ("Overdue".equals(r.getStatus()))
                result[idx++] = r;
        }
        return result;
    }

    /**
     * Returns every loan record stored in the system.
     *
     * @return Array of all {@link Loan} objects.
     */
    public Loan[] getAllRecords() {
        sync();
        return toArray();
    }

    /**
     * Updates the status of an existing loan record.
     * Used when a book is marked as Lost or Damaged during fine issuance.
     *
     * @param transactionId ID of the transaction to update.
     * @param newStatus     New status (e.g. "Lost", "Damaged (60%)").
     * @return true if updated successfully; false if not found.
     */
    public boolean updateLoanStatus(String transactionId, String newStatus) {
        sync();
        Loan r = records.get(transactionId);
        if (r == null)
            return false;

        String oldStatus = r.getStatus();
        r.setStatus(newStatus);

        // SYNC: If moving to 'Settled' after paying for repairable damage, increment
        // available stock
        if ("Settled".equals(newStatus)) {
            if (oldStatus.contains("Minor") || oldStatus.contains("Major")) {
                BookResource b = books.get(r.getBookId());
                if (b != null) {
                    b.setAvailableCopies(b.getAvailableCopies() + 1);
                    BookResourceDAO.saveAll(books);
                }
            }
        }

        BorrowingDAO.saveAll(records);
        return true;
    }

    /**
     * Permanently removes a loan record from the system.
     *
     * @param transactionId ID of the record to delete.
     * @return {@code true} if deleted successfully; {@code false} if not found.
     */
    public boolean deleteRecord(String transactionId) {
        sync();
        boolean removed = records.remove(transactionId); // Remove from in-memory map
        if (removed)
            BorrowingDAO.saveAll(records); // Persist the deletion to file

        return removed;
    }

    /**
     * Returns the top N most-borrowed books ranked by borrow count.
     *
     * @param topN Maximum number of books to return.
     * @return A 2D array where each row is {bookId, borrowCount}.
     */
    public String[][] getPopularBooks(int topN) {
        sync();
        Loan[] all = toArray();

        // Arrays to track unique book IDs and their borrow counts
        String[] ids = new String[all.length];
        int[] counts = new int[all.length];
        int unique = 0; // Number of distinct book IDs found so far

        // Tally how many times each book appears in the loan records
        for (Loan r : all) {
            int foundIdx = -1;
            for (int i = 0; i < unique; i++) {
                if (ids[i].equals(r.getBookId())) {
                    foundIdx = i; // Found existing entry for this book
                    break;
                }
            }
            if (foundIdx == -1) {
                // New book — add it to the tracking arrays
                ids[unique] = r.getBookId();
                counts[unique] = 1;
                unique++;
            } else {
                // Existing book — increment its count
                counts[foundIdx]++;
            }
        }

        // Bubble sort: sort books in descending order of borrow count
        for (int i = 0; i < unique - 1; i++) {
            for (int j = 0; j < unique - i - 1; j++) {
                if (counts[j] < counts[j + 1]) {
                    // Swap counts
                    int tc = counts[j];
                    counts[j] = counts[j + 1];
                    counts[j + 1] = tc;
                    // Swap corresponding book IDs
                    String tb = ids[j];
                    ids[j] = ids[j + 1];
                    ids[j + 1] = tb;
                }
            }
        }

        // Build and return the result, limited to the top N entries
        int limit = Math.min(topN, unique);
        String[][] result = new String[limit][2];
        for (int i = 0; i < limit; i++) {
            result[i][0] = ids[i]; // Book ID
            result[i][1] = String.valueOf(counts[i]); // Borrow count
        }
        return result;
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    /**
     * Calculates the overdue fine between a due date and the actual return date.
     * Capped at the book's price.
     *
     * @param dueDate    The date the book was due.
     * @param returnDate The actual return date (uses today if null).
     * @param bookId     The ID of the book to get its price as a cap.
     * @return Fine amount in RM, or 0.0 if returned on time.
     */
    private double calcFine(LocalDate dueDate, LocalDate returnDate, String bookId) {
        if (returnDate == null)
            returnDate = LocalDate.now(); // Default to today if not yet returned
        long days = ChronoUnit.DAYS.between(dueDate, returnDate);
        if (days <= 0)
            return 0.0; // Only charge if overdue

        double rawFine = days * FINE_PER_DAY;

        // Apply Logic: Fine cannot exceed book price
        BookResource book = books.get(bookId);
        if (book != null && book.getPrice() > 0) {
            return Math.min(rawFine, book.getPrice());
        }

        return rawFine;
    }

    /**
     * Checks whether a loan is overdue and updates its status and fine accordingly.
     * Returned loans are not modified.
     *
     * @param r The loan to refresh.
     */
    private void refreshStatus(Loan r) {
        if ("Returned".equals(r.getStatus()))
            return; // Skip already-returned loans
        if (LocalDate.now().isAfter(r.getDueDate())) {
            // Past due date and still not returned → mark as Overdue
            r.setStatus("Overdue");
            r.setFineAmount(calcFine(r.getDueDate(), LocalDate.now(), r.getBookId()));
        }
    }

    /**
     * Counts how many books a user currently has on active loan.
     *
     * @param userId The user's ID.
     * @return Number of non-returned loans for this user.
     */
    private int countActiveBorrowings(String userId) {
        int count = 0;
        for (Loan r : toArray()) {
            // "Settled" status means the fine for Lost/Damaged was paid, so it no longer
            // occupies a slot.
            if (r.getUserId().equals(userId) && !"Returned".equals(r.getStatus()) && !"Settled".equals(r.getStatus()))
                count++;
        }
        return count;
    }

    /**
     * Converts the LinkedHashMap's values to a plain {@link Loan} array.
     * This is necessary because our custom ADT's {@code getAll()} returns
     * an {@link Iterable}, not an array.
     *
     * @return All loan records as a {@code Loan[]}.
     */
    private Loan[] toArray() {
        // Count elements first since LinkedHashMap.size() is available
        int size = records.size();
        Loan[] arr = new Loan[size];
        int i = 0;
        // Iterate through the Iterable returned by getAll() and fill the array
        for (Loan r : records.getAll()) {
            arr[i++] = r;
        }
        return arr;
    }

    /**
     * Helper to manually set the fine amount on a loan record.
     * Used when merging overdue and damage fines.
     */
    public void setLoanFineAmount(String transactionId, double amount) {
        sync();
        Loan r = records.get(transactionId);
        if (r != null) {
            r.setFineAmount(amount);
            BorrowingDAO.saveAll(records);
        }
    }
}
