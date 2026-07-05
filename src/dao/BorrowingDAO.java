package dao;

import adt.ADTInterface;
import adt.LinkedHashMap;

import entity.Loan;
import entity.Staff;
import entity.Student;
import entity.User;
import utility.TimeUtility;

import java.io.*;
import java.time.LocalDate;

/**
 * @author Tan Chun Jie
 * Description: Data Access Object for managing persistence of Loan records in a pipe-delimited text format.
 */
public class BorrowingDAO {

    /** Path to the flat text file where loan records are stored. */
    private static final String FILE_PATH = "borrowing.dat";

    /** Regex delimiter used when splitting a line read from the file. */
    private static final String DELIMITER = "\\|";

    /** Literal delimiter character used when writing a line to the file. */
    private static final String WRITE_DELIM = "|";

    /**
     * Saves every loan record from the given map to the text file.
     * Overwrites the entire file each time to keep it in sync with memory.
     *
     * @param map The LinkedHashMap containing all current loan records.
     */
    public static void saveAll(ADTInterface<String, Loan> map) {

        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_PATH))) {
            // Write each loan record as a single pipe-delimited line
            for (Loan r : map.getAll()) {
                pw.println(toLine(r));
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error saving records: " + e.getMessage() + "\u001B[0m");
        }
    }

    /**
     * Reads all loan records from the text file and returns them in a
     * LinkedHashMap.
     * Lines that are blank or fail to parse are silently skipped.
     *
     * @return A LinkedHashMap of loan records keyed by transaction ID.
     */
    public static ADTInterface<String, Loan> loadAll() {

        LinkedHashMap<String, Loan> map = new LinkedHashMap<>();
        File file = new File(FILE_PATH);

        // If the data file does not exist yet, return an empty map
        if (!file.exists())
            return map;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty())
                    continue; // Skip blank lines

                Loan r = fromLine(line); // Parse the line into a Loan object
                if (r != null)
                    map.add(r.getTransactionId(), r); // Store by transaction ID
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error loading records: " + e.getMessage() + "\u001B[0m");
        }
        return map;
    }

    /**
     * Converts a Loan object into a pipe-delimited string for file storage.
     * Format:
     * transactionId|userId|processedBy|bookId|borrowDate|dueDate|returnDate|status|fineAmount
     *
     * @param r The loan record to serialise.
     * @return A single-line string representation of the loan.
     */
    private static String toLine(Loan r) {
        return String.join(WRITE_DELIM,
                r.getTransactionId(),
                r.getUserId(),
                r.getProcessedBy(),
                r.getBookId(),
                TimeUtility.formatDate(r.getBorrowDate()),
                TimeUtility.formatDate(r.getDueDate()),
                TimeUtility.formatDate(r.getReturnDate()), // "N/A" if not yet returned
                r.getStatus(),
                String.valueOf(r.getFineAmount()));
    }

    /**
     * Parses a pipe-delimited line from the file back into a Loan object.
     * Returns null if the line has fewer than 9 fields or any parsing error occurs.
     *
     * @param line A raw line read from the data file.
     * @return The parsed {@link Loan}, or {@code null} on failure.
     */
    private static Loan fromLine(String line) {
        try {
            // Split on the pipe character; -1 keeps trailing empty fields
            String[] parts = line.split(DELIMITER, -1);
            if (parts.length < 9)
                return null; // Malformed line — skip it

            String transactionId = parts[0];
            String userIdStr = parts[1];
            String processedBy = parts[2]; // "Self" or a Librarian ID
            String bookId = parts[3];
            LocalDate borrowDate = TimeUtility.parseDate(parts[4]);
            LocalDate dueDate = TimeUtility.parseDate(parts[5]);
            LocalDate returnDate = TimeUtility.parseDate(parts[6]); // null if "N/A"
            String status = parts[7];
            double fineAmount = Double.parseDouble(parts[8]);

            // Reconstruct the correct User subtype based on the ID format
            // Placeholder names used here — actual profile data lives in UserDAO files
            User user = userIdStr.startsWith("2")
                    ? new Student(userIdStr, "N/A", "N/A", 1)
                    : new Staff(userIdStr, "N/A", "N/A", "N/A");

            return new Loan(transactionId, user, processedBy, bookId,
                    borrowDate, dueDate, returnDate, status, fineAmount);
        } catch (Exception e) {
            return null; // Return null for any parse error; caller skips it
        }
    }
}
