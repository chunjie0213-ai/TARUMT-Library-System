package controller;

import adt.ADTInterface;
import dao.BookResourceDAO;
import dao.BorrowingDAO;
import dao.UserDAO;
import entity.BookResource;
import entity.Librarian;
import entity.User;
import entity.Loan;
import java.time.Year;

/**
 * @author Joshua Lau Hao Jie
 * Description: Controller for the Book/Resource Management module, handling CRUD operations and inventory logic.
 */
public class BookResourceController {

    // ── Low-stock alert threshold ─────────────────────────────────────────────

    /** Books with available copies at or below this value trigger a low-stock alert. */
    public static final int LOW_STOCK_THRESHOLD = 2;

    // ── Fields ────────────────────────────────────────────────────────────────

    /** In-memory catalogue of all book records, keyed by book ID. */
    private ADTInterface<String, BookResource> books;

    /** All registered users loaded from UserDAO (includes librarians). */
    private ADTInterface<String, User> users;

    /** Holds the most recent error message from a failed operation. */
    private String lastError = "";

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Loads the full book catalogue and all librarian records into memory.
     */
    public BookResourceController() {
        books = BookResourceDAO.loadAll();

        users = UserDAO.loadAll();
    }

    // ── Concurrency Sync ──────────────────────────────────────────────────────

    /**
     * Reloads data from files to ensure multiple JVM instances do not overwrite
     * each other's changes or work with stale data.
     */
    public void sync() {
        books = BookResourceDAO.loadAll();
        users = UserDAO.loadAll();
    }

    // ── Error access ──────────────────────────────────────────────────────────

    /**
     * Returns the error message set by the most recent failed operation.
     *
     * @return A human-readable error description.
     */
    public String getLastError() {
        return lastError;
    }

    /**
     * Checks whether the given librarian ID is registered in the system.
     * Kept for cross-module consistency checks.
     *
     * @param librarianId The ID to verify.
     * @return true if the librarian exists.
     */
    public boolean isValidLibrarian(String librarianId) {
        sync();
        User u = users.get(librarianId);
        return u instanceof Librarian;
    }

    /**
     * Logs a book removal from the total asset count (quantity) for auditing.
     * @param bookId The ID of the discarded book.
     * @param reason The reason (e.g. Lost, Structural Damage).
     * @param librarianId The librarian who performed the discard.
     */
    public void logDiscard(String bookId, String reason, String librarianId) {
        sync();
        BookResource b = books.get(bookId);
        String title = (b != null) ? b.getTitle() : "Unknown Book";
        String logEntry = String.format("%s|%s|%s|%s", bookId, title, reason, librarianId);
        dao.DiscardedAssetDAO.log(logEntry);
    }
    
    /**
     * Retrieves all discarded asset logs.
     * @return List of formatted log strings.
     */
    public java.util.List<String> getDiscardLogs() {
        return dao.DiscardedAssetDAO.loadAll();
    }

    // =========================================================================
    // 2. DATA MANAGEMENT – CRUD
    // =========================================================================

    // ── Create ────────────────────────────────────────────────────────────────

    /**
     * Adds a new book to the catalogue.
     * Requires at least LIBRARIAN role (enforced by caller via canEdit()).
     * Validates all fields before saving.
     *
     * @param bookId          Unique automated book identifier.
     * @param title           Book title.
     * @param author          Author name.
     * @param genre           Genre / category.
     * @param publisher       Publisher name.
     * @param year            Publication year.
     * @param quantity        Total copies owned.
     * @param availableCopies Copies available for borrowing.
     * @return true on success; false with lastError set on failure.
     */
    public boolean addBook(String bookId, String title, String author,
                           String genre, String publisher, int year,
                           int quantity, int availableCopies, double price) {
        sync();
        // Validate all fields first
        if (!validateFields(bookId, title, author, genre, publisher, year, quantity, availableCopies, price)) {
            return false;   // lastError already set by validateFields()
        }
        // Reject duplicate IDs
        if (books.get(bookId) != null) {
            lastError = "Book ID '" + bookId + "' already exists in the catalogue.";
            return false;
        }
        books.add(bookId, new BookResource(bookId, title, author,
                genre, publisher, year, quantity, availableCopies, false, price));
        BookResourceDAO.saveAll(books);
        return true;
    }
    
    
    public String generateNextBookId() {
        sync();
        if (books.isEmpty()) {
            return "B101"; // default starting ID
        }

        int maxNum = 0;

        for (BookResource b : books.getAll()) {
            String id = b.getBookId();
            try {
                int num = Integer.parseInt(id.substring(1));
                if (num > maxNum) {
                    maxNum = num;
                }
            } catch (NumberFormatException e) {
                // skip malformed IDs
            }
        }

        return "B" + (maxNum + 1);
    }
    
    

