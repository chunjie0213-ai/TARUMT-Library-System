package utility;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Utility class for generating unique transaction IDs in a date-sequenced format.
 */
public class UuidUtility {

    /**
     * Generates a unique transaction ID using today's date and a sequence number.
     * Example: TXN202603220001 (date = 22 Mar 2026, sequence = 1).
     *
     * @param seq The sequential counter value for this transaction.
     * @return A formatted transaction ID string.
     */
    public static String generateTransactionId(int seq) {
        // Format today's date as "yyyyMMdd" for inclusion in the ID
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        // Combine prefix, date, and zero-padded 4-digit sequence number
        return String.format("TXN%s%04d", date, seq);
    }
}
