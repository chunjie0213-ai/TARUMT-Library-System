package dao;

import java.io.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Specialized DAO for logging and loading asset discard events (Total Loss).
 */
public class DiscardedAssetDAO {
    private static final String FILE_PATH = "discarded_assets.dat";

    public static void log(String logEntry) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(FILE_PATH, true))) {
            bw.write(LocalDate.now() + "|" + logEntry);
            bw.newLine();
        } catch (IOException e) {
            System.err.println("Error logging discarded asset: " + e.getMessage());
        }
    }

    public static List<String> loadAll() {
        List<String> logs = new ArrayList<>();
        File file = new File(FILE_PATH);
        if (!file.exists()) return logs;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                logs.add(line);
            }
        } catch (IOException e) {
            System.err.println("Error loading discarded assets: " + e.getMessage());
        }
        return logs;
    }
}