    // ── Read ──────────────────────────────────────────────────────────────────

    /**
     * Looks up a single book by its ID.
     *
     * @param bookId The book ID to search.
     * @return The BookResource, or null if not found (lastError is set).
     */
    public BookResource getBookById(String bookId) {
        sync();
        BookResource b = books.get(bookId);
        if (b == null) {
            lastError = "Book ID '" + bookId + "' not found in the catalogue.";
        }
        return b;
    }

    /**
     * Returns all books in the catalogue as an array.
     *
     * @return Array of all BookResource objects, in insertion order.
     */
    public BookResource[] getAllBooks() {
        sync();
        return filterBooks(b -> true); // filterBooks already excludes deleted ones
    }

    /**
     * Returns all books whose genre matches the query (case-insensitive exact match).
     *
     * @param genre The genre to filter by.
     * @return Array of matching BookResource objects.
     */
    public BookResource[] getBooksByGenre(String genre) {
        sync();
        return filterBooks(b -> b.getGenre().equalsIgnoreCase(genre));
    }

    /**
     * Returns all books whose author contains the query string
     * (case-insensitive partial match).
     *
     * @param authorQuery Author name or fragment to search for.
     * @return Array of matching BookResource objects.
     */
    public BookResource[] getBooksByAuthor(String authorQuery) {
        sync();
        return filterBooks(b -> b.getAuthor().toLowerCase()
                                 .contains(authorQuery.toLowerCase()));
    }

    /**
     * Returns all books whose available copies are at or below
     * {@link #LOW_STOCK_THRESHOLD}.
     *
     * @return Array of low-stock BookResource objects.
     */
    public BookResource[] getLowStockBooks() {
        sync();
        return filterBooks(b -> b.getAvailableCopies() <= LOW_STOCK_THRESHOLD);
    }

    /**
     * Searches books by a given field with case-insensitive partial matching.
     * Supports: "title", "author", "genre", "publisher", "bookId".
     *
     * @param field   The field name to search by.
     * @param keyword The search keyword (partial or full).
     * @return Array of matching BookResource objects.
     */
    public BookResource[] searchBooks(String field, String keyword) {
        sync();
        final String kw = keyword.toLowerCase();
        switch (field.toLowerCase()) {
            case "title":     return filterBooks(b -> b.getTitle().toLowerCase().contains(kw));
            case "author":    return filterBooks(b -> b.getAuthor().toLowerCase().contains(kw));
            case "genre":     return filterBooks(b -> b.getGenre().toLowerCase().contains(kw));
            case "publisher": return filterBooks(b -> b.getPublisher().toLowerCase().contains(kw));
            case "bookid":    return filterBooks(b -> b.getBookId().toLowerCase().contains(kw));
            default:          return new BookResource[0];
        }
    }

    // ── Update ────────────────────────────────────────────────────────────────

