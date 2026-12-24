# TAR UMT Library Management System

A console library system in Java, written by a team of four for a Data Structures and Algorithms assignment. Records are stored in collections we wrote ourselves instead of Java's built-in maps.

## What it does

- Students and staff search, borrow, book and return items, and pay fines
- Librarians manage books, users, loans, fines and reports
- Data is saved to text files, so it is still there after a restart

## My part

The team is Joshua Lau Hao Jie, Ng Chi Hao, Tan Chun Jie and Tan Zheng Yang. I built **borrowing and booking**: checkout, returns, loan search, due dates, and the link to fine calculation. The main files are `BorrowingController`, `BorrowingDAO`, `Loan`, `BorrowBookUI`, `ReturnBookUI` and `SearchBorrowUI`.

## Data structures

All in `src/adt/`:

| Class | Role |
|---|---|
| `HashMap` | Finds a record by key in O(1) on average, using chained buckets |
| `LinkedList`, `Node` | Doubly linked list that remembers insertion order and removes a known node in O(1) |
| `LinkedHashMap` | Combines the two. The data and controller classes use this one. |
| `ADTInterface` | The operations `LinkedHashMap` provides |

## Run it

Needs JDK 17 or newer. Run it from the project folder, because the data files are read from the current directory.

```bash
git clone https://github.com/chunjie0213-ai/TARUMT-Library-System.git
cd TARUMT-Library-System
mkdir -p build/classes
javac -d build/classes $(find src -name "*.java")
java -cp build/classes Main
```

To use NetBeans, open the folder as a project and press F6. The NetBeans settings target JDK 23, so lower the source level in the project properties if yours is older.

### Sample logins

These IDs are in the included data files:

| Role | ID |
|---|---|
| Student | `2452631` |
| Staff | `S842` |
| Librarian | `L01` (super), `L02` (normal) |

If a user file is missing, the program creates default accounts (`2200001`, `S001`, `L01`) instead.

## Structure

```text
src/
├── Main.java
├── adt/          our collections
├── entity/       books, loans, fines, payments, users
├── dao/          reading and writing the .dat files
├── controller/   rules for books, borrowing, payments, users
├── boundary/     console screens
└── utility/      input, display, reports, dates
```

## Limits

Login uses an ID with no password, files are not encrypted, and only one person can use it at a time. The payment screens are a simulation: do not type real card or bank details. The people in the data files are made up.
