package boundary;

import controller.BorrowingController;
import controller.PaymentController;
import controller.UserController;
import entity.Librarian;
import entity.Staff;
import entity.Student;
import entity.User;
import utility.DisplayUtility;
import utility.QueryUtility;
import utility.ReportingUtility;

/**
 * @author Ng Chi Hao
 *         Description: UI class for librarian-specific operations including
 *         user management and reporting.
 */

public class LibrarianUI {

    private final UserController controller;
    private final BorrowingController borrowCtrl;
    private final PaymentController payCtrl;

    private static final String NAME_REGEX = "^[a-zA-Z ]{2,}$";
    private static final String NAME_HINT = "Name must contain only letters and spaces, at least 2 characters.";

    public LibrarianUI(UserController controller, BorrowingController borrowCtrl, PaymentController payCtrl) {
        this.controller = controller;
        this.borrowCtrl = borrowCtrl;
        this.payCtrl = payCtrl;
    }

    public void viewAllStudents() {
        Student[] students = controller.getAllStudents();
        System.out.println("\n--- All Students ---");
        DisplayUtility.printDivider(70);
        System.out.printf("  %-12s %-20s %-25s %-5s%n", "ID", "Name", "Course", "Year");
        DisplayUtility.printDivider(70);
        for (Student s : students) {
            System.out.printf("  %-12s %-20s %-25s %-5d%n",
                    s.getId(), s.getName(), s.getCourse(), s.getYearOfStudy());
        }
        System.out.println("\n  Total: " + students.length + " Student(s)");
        DisplayUtility.pressEnterToContinue();
    }

    public void viewAllStaff() {
        Staff[] staffArr = controller.getAllStaff();
        System.out.println("\n--- All Staff ---");
        DisplayUtility.printDivider(70);
        System.out.printf("  %-12s %-20s %-15s %-15s%n", "ID", "Name", "Department", "Position");
        DisplayUtility.printDivider(70);
        for (Staff st : staffArr) {
            System.out.printf("  %-12s %-20s %-15s %-15s%n",
                    st.getId(), st.getName(), st.getDepartment(), st.getPosition());
        }
        System.out.println("\n  Total: " + staffArr.length + " Staff(s)");
        DisplayUtility.pressEnterToContinue();
    }

    public void viewAllLibrarians() {
        Librarian[] libs = controller.getAllLibrarians();
        System.out.println("\n--- All Librarians ---");
        DisplayUtility.printDivider(45);
        System.out.printf("  %-8s %-20s %-10s%n", "ID", "Name", "Level");
        DisplayUtility.printDivider(45);
        for (Librarian lib : libs) {
            System.out.printf("  %-8s %-20s %-10s%n", lib.getId(), lib.getName(), lib.getLevel());
        }
        System.out.println("\n  Total: " + libs.length + " Librarian(s)");
        DisplayUtility.pressEnterToContinue();
    }

    public void searchLibrarian() {
        System.out.println("\n--- Search Librarian ---");
        String keyword = QueryUtility.promptNonEmpty("Enter Name: ");
        Librarian[] results = controller.searchLibrarians(keyword);
        displayLibrarianResults(results, keyword);
    }

    public void searchStudent() {
        System.out.println("\n--- Search Student ---");
        System.out.println("1. By ID");
        System.out.println("2. By Name");
        System.out.println("3. By Course");
        System.out.println("4. By Year");
        System.out.println("0. Cancel");
        String fieldOpt = QueryUtility.promptPattern("Select Attribute (0-4): ", "^[0-4]$", "Invalid option.");
        if (fieldOpt.equals("0"))
            return;
        String field = "id";
        if (fieldOpt.equals("2"))
            field = "name";
        else if (fieldOpt.equals("3"))
            field = "course";
        else if (fieldOpt.equals("4"))
            field = "year";
        String keyword = QueryUtility.promptNonEmpty("Enter search keyword: ");
        entity.Student[] results = controller.searchStudents(field, keyword);
        displayStudentResults(results, keyword);
    }