    /**
     * Updates an existing book's metadata.
     * Pass null (for strings) or 0 / -1 (for ints) to leave a field unchanged.
     * Requires at least LIBRARIAN role (enforced by caller).
     *
     * @param bookId          The ID of the book to update.
     * @param title           New title, or null to keep current.
     * @param author          New author, or null to keep current.
     * @param genre           New genre, or null to keep current.
     * @param publisher       New publisher, or null to keep current.
     * @param year            New year, or 0 to keep current.
     * @param quantity        New total quantity, or 0 to keep current.
     * @param availableCopies New available count, or -1 to keep current.
     * @return true on success; false with lastError set on failure.
     */
    public boolean updateBook(String bookId, String title, String author,
                              String genre, String publisher, int year,
                              int quantity, int availableCopies, double price) {
        sync();
        BookResource b = books.get(bookId);
        if (b == null) {
            lastError = "Book ID '" + bookId + "' not found.";
            return false;
        }

        // Apply only the non-null / positive overrides (except quantity/available/price which use negative for ignore)
        if (title     != null && !title.isBlank())     b.setTitle(title);
        if (author    != null && !author.isBlank())    b.setAuthor(author);
        if (genre     != null && !genre.isBlank())     b.setGenre(genre);
        if (publisher != null && !publisher.isBlank()) b.setPublisher(publisher);
        if (year      > 0)                             b.setYear(year);
        // Synchronize availableCopies if quantity changes and no manual override is provided
        if (quantity >= 0 && quantity != b.getQuantity()) {
            int delta = quantity - b.getQuantity();
            b.setQuantity(quantity);
            // If the user didn't explicitly provide a new availableCopies count (-1), auto-adjust it
            if (availableCopies == -1) {
                int newAvail = b.getAvailableCopies() + delta;
                b.setAvailableCopies(Math.max(0, newAvail)); // Defensive: never below zero
            }
        }

        if (availableCopies >= 0)                      b.setAvailableCopies(availableCopies);
        if (price >= 0.0)                              b.setPrice(price);

        // Re-validate after applying changes
        if (!validateFields(b.getBookId(), b.getTitle(), b.getAuthor(),
                b.getGenre(), b.getPublisher(), b.getYear(),
                b.getQuantity(), b.getAvailableCopies(), b.getPrice())) {
            return false;
        }

        BookResourceDAO.saveAll(books);
        return true;
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    /**
     * Permanently removes a book from the catalogue.
     * Blocked when the book has any active (non-returned) loans in borrowing.dat,
     * ensuring data consistency across modules.
     * Requires ADMIN role (enforced by caller).
     *
     * @param bookId The ID of the book to delete.
     * @return true on success; false with lastError set on failure.
     */
    public boolean deleteBook(String bookId) {
        sync();
        BookResource b = books.get(bookId);
        if (b == null) {
            lastError = "Book ID '" + bookId + "' not found.";
            return false;
        }

        // Data-consistency guard: cross-check the Borrowing module's records
        if (hasActiveLoans(bookId)) {
            lastError = "Cannot delete '" + bookId
                    + "': one or more copies are currently on loan. "
                    + "All copies must be returned before deletion.";
            return false;
        }

        b.setDeleted(true);
        BookResourceDAO.saveAll(books);
        return true;
    }

    // =========================================================================
    // 3. REPORTING QUERIES
    // =========================================================================

    /**
     * Returns every distinct genre value present in the catalogue.
     *
     * @return Array of unique genre strings.
     */
    public String[] getAllGenres() {
        sync();
        String[] tmp   = new String[books.size()];
        int      count = 0;

        for (BookResource b : books.getAll()) {
            if (b.isDeleted()) continue;
            String g     = b.getGenre();
            boolean found = false;
            for (int i = 0; i < count; i++) {
                if (tmp[i].equalsIgnoreCase(g)) { found = true; break; }
            }
            if (!found) tmp[count++] = g;
        }

        String[] result = new String[count];
        System.arraycopy(tmp, 0, result, 0, count);
        return result;
    }

    /**
     * Returns every distinct author name present in the catalogue.
     *
     * @return Array of unique author name strings.
     */
    public String[] getAllAuthors() {
        sync();
        String[] tmp   = new String[books.size()];
        int      count = 0;

        for (BookResource b : books.getAll()) {
            if (b.isDeleted()) continue;
            String a     = b.getAuthor();
            boolean found = false;
            for (int i = 0; i < count; i++) {
                if (tmp[i].equalsIgnoreCase(a)) { found = true; break; }
            }
            if (!found) tmp[count++] = a;
        }

        String[] result = new String[count];
        System.arraycopy(tmp, 0, result, 0, count);
        return result;
    }

    /** @return Total number of distinct titles (non-deleted) in the catalogue. */
    public int getTotalTitles()    { 
        sync();
        int count = 0;
        for (BookResource b : books.getAll()) if (!b.isDeleted()) count++;
        return count;
    }

    /** @return Sum of quantity across non-deleted books (total physical copies). */
    public int getTotalCopies() {
        sync();
        int total = 0;
        for (BookResource b : books.getAll()) {
            if (!b.isDeleted()) total += b.getQuantity();
        }
        return total;
    }

    /** @return Sum of availableCopies across non-deleted books. */
    public int getTotalAvailable() {
        sync();
        int total = 0;
        for (BookResource b : books.getAll()) {
            if (!b.isDeleted()) total += b.getAvailableCopies();
        }
        return total;
    }

    /** @return Total copies currently on loan (totalCopies − totalAvailable). */
    public int getTotalBorrowed()  { 
        sync();
        return getTotalCopies() - getTotalAvailable(); 
    }

    // =========================================================================
    // PRIVATE HELPERS
    // =========================================================================

    // ── Field validation ──────────────────────────────────────────────────────

    /**
     * Validates all required BookResource fields before an add or update.
     * Sets lastError and returns false on the first failing rule.
     */
    private boolean validateFields(String bookId, String title, String author,
                                   String genre, String publisher,
                                   int year, int quantity, int availableCopies, double price) {
        if (bookId    == null || bookId.isBlank())    { lastError = "Book ID cannot be blank.";    return false; }
        if (title     == null || title.isBlank())     { lastError = "Title cannot be blank.";      return false; }
        if (author    == null || author.isBlank())    { lastError = "Author cannot be blank.";     return false; }
        if (genre     == null || genre.isBlank())     { lastError = "Genre cannot be blank.";      return false; }
        if (publisher == null || publisher.isBlank()) { lastError = "Publisher cannot be blank.";  return false; }
        if (year < 1000 || year > Year.now().getValue()) {
            lastError = "Year must be between 1000 and " + Year.now().getValue() + ".";
            return false;
        }
        if (quantity < 1) {
            lastError = "Quantity must be at least 1.";
            return false;
        }
        if (availableCopies < 0) {
            lastError = "Available copies cannot be negative.";
            return false;
        }
        if (price < 0.0) {
            lastError = "Price cannot be negative.";
            return false;
        }
        if (availableCopies > quantity) {
            lastError = "Available copies (" + availableCopies
                    + ") cannot exceed total quantity (" + quantity + ").";
            return false;
        }
        return true;
    }

    // ── Active-loan guard ─────────────────────────────────────────────────────

    /**
     * Returns true if the given bookId appears in any non-returned loan record.
     * Cross-checks BorrowingDAO to enforce data consistency across modules.
     * If BorrowingDAO fails, deletion is blocked as a safety precaution.
     *
     * @param bookId The book ID to check.
     * @return true if there is at least one active loan for this book.
     */
    private boolean hasActiveLoans(String bookId) {
        try {
            ADTInterface<String, Loan> loans = BorrowingDAO.loadAll();

            for (Loan loan : loans.getAll()) {
                if (loan.getBookId().equals(bookId)
                        && !"Returned".equalsIgnoreCase(loan.getStatus())) {
                    return true;
                }
            }
        } catch (Exception e) {
            // If we cannot verify, block deletion to be safe
            lastError = "Could not verify loan status. Deletion blocked as a precaution.";
            return true;
        }
        return false;
    }

    // ── Internal filter ───────────────────────────────────────────────────────

    /**
     * Filters the in-memory book map using the given predicate and
     * returns a compact array of matching books.
     * Uses a plain Predicate functional interface defined below to avoid
     * importing java.util.function (consistent with the ADT-first approach).
     *
     * @param pred The filter predicate.
     * @return Compact array of books that satisfy the predicate.
     */
    private BookResource[] filterBooks(BookPredicate pred) {
        BookResource[] tmp   = new BookResource[books.size()];
        int            count = 0;
        for (BookResource b : books.getAll()) {
            if (!b.isDeleted() && pred.test(b)) tmp[count++] = b;
        }
        BookResource[] result = new BookResource[count];
        System.arraycopy(tmp, 0, result, 0, count);
        return result;
    }

    /**
     * Simple functional interface used in place of java.util.function.Predicate
     * to avoid any java.util dependency in this controller.
     */
    private interface BookPredicate {
        boolean test(BookResource b);
    }
}