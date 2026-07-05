import boundary.BookResourceUI;
import boundary.BorrowBookUI;
import boundary.DeleteRecordUI;
import boundary.LibrarianUI;
import boundary.PaymentUI;
import boundary.ReturnBookUI;
import boundary.SearchBorrowUI;
import boundary.ReportUI;

import controller.BookResourceController;
import controller.BorrowingController;
import controller.UserController;
import entity.User;
import utility.QueryUtility;

/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Main entry point for the Library Management System.
 */

public class Main {

    private UserController userCtrl;
    private BorrowingController borrowCtrl;
    private BookResourceController bookCtrl;
    private controller.PaymentController paymentCtrl;

    private User currentUser;

    public Main() {
        userCtrl = new UserController();
        borrowCtrl = new BorrowingController();
        bookCtrl = new BookResourceController();
        paymentCtrl = new controller.PaymentController();
        userCtrl.setBorrowingController(borrowCtrl);
        userCtrl.setPaymentController(paymentCtrl);
    }

    public void start() {
        int choice = -1;
        while (choice != 0) {
            System.out.println("\n===========================================");
            System.out.println("            TARUMT Library System            ");
            System.out.println("===========================================");
            System.out.println("1. Login");
            System.out.println("0. Exit");
            System.out.print("Enter choice: ");
            try {
                choice = Integer.parseInt(QueryUtility.scanner.nextLine());
                switch (choice) {
                    case 1:
                        loginFlow();
                        break;
                    case 0:
                        System.out.println("Thank you for using our system...");
                        break;
                    default:
                        QueryUtility.printError("Invalid input. Please enter 0 or 1.");
                }
            } catch (Exception e) {
                QueryUtility.printError("Invalid input. Please enter 0 or 1.");
            }
        }
    }

    private void loginFlow() {
        String userId = QueryUtility.promptNonEmpty("Enter User ID: ");
        currentUser = userCtrl.login(userId);
        if (currentUser == null) {
            QueryUtility.printError(userCtrl.getLastError());
            return;
        }
        System.out.println("\n  Welcome, " + currentUser.getName());
        switch (currentUser.getRole()) {
            case "Student":
            case "Staff":
                normalUserMenu();
                break;
            case "Librarian":
                librarianMenu();
                break;
        }
        userCtrl.logout();
        currentUser = null;
        System.out.println("  Logged out successfully.");
    }

    private void normalUserMenu() {
        boundary.NormalUserUI ui = new boundary.NormalUserUI(userCtrl, paymentCtrl, borrowCtrl, bookCtrl);
        SearchBorrowUI searchUi = new SearchBorrowUI(borrowCtrl, bookCtrl, currentUser.getId());
        int choice = -1;
        while (choice != 0) {
            System.out.println("\n--- Normal User Menu ---");
            System.out.println("1. View Profile");
            System.out.println("2. Search & Borrow Books");
            System.out.println("3. View My Outstanding Fines");
            System.out.println("4. View My Payment History");
            System.out.println("0. Logout");
            System.out.print("Enter Choice: ");
            try {
                choice = Integer.parseInt(QueryUtility.scanner.nextLine());
                switch (choice) {
                    case 1:
                        ui.viewProfile();
                        break;
                    case 2:
                        searchUi.startSearch();
                        break;
                    case 3:
                        ui.viewMyFines();
                        break;
                    case 4:
                        ui.viewMyPaymentHistory();
                        break;
                    case 0:
                        break;
                    default:
                        QueryUtility.printError("Invalid input. Please enter 0 to 4.");
                }
            } catch (Exception e) {
                QueryUtility.printError("Invalid input. Please enter 0 to 4.");
            }
        }
    }

    private void librarianMenu() {
        int choice = -1;
        LibrarianUI libUi = new LibrarianUI(userCtrl, borrowCtrl, paymentCtrl);
        while (choice != 0) {
            System.out.println("\n=========================================");
            System.out.println("          Librarian Main Menu                ");
            System.out.println("=========================================");
            System.out.println("1. User Management");
            System.out.println("2. Book Resources Management");
            System.out.println("3. Borrow & Return Management");
            System.out.println("4. Fine/Payment Management");
            System.out.println("5. My Profile");
            System.out.println("0. Logout");
            System.out.print("Enter Choice: ");
            try {
                choice = Integer.parseInt(QueryUtility.scanner.nextLine());
                switch (choice) {
                    case 1:
                        librarianUserMenu(libUi);
                        break;
                    case 2:
                        librarianBookMenu();
                        break;
                    case 3:
                        librarianBorrowingMenu();
                        break;
                    case 4:
                        librarianPaymentMenu();
                        break;
                    case 5:
                        libUi.viewMyProfile();
                        break;
                    case 0:
                        break;
                    default:
                        QueryUtility.printError("Invalid input. Please enter 0 to 5.");
                }
            } catch (Exception e) {
                QueryUtility.printError("Invalid input. Please enter 0 to 5.");
            }
        }
    }

