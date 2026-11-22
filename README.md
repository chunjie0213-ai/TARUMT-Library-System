# TAR UMT Library Management System

Console-based library management system written in Java for a Data Structures and Algorithms (DSA) team project at TAR UMT. Instead of using Java's standard `java.util` collection implementations for core storage, the application runs on custom-built Abstract Data Types (ADTs) backed by flat-file persistence.

## Team and my contribution

Developed by a 4-member team: Joshua Lau Hao Jie, Ng Chi Hao, **Tan Chun Jie**, and Tan Zheng Yang.

My primary ownership was the **Borrowing and Booking module** (`BorrowBookUI`, `ReturnBookUI`, `SearchBorrowUI`, `BorrowingController`, `BorrowingDAO`, `Loan`), covering book checkout, return processing, loan search, due-date tracking, and integration with the fine calculation flow.

## Core data structures

All core domain records are stored and indexed using custom ADT implementations under `src/adt/`:

- `ADTInterface.java`: shared collection contract
- `LinkedList.java` and `Node.java`: doubly/singly linked list structures for sequential records and dynamic insertions
- `HashMap.java` and `LinkedHashMap.java`: custom hash tables for average O(1) lookup by user ID, book ID, and loan ID

## Architecture

```text
src/
├── Main.java                 Entry point and role routing
├── adt/                      Custom LinkedList, HashMap, LinkedHashMap, Node
├── entity/                   BookResource, Loan, Fine, Payment, User, Student, Staff, Librarian
├── dao/                      Flat-file persistence (*.dat) for each domain entity
├── controller/               BookResourceController, BorrowingController, PaymentController, UserController
├── boundary/                 Console UI screens per role and workflow
└── utility/                  Display, query, reporting, time, and UUID helpers
```

## Running the application

Requires JDK 17 or newer. Run commands from the repository root so the program reads the `.dat` files in the project root directory.

### Command line

```bash
git clone https://github.com/chunjie0213-ai/TARUMT-Library-System.git
cd TARUMT-Library-System
mkdir -p build/classes
javac -d build/classes $(find src -name "*.java")
java -cp build/classes Main
```

### NetBeans IDE

1. Open Apache NetBeans IDE and choose **File > Open Project**.
2. Select the cloned `TARUMT-Library-System` folder.
3. Press **F6** (or right-click the project and choose **Run**).

## Persistence files

Data is persisted in root-level `.dat` files: `student.dat`, `staff.dat`, `librarian.dat`, `books_resource.dat`, `borrowing.dat`, `fines.dat`, and `payments.dat`. If deleted, the application generates default seed records on startup.

## Default demo accounts

- **Students:** `2200001`, `2200002`
- **Staff:** `S001`, `S002`
- **Librarians:** `L01` (Super Librarian), `L02` (Librarian)
