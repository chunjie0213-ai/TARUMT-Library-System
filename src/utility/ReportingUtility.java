package utility;

/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Utility class for reporting-related data operations,
 *         such as sorting.
 */
public class ReportingUtility {

    /**
     * Sorts names and 2D statistics arrays based on the total count (index 0) in
     * descending order.
     */
    public static void bubbleSort(String[] names, int[][] stats, int count) {
        for (int i = 0; i < count - 1; i++) {
            for (int j = 0; j < count - i - 1; j++) {
                if (stats[j][0] < stats[j + 1][0]) {
                    // Swap the stats arrays
                    int[] tempStats = stats[j];
                    stats[j] = stats[j + 1];
                    stats[j + 1] = tempStats;

                    // Swap the names
                    String tempName = names[j];
                    names[j] = names[j + 1];
                    names[j + 1] = tempName;
                }
            }
        }
    }

    /**
     * Sorts names and 1D count arrays in descending order.
     */
    public static void bubbleSort(String[] names, int[] counts, int count) {
        for (int i = 0; i < count - 1; i++) {
            for (int j = 0; j < count - i - 1; j++) {
                if (counts[j] < counts[j + 1]) {
                    // Swap counts
                    int tempCount = counts[j];
                    counts[j] = counts[j + 1];
                    counts[j + 1] = tempCount;

                    // Swap names
                    String tempName = names[j];
                    names[j] = names[j + 1];
                    names[j + 1] = tempName;
                }
            }
        }
    }
}
