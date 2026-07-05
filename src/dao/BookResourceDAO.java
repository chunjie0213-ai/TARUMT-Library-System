package dao;

import adt.ADTInterface;
import adt.LinkedHashMap;

import entity.BookResource;

import java.io.*;

/**
 * @author Joshua Lau Hao Jie
 * Description: Data Access Object for persisting BookResource records in a pipe-delimited text format.
 */
public class BookResourceDAO {

    /** Path to the flat file that stores full book catalogue data. */
    private static final String FILE_PATH   = "books_resource.dat";

    /** Regex delimiter used when splitting a line read from the file. */
    private static final String DELIMITER   = "\\|";

    /** Literal delimiter used when writing a line to the file. */
    private static final String WRITE_DELIM = "|";

    // ── Save ──────────────────────────────────────────────────────────────────

    /**
     * Saves every BookResource in the map to books_resource.dat.
     * Overwrites the entire file to keep it in sync with memory.
     *
     * @param map LinkedHashMap of BookResource objects keyed by book ID.
     */
    public static void saveAll(ADTInterface<String, BookResource> map) {

        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_PATH))) {
            for (BookResource b : map.getAll()) {
                pw.println(toLine(b));
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[BookResourceDAO] Error saving books: " + e.getMessage() + "\u001B[0m");
        }
    }

    // ── Load ──────────────────────────────────────────────────────────────────

    /**
     * Reads all BookResource records from books_resource.dat.
     * Seeds a default catalogue when the file is absent (first run).
     *
     * @return LinkedHashMap of BookResource objects keyed by book ID.
     */
    public static ADTInterface<String, BookResource> loadAll() {

        LinkedHashMap<String, BookResource> map = new LinkedHashMap<>();
        File file = new File(FILE_PATH);

        if (!file.exists()) {
            System.out.println("[BookResourceDAO] books_resource.dat not found. Seeding defaults...");
            seedDefaults(map);
            saveAll(map);
            return map;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;          // skip blank lines

                BookResource b = fromLine(line);
                if (b != null) {
                    map.add(b.getBookId(), b);
                }
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[BookResourceDAO] Error loading books: " + e.getMessage() + "\u001B[0m");
        }

        return map;
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Converts a BookResource into a pipe-delimited string for file storage.
     *
     * @param b The BookResource to serialise.
     * @return A single-line pipe-delimited string.
     */
    private static String toLine(BookResource b) {
        return String.join(WRITE_DELIM,
                b.getBookId(),
                b.getTitle(),
                b.getAuthor(),
                b.getGenre(),
                b.getPublisher(),
                String.valueOf(b.getYear()),
                String.valueOf(b.getQuantity()),
                String.valueOf(b.getAvailableCopies()),
                String.valueOf(b.isReserved()),
                String.valueOf(b.getPrice()),
                String.valueOf(b.isDeleted()));
    }

    private static BookResource fromLine(String line) {
        try {
            String[] p = line.split(DELIMITER, -1);
            if (p.length < 8) return null;

            boolean reserved = false;
            double price = 0.0;
            boolean isDeleted = false;

            if (p.length >= 9) {
                reserved = Boolean.parseBoolean(p[8].trim());
            }
            if (p.length >= 10) {
                price = Double.parseDouble(p[9].trim());
            }
            if (p.length >= 11) {
                isDeleted = Boolean.parseBoolean(p[10].trim());
            }

            BookResource b = new BookResource(
                    p[0].trim(),                    // bookId
                    p[1].trim(),                    // title
                    p[2].trim(),                    // author
                    p[3].trim(),                    // genre
                    p[4].trim(),                    // publisher
                    Integer.parseInt(p[5].trim()),  // year
                    Integer.parseInt(p[6].trim()),  // quantity
                    Integer.parseInt(p[7].trim()),  // availableCopies
                    reserved,                        // reserved
                    price);                          // price
            b.setDeleted(isDeleted);
            return b;
        } catch (Exception e) {
            return null;                            // skip unparseable lines
        }
    }

    /**
     * Seeds a small default catalogue for first-run scenarios.
     * Mirrors the book IDs used by the Borrowing module's books.dat
     * so cross-module lookups remain consistent.
     *
     * @param map The map to populate with default entries.
     */
    private static void seedDefaults(LinkedHashMap<String, BookResource> map) {
        map.add("B101", new BookResource("B101", "Introduction to Java",
                "James Gosling",        "Technology",        "Oracle Press",     2020, 5, 5, false, 59.90));
        map.add("B102", new BookResource("B102", "Data Structures & Algorithms",
                "Thomas Cormen",        "Technology",        "MIT Press",        2019, 3, 2, true, 85.00));
        map.add("B103", new BookResource("B103", "Software Engineering Principles",
                "Ian Sommerville",      "Technology",        "Pearson",          2018, 4, 4, false, 72.50));
        map.add("B104", new BookResource("B104", "Database Management Systems",
                "Ramez Elmasri",        "Technology",        "Pearson",          2021, 2, 0, false, 95.00));
        map.add("B105", new BookResource("B105", "Operating Systems Internals",
                "William Stallings",    "Technology",        "Pearson",          2022, 3, 1, false, 68.00));
        map.add("B106", new BookResource("B106", "Clean Code",
                "Robert C. Martin",     "Software Engineering","Prentice Hall",  2008, 6, 6, false, 45.00));
        map.add("B107", new BookResource("B107", "The Great Gatsby",
                "F. Scott Fitzgerald",  "Fiction",           "Scribner",         1925, 4, 3, false, 32.00));
        map.add("B108", new BookResource("B108", "Sapiens",
                "Yuval Noah Harari",    "History",           "Harper Perennial", 2015, 5, 5, false, 55.00));
    }
}