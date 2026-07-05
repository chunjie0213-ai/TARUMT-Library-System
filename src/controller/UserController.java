package controller;

import adt.ADTInterface;
import dao.UserDAO;
import entity.Librarian;
import entity.Staff;
import entity.Student;
import entity.User;

/**
 * @author Ng Chi Hao
 * Description: Controller for User Management module, handling login, search, and CRUD operations for students, staff, and librarians.
 */

public class UserController {

    private ADTInterface<String, User> allUsers;
    private String currentUserId;
    private String lastError = "";
    private BorrowingController borrowCtrl;
    private controller.PaymentController payCtrl;

    public void setBorrowingController(BorrowingController borrowCtrl) {
        this.borrowCtrl = borrowCtrl;
    }

    public void setPaymentController(controller.PaymentController payCtrl) {
        this.payCtrl = payCtrl;
    }
    
    public UserController() {
        allUsers = UserDAO.loadAll();
        currentUserId = null;
    }

    // ── Concurrency Sync ──────────────────────────────────────────────────────
    
    /**
     * Reloads data from files to ensure multiple JVM instances do not overwrite
     * each other's changes or work with stale data.
     */
    public void sync() {
        allUsers = UserDAO.loadAll();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Authentication
    // ══════════════════════════════════════════════════════════════════════════

    public User login(String userId) {
        sync();
        if (userId != null) userId = userId.toUpperCase();
        User user = allUsers.get(userId);
        if (user != null) {
            currentUserId = userId;
            return user;
        }
        lastError = "User ID '" + userId + "' not found.";
        return null;
    }

    public void logout() {
        currentUserId = null;
    }

    public User getCurrentUser() {
        sync();
        if (currentUserId == null) return null;
        return allUsers.get(currentUserId);
    }

    public String getCurrentRole() {
        User user = getCurrentUser();
        return (user != null) ? user.getRole() : null;
    }

    public boolean isCurrentUserLibrarian() {
        return "Librarian".equals(getCurrentRole());
    }

    public boolean isCurrentUserSuperLibrarian() {
        User user = getCurrentUser();
        return (user instanceof Librarian) && ((Librarian) user).isSuperLibrarian();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Validation Helpers
    // ══════════════════════════════════════════════════════════════════════════

    public static boolean isValidName(String name) {
        return name != null && name.matches("^[a-zA-Z ]{2,}$");
    }
    public static boolean isValidYearOfStudy(int year) {
        return year >= 1 && year <= 4;
    }
    
    // ══════════════════════════════════════════════════════════════════════════
    //  Formatting Helpers
    // ══════════════════════════════════════════════════════════════════════════

    public static String toTitleCase(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "N/A";
        }
        return text.trim().toUpperCase();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Account Create 
    // ══════════════════════════════════════════════════════════════════════════

    private boolean createStudent(String id, String name, String course, int yearOfStudy) {
        sync();
        if (id == null || !id.matches("^2\\d{6}$")) {
            lastError = "Student ID must start with '2' and be exactly 7 digits.";
            return false;
        }
        if (!isUniqueId(id)) {
            lastError = "ID '" + id + "' is already in use.";
            return false;
        }
        if (!isValidName(name)) {
            lastError = "Name must contain only letters and spaces, at least 2 characters.";
            return false;
        }
        if (!isValidYearOfStudy(yearOfStudy)) {
            lastError = "Year of study must be between 1 and 4.";
            return false;
        }
        name = name.trim().toUpperCase();
        course = course.trim().toUpperCase();
        allUsers.add(id, new Student(id, name, course, yearOfStudy));
        saveUsers();
        return true;
    }

    private boolean createStaff(String id, String name, String department, String position) {
        sync();
        if (id == null || !id.matches("^[sS]\\d{3}$")) { // Changed pP to sS
            lastError = "Staff ID must start with 'S' followed by a number.";
            return false;
        }
        if (!isUniqueId(id)) {
            lastError = "ID '" + id + "' is already in use.";
            return false;
        }
        if (!isValidName(name)) {
            lastError = "Name must contain only letters and spaces, at least 2 characters.";
            return false;
        }
        name = name.trim().toUpperCase();
        department = department.trim().toUpperCase();
        position = position.trim().toUpperCase();
        allUsers.add(id, new Staff(id, name, department, position));
        saveUsers();
        return true;
    }

    public boolean librarianCreateStudent(String id, String name, String course, int yearOfStudy) {
        if (!isCurrentUserLibrarian()) {
            lastError = "Permission denied. Only Librarians can create accounts for others.";
            return false;
        }
        return createStudent(id, name, course, yearOfStudy);
    }

    public boolean librarianCreateStaff(String id, String name, String department, String position) {
        if (!isCurrentUserLibrarian()) {
            lastError = "Permission denied. Only Librarians can create accounts for others.";
            return false;
        }
        return createStaff(id, name, department, position);
    }

    public String librarianCreateLibrarian(String name) {
        sync();
        if (!isCurrentUserSuperLibrarian()) {
            lastError = "Permission denied. Only the Super Librarian can add new librarians.";
            return null;
        }
        if (!isValidName(name)) {
            lastError = "Name must contain only letters and spaces, at least 2 characters.";
            return null;
        }
        String newId = generateNextLibrarianId();
        allUsers.add(newId, new Librarian(newId, name.trim().toUpperCase(), "Normal"));
        saveUsers();
        return newId;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Lookup
    // ══════════════════════════════════════════════════════════════════════════

    public User getUserById(String id) {
        sync();
        if (id != null) id = id.toUpperCase();
        return allUsers.get(id);
    }

    public Student[] getAllStudents() {
        sync();
        int count = 0;
        for (User u : allUsers.getAll()) {
            if (u instanceof Student) count++;
        }
        Student[] result = new Student[count];
        int i = 0;
        for (User u : allUsers.getAll()) {
            if (u instanceof Student) result[i++] = (Student) u;
        }
        return result;
    }

    public Staff[] getAllStaff() {
        sync();
        int count = 0;
        for (User u : allUsers.getAll()) {
            if (u instanceof Staff) count++;
        }
        Staff[] result = new Staff[count];
        int i = 0;
        for (User u : allUsers.getAll()) {
            if (u instanceof Staff) result[i++] = (Staff) u;
        }
        return result;
    }

    public Librarian[] getAllLibrarians() {
        sync();
        if (!isCurrentUserSuperLibrarian()) {
            lastError = "Permission denied. Only the Super Librarian can view librarian accounts.";
            return new Librarian[0];
        }
        int count = 0;
        for (User u : allUsers.getAll()) {
            if (u instanceof Librarian) count++;
        }
        Librarian[] result = new Librarian[count];
        int i = 0;
        for (User u : allUsers.getAll()) {
            if (u instanceof Librarian) result[i++] = (Librarian) u;
        }
        return result;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Account Update
    // ══════════════════════════════════════════════════════════════════════════

    public boolean librarianUpdateStudent(String targetId, String name, String course, int yearOfStudy) {
        sync();
        if (!isCurrentUserLibrarian()) {
            lastError = "Permission denied. Only Librarians can update other users.";
            return false;
        }
        if (targetId != null) targetId = targetId.toUpperCase();
        User target = allUsers.get(targetId);
        if (target == null || !(target instanceof Student)) {
            lastError = "Student with ID '" + targetId + "' not found.";
            return false;
        }
        if (name != null && !name.isEmpty() && !isValidName(name)) {
            lastError = "Name must contain only letters and spaces, at least 2 characters.";
            return false;
        }
        if (yearOfStudy > 0 && !isValidYearOfStudy(yearOfStudy)) {
            lastError = "Year of study must be between 1 and 4.";
            return false;
        }
        Student s = (Student) target;
        if (name != null && !name.isEmpty()) s.setName(name.trim().toUpperCase());
        if (course != null && !course.isEmpty()) s.setCourse(course.trim().toUpperCase());
        if (yearOfStudy > 0) s.setYearOfStudy(yearOfStudy);
        saveUsers();
        return true;
    }

    public boolean librarianUpdateStaff(String targetId, String name, String department, String position) {
        sync();
        if (!isCurrentUserLibrarian()) {
            lastError = "Permission denied. Only Librarians can update other users.";
            return false;
        }
        if (targetId != null) targetId = targetId.toUpperCase();
        User target = allUsers.get(targetId);
        if (target == null || !(target instanceof Staff)) {
            lastError = "Staff with ID '" + targetId + "' not found.";
            return false;
        }
        if (name != null && !name.isEmpty() && !isValidName(name)) {
            lastError = "Name must contain only letters and spaces, at least 2 characters.";
            return false;
        }
        Staff st = (Staff) target;
        if (name != null && !name.isEmpty()) st.setName(name.trim().toUpperCase());
        if (department != null && !department.isEmpty()) st.setDepartment(department.trim().toUpperCase());
        if (position != null && !position.isEmpty()) st.setPosition(position.trim().toUpperCase());
        saveUsers();
        return true;
    }

    public boolean librarianUpdateLibrarian(String targetId, String name) {
        sync();
        if (!isCurrentUserSuperLibrarian()) {
            lastError = "Permission denied. Only the Super Librarian can update other librarians.";
            return false;
        }
        if (targetId != null) targetId = targetId.toUpperCase();
        User target = allUsers.get(targetId);
        if (target == null || !(target instanceof Librarian)) {
            lastError = "Librarian with ID '" + targetId + "' not found.";
            return false;
        }
        if (name != null && !name.isEmpty() && !isValidName(name)) {
            lastError = "Name must contain only letters and spaces, at least 2 characters.";
            return false;
        }
        if (name != null && !name.isEmpty()) target.setName(name.trim().toUpperCase());
        saveUsers();
        return true;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Account Delete
    // ══════════════════════════════════════════════════════════════════════════

    public boolean deleteStudent(String targetId) {
        sync();
        if (!isCurrentUserLibrarian()) {
            lastError = "Permission denied. Only Librarians can delete accounts.";
            return false;
        }
        if (targetId != null) targetId = targetId.toUpperCase();
        User target = allUsers.get(targetId);
        if (target == null || !(target instanceof Student)) {
            lastError = "Student with ID '" + targetId + "' not found.";
            return false;
        }
        if (borrowCtrl != null) {
            entity.Loan[] activeLoans = borrowCtrl.getActiveBorrowingsByUserId(targetId);
            if (activeLoans.length > 0) {
                lastError = "Cannot delete student '" + targetId + "'. They still have " + activeLoans.length + " unreturned book(s).";
                return false;
            }
        }
        if (payCtrl != null) {
            double unpaid = payCtrl.getTotalUnpaidFines(targetId);
            if (unpaid > 0) {
                lastError = "Cannot delete student '" + targetId + "'. They have RM " + String.format("%.2f", unpaid) + " in unpaid fines.";
                return false;
            }
        }
        allUsers.remove(targetId);
        saveUsers();
        return true;
    }

    public boolean deleteStaff(String targetId) {
        sync();
        if (!isCurrentUserLibrarian()) {
            lastError = "Permission denied. Only Librarians can delete accounts.";
            return false;
        }
        if (targetId != null) targetId = targetId.toUpperCase();
        User target = allUsers.get(targetId);
        if (target == null || !(target instanceof Staff)) {
            lastError = "Staff with ID '" + targetId + "' not found.";
            return false;
        }
        if (borrowCtrl != null) {
            entity.Loan[] activeLoans = borrowCtrl.getActiveBorrowingsByUserId(targetId);
            if (activeLoans.length > 0) {
                lastError = "Cannot delete staff '" + targetId + "'. They still have " + activeLoans.length + " unreturned book(s).";
                return false;
            }
        }
        if (payCtrl != null) {
            double unpaid = payCtrl.getTotalUnpaidFines(targetId);
            if (unpaid > 0) {
                lastError = "Cannot delete staff '" + targetId + "'. They have RM " + String.format("%.2f", unpaid) + " in unpaid fines.";
                return false;
            }
        }
        allUsers.remove(targetId);
        saveUsers();
        return true;
    }

    public boolean deleteLibrarian(String targetId) {
        sync();
        if (!isCurrentUserSuperLibrarian()) {
            lastError = "Permission denied. Only the Super Librarian can delete librarian accounts.";
            return false;
        }
        if (targetId != null) targetId = targetId.toUpperCase();
        if (targetId.equals(currentUserId)) {
            lastError = "Action denied. You cannot delete your own account while logged in.";
            return false;
        }
        User target = allUsers.get(targetId);
        if (target == null || !(target instanceof Librarian)) {
            lastError = "Librarian with ID '" + targetId + "' not found.";
            return false;
        }
        if (((Librarian) target).isSuperLibrarian()) {
            lastError = "Cannot delete a Super Librarian account.";
            return false;
        }
        if (borrowCtrl != null) {
            entity.Loan[] activeLoans = borrowCtrl.getActiveBorrowingsByUserId(targetId);
            if (activeLoans.length > 0) {
                lastError = "Cannot delete librarian '" + targetId + "'. They still have " + activeLoans.length + " unreturned book(s).";
                return false;
            }
        }
        if (payCtrl != null) {
            double unpaid = payCtrl.getTotalUnpaidFines(targetId);
            if (unpaid > 0) {
                lastError = "Cannot delete librarian '" + targetId + "'. They have RM " + String.format("%.2f", unpaid) + " in unpaid fines.";
                return false;
            }
        }
        allUsers.remove(targetId);
        saveUsers();
        return true;
    }
    
    // ══════════════════════════════════════════════════════════════════════════
    //  Account Search
    // ══════════════════════════════════════════════════════════════════════════

    public Student[] searchStudents(String field, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return new Student[0];
        String lowerKey = keyword.trim().toLowerCase();
        Student[] all = getAllStudents();
        int count = 0;
        for (Student s : all) {
            if (matchesStudent(s, field, lowerKey)) count++;
        }
        Student[] result = new Student[count];
        int i = 0;
        for (Student s : all) {
            if (matchesStudent(s, field, lowerKey)) result[i++] = s;
        }
        return result;
    }

    private boolean matchesStudent(Student s, String field, String lowerKey) {
        switch (field) {
            case "id":    return s.getId().toLowerCase().contains(lowerKey);
            case "name":  return s.getName().toLowerCase().contains(lowerKey);
            case "course":return s.getCourse().toLowerCase().contains(lowerKey);
            case "year":  return String.valueOf(s.getYearOfStudy()).equals(lowerKey);
            default:      return false;
        }
    }

    public Staff[] searchStaff(String field, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return new Staff[0];
        String lowerKey = keyword.trim().toLowerCase();
        Staff[] all = getAllStaff();
        int count = 0;
        for (Staff s : all) {
            if (matchesStaff(s, field, lowerKey)) count++;
        }
        Staff[] result = new Staff[count];
        int i = 0;
        for (Staff s : all) {
            if (matchesStaff(s, field, lowerKey)) result[i++] = s;
        }
        return result;
    }

    private boolean matchesStaff(Staff s, String field, String lowerKey) {
        switch (field) {
            case "id":        return s.getId().toLowerCase().contains(lowerKey);
            case "name":      return s.getName().toLowerCase().contains(lowerKey);
            case "department":return s.getDepartment().toLowerCase().contains(lowerKey);
            case "position":  return s.getPosition().toLowerCase().contains(lowerKey);
            default:          return false;
        }
    }

    public Librarian[] searchLibrarians(String keyword) {
        if (!isCurrentUserSuperLibrarian()) {
            lastError = "Permission denied. Only the Super Librarian can search librarian accounts.";
            return new Librarian[0];
        }
        if (keyword == null || keyword.trim().isEmpty()) return new Librarian[0];
        String lowerKey = keyword.trim().toLowerCase();
        Librarian[] all = getAllLibrarians();
        int count = 0;
        for (Librarian lib : all) {
            if (lib.getName().toLowerCase().contains(lowerKey)) count++;
        }
        Librarian[] result = new Librarian[count];
        int i = 0;
        for (Librarian lib : all) {
            if (lib.getName().toLowerCase().contains(lowerKey)) result[i++] = lib;
        }
        return result;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Utility
    // ══════════════════════════════════════════════════════════════════════════

    public boolean isUniqueId(String id) {
        sync();
        if (id != null) id = id.toUpperCase();
        return allUsers.get(id) == null;
    }

    public String getLastError() {
        return lastError;
    }

    private String generateNextLibrarianId() {
        sync();
        int max = 0;
        for (User u : allUsers.getAll()) {
            if (u instanceof Librarian && u.getId().startsWith("L")) {
                try {
                    int num = Integer.parseInt(u.getId().substring(1));
                    if (num > max) max = num;
                } catch (NumberFormatException e) { /* skip */ }
            }
        }
        return String.format("L%02d", max + 1);
    }

    private void saveUsers() {
        UserDAO.saveAll(allUsers);
    }
}