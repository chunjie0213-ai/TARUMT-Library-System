package entity;

/**
 * @author Joshua Lau Hao Jie
 * Description: Entity class representing a book or library resource with inventory details.
 */
public class BookResource {

    // ── Fields ────────────────────────────────────────────────────────────────

    private static int bookIdAssigner = 0;
    private String bookId;
    private String title;
    private String author;
    private String genre;
    private String publisher;
    private int    year;
    private int    quantity;
    private int    availableCopies;
    private double  price;
    private boolean reserved;
    private boolean isDeleted = false;

    // ── Constructor ───────────────────────────────────────────────────────────

    public BookResource(String bookId, String title, String author,
                        String genre, String publisher, int year,
                        int quantity, int availableCopies, boolean reserved, double price) {
        bookIdAssigner ++;
        this.bookId          = bookId;
        this.title           = title;
        this.author          = author;
        this.genre           = genre;
        this.publisher       = publisher;
        this.year            = year;
        this.quantity        = quantity;
        this.availableCopies = availableCopies;
        this.reserved        = reserved;
        this.price           = price;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getBookId()                           { return bookId; }
    public void   setBookId(String bookId)              { this.bookId = bookId; }

    public String getTitle()                            { return title; }
    public void   setTitle(String title)                { this.title = title; }

    public String getAuthor()                           { return author; }
    public void   setAuthor(String author)              { this.author = author; }

    public String getGenre()                            { return genre; }
    public void   setGenre(String genre)                { this.genre = genre; }

    public String getPublisher()                        { return publisher; }
    public void   setPublisher(String publisher)        { this.publisher = publisher; }

    public int    getYear()                             { return year; }
    public void   setYear(int year)                     { this.year = year; }

    public int    getQuantity()                         { return quantity; }
    public void   setQuantity(int quantity)             { this.quantity = quantity; }

    public int    getAvailableCopies()                  { return availableCopies; }
    public void   setAvailableCopies(int n)             { this.availableCopies = n; }

    public boolean isReserved()                         { return reserved; }
    public void    setReserved(boolean reserved)        { this.reserved = reserved; }

    public double getPrice()                            { return price; }
    public void   setPrice(double price)                { this.price = price; }

    public boolean isDeleted()                          { return isDeleted; }
    public void    setDeleted(boolean deleted)          { this.isDeleted = deleted; }

    // ── Derived helpers ───────────────────────────────────────────────────────

    /** Returns how many copies are currently on loan. */
    public int getBorrowedCopies() {
        return quantity - availableCopies;
    }

    /** Returns true when no copies remain available. */
    public boolean isFullyBorrowed() {
        return availableCopies <= 0;
    }

    // ── toString ──────────────────────────────────────────────────────────────

    @Override
    public String toString() {
        return String.format(
                "[%s] \"%s\" by %s | Genre: %s | Publisher: %s | Year: %d | Qty: %d | Available: %d | Reserved: %b | Price: RM%.2f",
                bookId, title, author, genre, publisher, year, quantity, availableCopies, reserved, price);
    }
}