    private void librarianUserMenu(LibrarianUI ui) {
        boolean isSuper = userCtrl.isCurrentUserSuperLibrarian();
        int choice = -1;
        while (choice != 0) {
            System.out.println("\n--- User Management ---");
            System.out.println("1. Add User");
            System.out.println("2. View All User");
            System.out.println("3. Search User");
            System.out.println("4. Update User");
            System.out.println("5. Delete User");
            System.out.println("6. Generate Report");
            System.out.println("0. Back");
            System.out.print("Enter choice: ");
            try {
                choice = Integer.parseInt(QueryUtility.scanner.nextLine());
                switch (choice) {
                    case 1:
                        addUserSubMenu(ui, isSuper);
                        break;
                    case 2:
                        viewUserSubMenu(ui, isSuper);
                        break;
                    case 3:
                        searchUserSubMenu(ui, isSuper);
                        break;
                    case 4:
                        updateUserSubMenu(ui, isSuper);
                        break;
                    case 5:
                        deleteUserSubMenu(ui, isSuper);
                        break;
                    case 6:
                        reportUserSubMenu(ui);
                        break;
                    case 0:
                        break;
                    default:
                        QueryUtility.printError("Invalid input. Please enter 0 to 6.");
                }
            } catch (Exception e) {
                QueryUtility.printError("Invalid input. Please enter 0 to 6.");
            }
        }
    }

    private void addUserSubMenu(LibrarianUI ui, boolean isSuper) {
        int c = -1;
        while (c != 0) {
            System.out.println("\n--- Add User ---");
            System.out.println("1. Add Student");
            System.out.println("2. Add Staff");
            if (isSuper) System.out.println("3. Add Librarian");
            System.out.println("0. Back");
            c = parseChoice();
            if (c == 1) ui.addStudent();
            else if (c == 2) ui.addStaff();
            else if (c == 3 && isSuper) ui.addLibrarian();
        }
    }

    private void viewUserSubMenu(LibrarianUI ui, boolean isSuper) {
        int c = -1;
        while (c != 0) {
            System.out.println("\n--- View User ---");
            System.out.println("1. View All Students");
            System.out.println("2. View All Staff");
            if (isSuper)
            System.out.println("3. View All Librarians");
            System.out.println("0. Back");
            c = parseChoice();
            if (c == 1)
                ui.viewAllStudents();
            else if (c == 2)
                ui.viewAllStaff();
            else if (c == 3 && isSuper)
                ui.viewAllLibrarians();
        }
    }

    private void searchUserSubMenu(LibrarianUI ui, boolean isSuper) {
        int c = -1;
        while (c != 0) {
            System.out.println("\n--- Search User ---");
            System.out.println("1. Search Student");
            System.out.println("2. Search Staff");
            if (isSuper)
            System.out.println("3. Search Librarian");
            System.out.println("0. Back");
            c = parseChoice();
            if (c == 1)
                ui.searchStudent();
            else if (c == 2)
                ui.searchStaff();
            else if (c == 3 && isSuper)
                ui.searchLibrarian();
        }
    }

    private void updateUserSubMenu(LibrarianUI ui, boolean isSuper) {
        int c = -1;
        while (c != 0) {
            System.out.println("\n--- Update User ---");
            System.out.println("1. Update Student");
            System.out.println("2. Update Staff");
            if (isSuper)
            System.out.println("3. Update Librarian");
            System.out.println("0. Back");
            c = parseChoice();
            if (c == 1)
                ui.updateStudent();
            else if (c == 2)
                ui.updateStaff();
            else if (c == 3 && isSuper)
                ui.updateLibrarian();
        }
    }

    private void deleteUserSubMenu(LibrarianUI ui, boolean isSuper) {
        int c = -1;
        while (c != 0) {
            System.out.println("\n--- Delete User ---");
            System.out.println("1. Delete Student");
            System.out.println("2. Delete Staff");
            if (isSuper)
            System.out.println("3. Delete Librarian");
            System.out.println("0. Back");
            c = parseChoice();
            if (c == 1)
                ui.deleteStudent();
            else if (c == 2)
                ui.deleteStaff();
            else if (c == 3 && isSuper)
                ui.deleteLibrarian();
        }
    }

    private void reportUserSubMenu(LibrarianUI ui) {
        int c = -1;
        while (c != 0) {
            System.out.println("\n--- Generate Report ---");
            System.out.println("1. Student Statistics Report");
            System.out.println("2. Staff Statistics Report");
            System.out.println("0. Back");
            c = parseChoice();
            if (c == 1)
                ui.generateStudentReport();
            else if (c == 2)
                ui.generateStaffReport();
        }
    }

    private int parseChoice() {
        System.out.print("Enter Choice: ");
        try {
            return Integer.parseInt(QueryUtility.scanner.nextLine());
        } catch (Exception e) {
            QueryUtility.printError("Invalid input. Please enter a valid number.");
            return -1;
        }
    }

