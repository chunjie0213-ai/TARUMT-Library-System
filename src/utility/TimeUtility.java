package utility;

import java.time.LocalDate;

/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Utility class for formatting and parsing date values uniformly across the system.
 * Helpful methods used to keep dates consistent in displaying and saving text.
 */
public class TimeUtility {

    /** The standard date format used for display and file storage with strict validation. */
    private static final java.time.format.DateTimeFormatter FMT = java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(java.time.format.ResolverStyle.STRICT);

    /**
     * Converts a LocalDate object into a text string ("dd/MM/yyyy").
     * Returns "N/A" if the date provided is empty (e.g. book not yet returned).
     *
     * @param date The date object to format.
     * @return A formatted date string, or "N/A" if date is empty.
     */
    public static String formatDate(LocalDate date) {
        return (date != null) ? date.format(FMT) : "N/A";
    }

    /**
     * Reads a date string ("dd/MM/yyyy") to a valid LocalDate object.
     * Returns nothing (null) if the string is empty or "N/A"
     * 
     * @param s The written date to parse.
     * @return A LocalDate object holding the date, or empty (null) if the text makes no sense.
     */
    public static LocalDate parseDate(String s) {
        if (s == null || s.trim().isEmpty() || s.equalsIgnoreCase("N/A"))
            return null; // Recognise "N/A" as a missing/null date
        try {
            return LocalDate.parse(s.trim(), FMT);
        } catch (Exception e) {
            return null; // Return null for any unparseable date string
        }
    }
}
