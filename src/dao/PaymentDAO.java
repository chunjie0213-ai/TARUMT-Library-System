package dao;

import adt.ADTInterface;
import adt.LinkedHashMap;

import entity.Payment;
import utility.TimeUtility;

import java.io.*;
import java.time.LocalDate;

/**
 * @author Tan Zheng Yang
 * Description: Data Access Object for handling Payment records in a pipe-delimited text format.
 * This class deals with reading and saving payment data to a file.
 */
public class PaymentDAO {

    private static final String FILE_PATH = "payments.dat"; // The text file where payments are saved
    private static final String DELIMITER = "\\|"; // The character used to split data when reading ("|")
    private static final String WRITE_DELIM = "|"; // The character used to join data when saving ("|")

    /**
     * Saves a list or map of Payment objects into the payments.dat file.
     * It writes one line per payment.
     */
    public static void saveAll(ADTInterface<String, Payment> map) {

        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_PATH))) {
            for (Payment p : map.getAll()) {
                pw.println(toLine(p));
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error saving payments: " + e.getMessage() + "\u001B[0m");
        }
    }

    /**
     * Reads all payments from the payments.dat file and loads them into a LinkedHashMap.
     * Use this method to retrieve the saved data when the system starts up.
     */
    public static ADTInterface<String, Payment> loadAll() {

        LinkedHashMap<String, Payment> map = new LinkedHashMap<>();
        File file = new File(FILE_PATH);

        if (!file.exists()) return map;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                Payment p = fromLine(line);
                if (p != null) map.add(p.getPaymentId(), p);
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error loading payments: " + e.getMessage() + "\u001B[0m");
        }
        return map;
    }

    /**
     * Converts a single Payment object into a text line ready to be saved in the file.
     * It connects the properties using the pipe (|) symbol.
     */
    private static String toLine(Payment p) {
        return String.join(WRITE_DELIM,
                p.getPaymentId(),
                p.getFineId(),
                String.valueOf(p.getAmountPaid()),
                TimeUtility.formatDate(p.getPaymentDate()),
                p.getPaymentMethod(),
                p.getProcessedBy());
    }

    /**
     * Recreates a Payment object from a single text line loaded from the file.
     * It splits the line by the pipe character and builds the Payment piece by piece.
     */
    private static Payment fromLine(String line) {
        try {
            String[] parts = line.split(DELIMITER, -1);
            if (parts.length < 6) return null;

            String paymentId = parts[0];
            String fineId = parts[1];
            double amountPaid = Double.parseDouble(parts[2]);
            LocalDate paymentDate = TimeUtility.parseDate(parts[3]);
            String paymentMethod = parts[4];
            String processedBy = parts[5];

            return new Payment(paymentId, fineId, amountPaid, paymentDate, paymentMethod, processedBy);
        } catch (Exception e) {
            return null;
        }
    }
}
