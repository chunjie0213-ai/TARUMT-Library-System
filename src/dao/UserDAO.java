package dao;

import adt.ADTInterface;
import adt.LinkedHashMap;
import entity.Librarian;
import entity.Staff;
import entity.Student;
import entity.User;
import java.io.*;

/**
 * @author Ng Chi Hao
 * Description: Data Access Object for managing User (Student, Staff, and Librarian) persistence.
 */

public class UserDAO {

    private static final String STUDENT_FILE = "student.dat";
    private static final String STAFF_FILE = "staff.dat";
    private static final String LIBRARIAN_FILE = "librarian.dat";
    private static final String DELIMITER = "\\|";
    private static final String WRITE_DELIM = "|";

    public static ADTInterface<String, User> loadAll() {
        LinkedHashMap<String, User> map = new LinkedHashMap<>();
        loadStudents(map);
        loadStaff(map);
        loadLibrarians(map);
        return map;
    }

    public static void saveAll(ADTInterface<String, User> map) {
        saveStudents(map);
        saveStaff(map);
        saveLibrarians(map);
    }

    // ── Student I/O ─────────────────────────────────────────────────────────

    private static void loadStudents(ADTInterface<String, User> map) {
        File file = new File(STUDENT_FILE);
        if (!file.exists()) {
            System.out.println("[DAO] student.dat not found. Generating default students...");
            map.add("2200001", new Student("2200001", "Default Student", "N/A", 1));
            map.add("2200002", new Student("2200002", "Default Student Two", "N/A", 1));
            saveStudents(map);
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty())
                    continue;
                String[] parts = line.split(DELIMITER, -1);
                if (parts.length >= 4) {
                    // --- NEW: Normalize data on load ---
                    map.add(parts[0], new Student(
                            parts[0], 
                            parts[1].trim().toUpperCase(), 
                            parts[2].trim().toUpperCase(), 
                            parseYear(parts[3])
                    ));
                } else {
                    map.add(parts[0], new Student(parts[0], "Student " + parts[0], "N/A", 1));
                }
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error loading students: " + e.getMessage() + "\u001B[0m");
        }
    }

    private static void loadStaff(ADTInterface<String, User> map) {
        File file = new File(STAFF_FILE);
        if (!file.exists()) {
            System.out.println("[DAO] staff.dat not found. Generating default staff...");
            map.add("S001", new Staff("S001", "Default Staff", "N/A", "N/A"));
            map.add("S002", new Staff("S002", "Default Staff Two", "N/A", "N/A"));
            saveStaff(map);
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty())
                    continue;
                String[] parts = line.split(DELIMITER, -1);
                if (parts.length >= 4) {
                    // --- NEW: Normalize data on load ---
                    map.add(parts[0], new Staff(
                            parts[0], 
                            parts[1].trim().toUpperCase(), 
                            parts[2].trim().toUpperCase(), 
                            parts[3].trim().toUpperCase()
                    ));
                } else {
                    map.add(parts[0], new Staff(parts[0], "Staff " + parts[0], "N/A", "N/A"));
                }
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error loading staff: " + e.getMessage() + "\u001B[0m");
        }
    }

    private static void loadLibrarians(ADTInterface<String, User> map) {
        File file = new File(LIBRARIAN_FILE);
        if (!file.exists()) {
            System.out.println("[DAO] librarian.dat not found. Generating default librarians...");
            map.add("L01", new Librarian("L01", "Admin Librarian", "Super"));
            map.add("L02", new Librarian("L02", "Assistant Librarian", "Normal"));
            saveLibrarians(map);
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty())
                    continue;
                String[] parts = line.split(DELIMITER, -1);
                if (parts.length >= 3) {
                    map.add(parts[0], new Librarian(
                            parts[0], 
                            parts[1].trim().toUpperCase(), 
                            parts[2]
                    ));
                } else if (parts.length >= 2) {
                    String level = "L01".equals(parts[0]) ? "Super" : "Normal";
                    map.add(parts[0], new Librarian(
                            parts[0], 
                            parts[1].trim().toUpperCase(), 
                            level
                    ));
                } else {
                    String level = "L01".equals(parts[0]) ? "Super" : "Normal";
                    map.add(parts[0], new Librarian(parts[0], "Librarian " + parts[0], level));
                }
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error loading librarians: " + e.getMessage() + "\u001B[0m");
        }
    }

    // ── Save Methods ────────────────────────────────────────────────────────

    public static void saveStudents(ADTInterface<String, User> map) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(STUDENT_FILE))) {
            for (User u : map.getAll()) {
                if (u instanceof Student) {
                    pw.println(u.toFileString());
                }
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error saving students: " + e.getMessage() + "\u001B[0m");
        }
    }

    public static void saveStaff(ADTInterface<String, User> map) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(STAFF_FILE))) {
            for (User u : map.getAll()) {
                if (u instanceof Staff) {
                    pw.println(u.toFileString());
                }
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error saving staff: " + e.getMessage() + "\u001B[0m");
        }
    }

    public static void saveLibrarians(ADTInterface<String, User> map) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(LIBRARIAN_FILE))) {
            for (User u : map.getAll()) {
                if (u instanceof Librarian) {
                    pw.println(u.toFileString());
                }
            }
        } catch (IOException e) {
            System.err.println("\u001B[31m[DAO] Error saving librarians: " + e.getMessage() + "\u001B[0m");
        }
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private static int parseYear(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}