    public void searchStaff() {
        System.out.println("\n--- Search Staff ---");
        System.out.println("1. By ID");
        System.out.println("2. By Name");
        System.out.println("3. By Department");
        System.out.println("4. By Position");
        System.out.println("0. Cancel");
        String fieldOpt = QueryUtility.promptPattern("Select Attribute (0-4): ", "^[0-4]$", "Invalid option.");
        if (fieldOpt.equals("0"))
            return;
        String field = "id";
        if (fieldOpt.equals("2"))
            field = "name";
        else if (fieldOpt.equals("3"))
            field = "department";
        else if (fieldOpt.equals("4"))
            field = "position";
        String keyword = QueryUtility.promptNonEmpty("Enter search keyword: ");
        entity.Staff[] results = controller.searchStaff(field, keyword);
        displayStaffResults(results, keyword);
    }

    private static final int MAX_DISPLAY = 3;

    private void displayStudentResults(Student[] results, String keyword) {
        if (results.length == 0) {
            QueryUtility.printError("No matching students found for '" + keyword + "'.");
            return;
        }
        int displayCount = Math.min(results.length, MAX_DISPLAY);
        System.out.println("\n--- Search Results ---");
        DisplayUtility.printDivider(70);
        System.out.printf("  %-12s %-20s %-25s %-5s%n", "ID", "Name", "Course", "Year");
        DisplayUtility.printDivider(70);
        for (int i = 0; i < displayCount; i++) {
            System.out.printf("  %-12s %-20s %-25s %-5d%n",
                    results[i].getId(), results[i].getName(),
                    results[i].getCourse(), results[i].getYearOfStudy());
        }
        if (results.length > MAX_DISPLAY) {
            System.out.println("\n  Showing " + MAX_DISPLAY + " of " + results.length
                    + " results.");
        } else {
            System.out.println("\n  Total: " + results.length + " result(s)");
        }
        DisplayUtility.pressEnterToContinue();
    }

    private void displayStaffResults(Staff[] results, String keyword) {
        if (results.length == 0) {
            QueryUtility.printError("No matching staff found for '" + keyword + "'.");
            return;
        }
        int displayCount = Math.min(results.length, MAX_DISPLAY);
        System.out.println("\n--- Search Results ---");
        DisplayUtility.printDivider(70);
        System.out.printf("  %-12s %-20s %-15s %-15s%n", "ID", "Name", "Department", "Position");
        DisplayUtility.printDivider(70);
        for (int i = 0; i < displayCount; i++) {
            System.out.printf("  %-12s %-20s %-15s %-15s%n",
                    results[i].getId(), results[i].getName(),
                    results[i].getDepartment(), results[i].getPosition());
        }
        if (results.length > MAX_DISPLAY) {
            System.out.println("\n  Showing " + MAX_DISPLAY + " of " + results.length
                    + " results.");
        } else {
            System.out.println("\n  Total: " + results.length + " result(s)");
        }
        DisplayUtility.pressEnterToContinue();
    }