    private void librarianBookMenu() {
        BookResourceUI ui = new BookResourceUI();
        int choice = -1;
        while (choice != 0) {
            System.out.println("\n--- Book Management ---");
            System.out.println("1. View Full Book Catalog");
            System.out.println("2. Search Book by ID");
            System.out.println("3. Add New Book");
            System.out.println("4. Edit Book Details");
            System.out.println("5. Delete Book");
            System.out.println("6. View Books by Genre");
            System.out.println("7. View Books by Author");
            System.out.println("8. Low-Stock Alert");
            System.out.println("9. Inventory Summary Report");
            System.out.println("0. Back");
            System.out.print("Enter choice: ");

            try {
                choice = Integer.parseInt(QueryUtility.scanner.nextLine());
                switch (choice) {
                    case 1:
                        ui.viewCatalog();
                        break;
                    case 2:
                        ui.searchBook();
                        break;
                    case 3:
                        ui.addBook();
                        break;
                    case 4:
                        ui.editBook();
                        break;
                    case 5:
                        ui.deleteBook();
                        break;
                    case 6:
                        ui.viewByGenre();
                        break;
                    case 7:
                        ui.viewByAuthor();
                        break;
                    case 8:
                        ui.viewLowStockAlert();
                        break;
                    case 9:
                        ui.viewInventorySummary();
                        break;
                    case 0:
                        break;
                    default:
                        QueryUtility.printError("Invalid choice.");
                }
            } catch (Exception e) {
                QueryUtility.printError("Please enter a valid number.");
            }
        }
    }

    private void librarianBorrowingMenu() {
        BorrowBookUI borrowUi = new BorrowBookUI(borrowCtrl);
        ReturnBookUI returnUi = new ReturnBookUI(borrowCtrl);
        DeleteRecordUI delUi = new DeleteRecordUI(borrowCtrl);

        ReportUI reportUi = new ReportUI(borrowCtrl, bookCtrl);

        int choice = -1;
        while (choice != 0) {
            System.out.println("\n--- Borrow & Return Menu ---");
            System.out.println("1. Borrow Book (Desk Override)");
            System.out.println("2. Return Book");
            System.out.println("3. Renew Book Due Date");
            System.out.println("4. Delete Borrowing Record");
            System.out.println("5. View Active Borrowing Report");
            System.out.println("6. View Overdue Books Report");
            System.out.println("7. View All Borrowing History");
            System.out.println("8. View Popular Books (Top 5)");
            System.out.println("0. Back");
            System.out.print("Enter choice: ");

            try {
                choice = Integer.parseInt(QueryUtility.scanner.nextLine());
                switch (choice) {
                    case 1:
                        borrowUi.borrowBook(null, currentUser.getId());
                        break;
                    case 2:
                        returnUi.returnBook(currentUser.getId());
                        break;
                    case 3:
                        returnUi.renewBook();
                        break;
                    case 4:
                        delUi.deleteRecord();
                        break;
                    case 5:
                        reportUi.viewActiveBorrowings();
                        break;
                    case 6:
                        reportUi.viewOverdueReport();
                        break;
                    case 7:
                        reportUi.viewAllHistory();
                        break;
                    case 8:
                        reportUi.viewPopularBooks();
                        break;
                    case 0:
                        break;
                    default:
                        QueryUtility.printError("Invalid choice.");
                }
            } catch (Exception e) {
                QueryUtility.printError("Please enter a valid number.");
            }
        }
    }

    private void librarianPaymentMenu() {
        PaymentUI ui = new PaymentUI(currentUser.getId());

        int choice = -1;
        while (choice != 0) {
            System.out.println("\n--- Fine & Payment Menu ---");
            System.out.println("1. Process Fine Payment");
            System.out.println("2. Issue Fine (Lost/Damaged)");
            System.out.println("3. Waive Fine");
            System.out.println("4. View All Outstanding Fines");
            System.out.println("5. View User Payment History");
            System.out.println("6. Generate Collection Report");
            System.out.println("7. View Top Fined Users");
            System.out.println("0. Back");
            System.out.print("Enter choice: ");

            try {
                choice = Integer.parseInt(QueryUtility.scanner.nextLine());
                switch (choice) {
                    case 1:
                        ui.processPayment(null);
                        break;
                    case 2:
                        ui.issueFine();
                        break;
                    case 3:
                        ui.waiveFine();
                        break;
                    case 4:
                        ui.viewOutstandingFines();
                        break;
                    case 5:
                        ui.viewPaymentHistory();
                        break;
                    case 6:
                        ui.generateReports();
                        break;
                    case 7:
                        ui.viewHighestFines();
                        break;
                    case 0:
                        break;
                    default:
                        QueryUtility.printError("Invalid choice.");
                }
            } catch (Exception e) {
                QueryUtility.printError("Please enter a valid number.");
            }
        }
    }

    public static void main(String[] args) {
        new Main().start();
    }
}
