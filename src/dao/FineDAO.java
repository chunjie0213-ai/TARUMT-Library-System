package dao;

import adt.ADTInterface;
import adt.LinkedHashMap;

import entity.Fine;
import utility.TimeUtility;

import java.io.*;
import java.time.LocalDate;

/**
 * @author Tan Zheng Yang
 * Description: Data Access Object for handling Fine records in a pipe-delimited text format.
 * This class interacts with the file system to save and retrieve fine records.
 */
public class FineDAO {

    private static final String FILE_PATH = "fines.dat"; // The file used to store all the fines
    private static final String DELIMITER = "\\|"; // Delimiter used for reading data lines
    private static final String WRITE_DELIM = "|"; // Delimiter used for separating data when writing

    /**
     * Saves the current list of fines to the selected data file.
     * Overwrites the previous content to update the records.
     */
    public static void saveAll(ADTInterface<String, Fine> map) {

        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_PATH))) {
            for (Fine f : map.getAll()) {
                pw.println(toLine(f));
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error saving fines: " + e.getMessage() + "\u001B[0m");
        }
    }

    /**
     * Retrieves all saved fine records from the file.
     * Use this method initially when opening the system to get the starting data.
     */
    public static ADTInterface<String, Fine> loadAll() {

        LinkedHashMap<String, Fine> map = new LinkedHashMap<>();
        File file = new File(FILE_PATH);

        if (!file.exists()) return map;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                Fine f = fromLine(line);
                if (f != null) map.add(f.getFineId(), f);
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error loading fines: " + e.getMessage() + "\u001B[0m");
        }
        return map;
    }

    /**
     * Converts a single Fine object into text to be readable by the file format.
     * Joins members from a Fine object with pipes.
     */
    private static String toLine(Fine f) {
        return String.join(WRITE_DELIM,
                f.getFineId(),
                f.getMemberId(),
                f.getTransactionId(),
                String.valueOf(f.getAmount()),
                f.getReason(),
                TimeUtility.formatDate(f.getIssueDate()),
                TimeUtility.formatDate(f.getPaymentDate()),
                f.getStatus(),
                f.getIssuedBy());
    }

    /**
     * Reads a line of text separated by pipes and recreates an entire Fine object.
     * Takes out each separate piece of information to form the object fields.
     */
    private static Fine fromLine(String line) {
        try {
            String[] parts = line.split(DELIMITER, -1);
            if (parts.length < 8) return null;

            String fineId = parts[0];
            String memberId = parts[1];
            String transactionId = parts[2];
            double amount = Double.parseDouble(parts[3]);
            String reason = parts[4];
            LocalDate issueDate = TimeUtility.parseDate(parts[5]);
            LocalDate paymentDate = TimeUtility.parseDate(parts[6]); // null if "N/A"
            String status = parts[7];
            String issuedBy = parts.length > 8 ? parts[8] : "SYSTEM"; // Default to SYSTEM for old records

            return new Fine(fineId, memberId, transactionId, amount, reason, issueDate, paymentDate, status, issuedBy);
        } catch (Exception e) {
            return null;
        }
    }
}