    private void displayLibrarianResults(Librarian[] results, String keyword) {
        if (results.length == 0) {
            QueryUtility.printError("No matching librarians found for '" + keyword + "'.");
            return;
        }
        int displayCount = Math.min(results.length, MAX_DISPLAY);
        System.out.println("\n--- Search Results ---");
        DisplayUtility.printDivider(35);
        System.out.printf("  %-8s %-20s%n", "ID", "Name");
        DisplayUtility.printDivider(35);
        for (int i = 0; i < displayCount; i++) {
            System.out.printf("  %-8s %-20s%n",
                    results[i].getId(), results[i].getName());
        }
        if (results.length > MAX_DISPLAY) {
            System.out.println("\n  Showing " + MAX_DISPLAY + " of " + results.length
                    + " results.");
        } else {
            System.out.println("\n  Total: " + results.length + " result(s)");
        }
        DisplayUtility.pressEnterToContinue();
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Add New User
    // ══════════════════════════════════════════════════════════════════════════

    public void addStudent() {
        System.out.println("\n--- Add Student ---");
        String id = QueryUtility.promptPattern("Enter Student ID (e.g., 2200001 or 0 to cancel): ",
                "^(2\\d{6}|0)$", "Student ID must start with '2' and be exactly 7 digits.");
        if ("0".equals(id)) {
            System.out.println("  Cancelled.");
            return;
        }
        if (!controller.isUniqueId(id)) {
            QueryUtility.printError("ID '" + id + "' is already in use.");
            return;
        }
        String name = QueryUtility.promptName("Enter Name: ", NAME_REGEX, NAME_HINT);
        System.out.print("Enter Course (press Enter to skip): ");
        String course = QueryUtility.scanner.nextLine().trim();
        if (course.isEmpty())
            course = "N/A";
        int year = QueryUtility.promptYear("Enter Year of Study (1-4 or press Enter to skip): ", true);
        if (controller.librarianCreateStudent(id, name, course, year)) {
            System.out.println("  Student created successfully!");
        } else {
            QueryUtility.printError(controller.getLastError());
        }
    }

    public void addStaff() {
        System.out.println("\n--- Add Staff ---");
        String id = QueryUtility.promptPattern("Enter Staff ID (e.g., S001 or 0 to cancel): ",
                "^([sS]\\d{3}|0)$", "Staff ID must start with 'S' followed by a number.");
        if ("0".equals(id)) {
            System.out.println("  Cancelled.");
            return;
        }
        if (!controller.isUniqueId(id)) {
            QueryUtility.printError("ID '" + id + "' is already in use.");
            return;
        }
        String name = QueryUtility.promptName("Enter Name: ", NAME_REGEX, NAME_HINT);
        System.out.print("Enter Department (press Enter to skip): ");
        String department = QueryUtility.scanner.nextLine().trim();
        if (department.isEmpty())
            department = "N/A";
        System.out.print("Enter Position (press Enter to skip): ");
        String position = QueryUtility.scanner.nextLine().trim();
        if (position.isEmpty())
            position = "N/A";
        if (controller.librarianCreateStaff(id, name, department, position)) {
            System.out.println("  Staff created successfully!");
        } else {
            QueryUtility.printError(controller.getLastError());
        }
    }

    public void addLibrarian() {
        System.out.println("\n--- Add Librarian ---");
        String name = QueryUtility.promptName("Enter Name: ", NAME_REGEX, NAME_HINT);

        String newId = controller.librarianCreateLibrarian(name);
        if (newId != null) {
            System.out.println("  Librarian created successfully! Auto-generated ID: " + newId);
        } else {
            QueryUtility.printError(controller.getLastError());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Update User Profile
    // ══════════════════════════════════════════════════════════════════════════

    public void updateStudent() {
        System.out.println("\n--- Update Student ---");
        String id = QueryUtility.promptNonEmpty("Enter Student ID (or 0 to cancel): ");
        if ("0".equals(id)) {
            System.out.println("  Cancelled.");
            return;
        }
        User target = controller.getUserById(id);
        if (target == null || !(target instanceof Student)) {
            QueryUtility.printError("Student with ID '" + id.toUpperCase() + "' not found.");
            return;
        }
        Student s = (Student) target;
        String newName = s.getName();
        String newCourse = s.getCourse();
        int newYear = s.getYearOfStudy();
        int opt = -1;
        do {
            System.out.println("\nCurrent Information:");
            System.out.println("   ID: " + s.getId());
            System.out.println("1. Name: " + newName);
            System.out.println("2. Course: " + newCourse);
            System.out.println("3. Year of Study: " + newYear);
            System.out.println("4. Confirm Updates");
            System.out.println("0. Cancel");
            System.out.print("Select field to update: ");
            try {
                opt = Integer.parseInt(QueryUtility.scanner.nextLine());
                switch (opt) {
                    case 1:
                        newName = QueryUtility.promptName("Enter New Name: ", NAME_REGEX, NAME_HINT).toUpperCase();
                        break;
                    case 2:
                        System.out.print("Enter New Course: ");
                        newCourse = QueryUtility.scanner.nextLine().trim().toUpperCase();
                        if (newCourse.isEmpty())
                            newCourse = "N/A";
                        break;
                    case 3:
                        newYear = QueryUtility.promptYear("Enter New Year (1-4): ", false);
                        break;
                    case 4:
                        if (controller.librarianUpdateStudent(s.getId(), newName, newCourse, newYear)) {
                            System.out.println("  Student updated successfully!");
                        } else {
                            QueryUtility.printError(controller.getLastError());
                        }
                        break;
                    case 0:
                        System.out.println("  Update cancelled.");
                        break;
                    default:
                        QueryUtility.printError("Invalid input. Please enter 0-4.");
                }
            } catch (Exception e) {
                QueryUtility.printError("Invalid input. Please enter 0-4.");
                opt = -1;
            }
        } while (opt != 4 && opt != 0);
    }

    public void updateStaff() {
        System.out.println("\n--- Update Staff ---");
        String id = QueryUtility.promptNonEmpty("Enter Staff ID (or 0 to cancel): ");
        if ("0".equals(id)) {
            System.out.println("  Cancelled.");
            return;
        }
        User target = controller.getUserById(id);
        if (target == null || !(target instanceof Staff)) {
            QueryUtility.printError("Staff with ID '" + id.toUpperCase() + "' not found.");
            return;
        }
        Staff st = (Staff) target;
        String newName = st.getName();
        String newDept = st.getDepartment();
        String newPos = st.getPosition();
        int opt = -1;
        do {
            System.out.println("\nCurrent Information:");
            System.out.println("   ID: " + st.getId());
            System.out.println("1. Name: " + newName);
            System.out.println("2. Department: " + newDept);
            System.out.println("3. Position: " + newPos);
            System.out.println("4. Confirm Updates");
            System.out.println("0. Cancel");
            System.out.print("Select field to update: ");
            try {
                opt = Integer.parseInt(QueryUtility.scanner.nextLine());
                switch (opt) {
                    case 1:
                        newName = QueryUtility.promptName("Enter New Name: ", NAME_REGEX, NAME_HINT).toUpperCase();
                        break;
                    case 2:
                        System.out.print("Enter New Department: ");
                        newDept = QueryUtility.scanner.nextLine().trim().toUpperCase();
                        if (newDept.isEmpty())
                            newDept = "N/A";
                        break;
                    case 3:
                        System.out.print("Enter New Position: ");
                        newPos = QueryUtility.scanner.nextLine().trim().toUpperCase();
                        if (newPos.isEmpty())
                            newPos = "N/A";
                        break;
                    case 4:
                        if (controller.librarianUpdateStaff(st.getId(), newName, newDept, newPos)) {
                            System.out.println("  Staff updated successfully!");
                        } else {
                            QueryUtility.printError(controller.getLastError());
                        }
                        break;
                    case 0:
                        System.out.println("  Update cancelled.");
                        break;
                    default:
                        QueryUtility.printError("Invalid input. Please enter 0-4.");
                }
            } catch (Exception e) {
                QueryUtility.printError("Invalid input. Please enter 0-4.");
                opt = -1;
            }
        } while (opt != 4 && opt != 0);
    }

    public void updateLibrarian() {
        System.out.println("\n--- Update Librarian ---");
        String id = QueryUtility.promptNonEmpty("Enter Librarian ID (or 0 to cancel): ");
        if ("0".equals(id)) {
            System.out.println("  Cancelled.");
            return;
        }
        User target = controller.getUserById(id);
        if (target == null || !(target instanceof Librarian)) {
            QueryUtility.printError("Librarian with ID '" + id.toUpperCase() + "' not found.");
            return;
        }
        Librarian lib = (Librarian) target;
        String newName = lib.getName();
        int opt = -1;
        do {
            System.out.println("\nCurrent Information:");
            System.out.println("   ID: " + lib.getId());
            System.out.println("   Level: " + lib.getLevel());
            System.out.println("1. Name: " + newName);
            System.out.println("2. Confirm Updates");
            System.out.println("0. Cancel");
            System.out.print("Select field to update: ");
            try {
                opt = Integer.parseInt(QueryUtility.scanner.nextLine());
                switch (opt) {
                    case 1:
                        newName = QueryUtility.promptName("Enter New Name: ", NAME_REGEX, NAME_HINT).toUpperCase();
                        break;
                    case 2:
                        if (controller.librarianUpdateLibrarian(lib.getId(), newName)) {
                            System.out.println("  Librarian updated successfully!");
                        } else {
                            QueryUtility.printError(controller.getLastError());
                        }
                        break;
                    case 0:
                        System.out.println("  Update cancelled.");
                        break;
                    default:
                        QueryUtility.printError("Invalid input. Please enter 0-2.");
                }
            } catch (Exception e) {
                QueryUtility.printError("Invalid input. Please enter 0-2.");
                opt = -1;
            }
        } while (opt != 2 && opt != 0);
    }

    public void viewMyProfile() {
        User user = controller.getCurrentUser();
        System.out.println("\n--- My Profile ---");
        System.out.println("  ID: " + user.getId());
        System.out.println("  Name: " + user.getName());
        System.out.println("  " + user.getDisplayInfo());
        utility.DisplayUtility.pressEnterToContinue();
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Delete User
    // ══════════════════════════════════════════════════════════════════════════

    public void deleteStudent() {
        System.out.println("\n--- Delete Student ---");
        String id = QueryUtility.promptNonEmpty("Enter Student ID (or 0 to cancel): ");
        if ("0".equals(id)) {
            System.out.println("  Cancelled.");
            return;
        }
        User target = controller.getUserById(id);
        if (target == null || !(target instanceof Student)) {
            QueryUtility.printError("Student with ID '" + id.toUpperCase() + "' not found.");
            DisplayUtility.pressEnterToContinue();
            return;
        }
        System.out.println("  Student: " + target.getName() + " (ID: " + target.getId() + ")");
        if (!QueryUtility.promptYn("  Are you sure you want to PERMANENTLY delete this account? (Y/N): ")) {
            System.out.println("  Deletion cancelled.");
            return;
        }
        if (controller.deleteStudent(id)) {
            System.out.println("  Student deleted successfully.");
        } else {
            QueryUtility.printError(controller.getLastError());
        }
        DisplayUtility.pressEnterToContinue();
    }

    public void deleteStaff() {
        System.out.println("\n--- Delete Staff ---");
        String id = QueryUtility.promptNonEmpty("Enter Staff ID (or 0 to cancel): ");
        if ("0".equals(id)) {
            System.out.println("  Cancelled.");
            return;
        }
        User target = controller.getUserById(id);
        if (target == null || !(target instanceof Staff)) {
            QueryUtility.printError("Staff with ID '" + id.toUpperCase() + "' not found.");
            DisplayUtility.pressEnterToContinue();
            return;
        }
        System.out.println("  Staff: " + target.getName() + " (ID: " + target.getId() + ")");
        if (!QueryUtility.promptYn("  Are you sure you want to PERMANENTLY delete this account? (Y/N): ")) {
            System.out.println("  Deletion cancelled.");
            return;
        }
        if (controller.deleteStaff(id)) {
            System.out.println("  Staff deleted successfully.");
        } else {
            QueryUtility.printError(controller.getLastError());
        }
        DisplayUtility.pressEnterToContinue();
    }

    public void deleteLibrarian() {
        System.out.println("\n--- Delete Librarian ---");
        String id = QueryUtility.promptNonEmpty("Enter Librarian ID (or 0 to cancel): ");
        if ("0".equals(id)) {
            System.out.println("  Cancelled.");
            return;
        }
        User target = controller.getUserById(id);
        if (target == null || !(target instanceof Librarian)) {
            QueryUtility.printError("Librarian with ID '" + id.toUpperCase() + "' not found.");
            DisplayUtility.pressEnterToContinue();
            return;
        }
        Librarian lib = (Librarian) target;
        if (lib.isSuperLibrarian()) {
            QueryUtility.printError("Action denied. Cannot delete a Super Librarian account.");
            DisplayUtility.pressEnterToContinue();
            return;
        }
        System.out.println("  Librarian: " + lib.getName() + " (ID: " + lib.getId() + ")");
        if (!QueryUtility.promptYn("  Are you sure you want to PERMANENTLY delete this account? (Y/N): ")) {
            System.out.println("  Deletion cancelled.");
            return;
        }
        if (controller.deleteLibrarian(id)) {
            System.out.println("  Librarian deleted successfully.");
        } else {
            QueryUtility.printError(controller.getLastError());
        }
        DisplayUtility.pressEnterToContinue();
    }

    public void generateStudentReport() {
        Student[] students = controller.getAllStudents();
        System.out.println("\n" + "=".repeat(70));
        System.out.printf("%35s%n", "Student Statistic Report");
        System.out.println("=".repeat(70));
        if (students.length == 0) {
            System.out.println("  No students registered in the system.");
            DisplayUtility.pressEnterToContinue();
            return;
        }
        String[] courses = new String[students.length];
        int[][] stats = new int[students.length][6];
        int courseCount = 0;
        for (Student s : students) {
            String c = s.getCourse();
            int index = -1;

            for (int i = 0; i < courseCount; i++) {
                if (courses[i].equalsIgnoreCase(c)) {
                    index = i;
                    break;
                }
            }
            if (index == -1) {
                index = courseCount;
                courses[index] = c;
                courseCount++;
            }
            stats[index][0]++;
            int year = s.getYearOfStudy();
            if (year >= 1 && year <= 4) {
                stats[index][year]++;
            } else {
                stats[index][5]++;
            }
        }
        ReportingUtility.bubbleSort(courses, stats, courseCount);
        System.out.println("\nCourse Distribution");
        System.out.println("-".repeat(70));
        System.out.printf("  %-25s | %-5s | %-3s | %-3s | %-3s | %-3s | %-3s%n",
                "Course", "Total", "Y1", "Y2", "Y3", "Y4", "N/A");
        System.out.println("-".repeat(70));
        for (int i = 0; i < courseCount; i++) {
            System.out.printf("  %-25s | %-5d | %-3d | %-3d | %-3d | %-3d | %-3d%n",
                    courses[i], stats[i][0], stats[i][1], stats[i][2],
                    stats[i][3], stats[i][4], stats[i][5]);
        }
        System.out.println("-".repeat(70));
        System.out.println("\nYear of Study Distribution");
        System.out.println("-".repeat(70));
        int[] yearCounts = new int[6];
        for (Student s : students) {
            int y = s.getYearOfStudy();
            if (y >= 1 && y <= 4)
                yearCounts[y]++;
            else
                yearCounts[5]++;
        }
        for (int yr = 1; yr <= 5; yr++) {
            String label = (yr <= 4) ? "Year " + yr : "Other/NA";
            System.out.printf("  %-9s | ", label);
            for (int i = 0; i < yearCounts[yr]; i++)
                System.out.print("*");
            System.out.println(" (" + yearCounts[yr] + ")");
        }
        System.out.println("-".repeat(70));
        System.out.println("  Total Students: " + students.length);

        System.out.println("\n" + "*".repeat(70));
        System.out.printf("%35s%n", "End of Report");
        System.out.println("=".repeat(70));
        DisplayUtility.pressEnterToContinue();
    }

    public void generateStaffReport() {
        Staff[] staffArr = controller.getAllStaff();
        System.out.println("\n" + "=".repeat(60));
        System.out.printf("%33s%n", "Staff Statistic Report");
        System.out.println("=".repeat(60));
        if (staffArr.length == 0) {
            System.out.println("  No staff registered in the system.");
            DisplayUtility.pressEnterToContinue();
            return;
        }
        String[] depts = new String[staffArr.length];
        int[] deptCounts = new int[staffArr.length];
        int deptCount = 0;
        for (Staff s : staffArr) {
            String d = s.getDepartment();
            int index = -1;
            for (int i = 0; i < deptCount; i++) {
                if (depts[i].equalsIgnoreCase(d)) {
                    index = i;
                    break;
                }
            }
            if (index == -1) {
                index = deptCount;
                depts[index] = d;
                deptCount++;
            }
            deptCounts[index]++;
        }
        ReportingUtility.bubbleSort(depts, deptCounts, deptCount);
        System.out.println("\nDepartment Distribution");
        System.out.println("-".repeat(60));
        System.out.printf("  %-25s | %-8s%n", "Department", "Count");
        System.out.println("-".repeat(60));
        for (int i = 0; i < deptCount; i++) {
            System.out.printf("  %-25s | %-8d%n", depts[i], deptCounts[i]);
        }
        System.out.println("-".repeat(60));
        System.out.println("  Total Staff: " + staffArr.length);
        System.out.println("\n" + "*".repeat(60));
        System.out.printf("%33s%n", "End of Report");
        System.out.println("=".repeat(60));
        DisplayUtility.pressEnterToContinue();
    }
}