===========================================
TARUMT Library Management System
===========================================

Project By: 
- Joshua Lau Hao Jie
- Ng Chi Hao
- Tan Chun Jie
- Tan Zheng Yang

===========================================
TECHNICAL HIGHLIGHTS & CORE DATA STRUCTURES
===========================================
This project heavily emphasizes core Data Structures and Algorithms (DSA). The entire core logic is built from scratch utilizing:
- Custom LinkedList: Used for dynamic memory allocation and linear data relationships.
- HashMap: Engineered for highly efficient O(1) average time complexity in data retrieval, searching, and indexing.

===========================================
HOW TO RUN THE APPLICATION
===========================================

Method 1: Using NetBeans IDE (Recommended)
-------------------------------------------
1. Launch Apache NetBeans IDE.
2. Go to "File" > "Open Project...".
3. Navigate to and select this root folder:
   JoshuaLauHauJie_NgChiHao_TanChunJie_TanZhengYang_LibrarySystem
4. Right-click on the project in the Projects window and select "Run" (or simply press F6).
5. The application will start and the menu will appear in the output console window.

Method 2: Using Command Prompt / Terminal (Pre-built JAR)
-------------------------------------------
Prerequisite: Java must be installed and added to your system PATH.
1. Open your Command Prompt (Windows) or Terminal (macOS/Linux).
2. Change directory (cd) into the root folder of this project:
   cd "path\to\JoshuaLauHauJie_NgChiHao_TanChunJie_TanZhengYang_LibrarySystem"
3. Execute the pre-built JAR file included in the dist folder by running:
   java -jar dist\LibrarySystem.jar

Method 3: Compiling and Running Manually (Command Prompt / PowerShell)
-------------------------------------------
If you prefer to compile the source code straight from the src directory:
1. Open your Command Prompt or PowerShell.
2. Change directory into the src folder:
   cd "path\to\JoshuaLauHauJie_NgChiHao_TanChunJie_TanZhengYang_LibrarySystem\src"
3. Compile all the java files:
   javac Main.java
   (Note: depending on the environment, you might need to compile all files if not using an IDE, e.g., javac -d . $(find . -name "*.java"))
4. Run the main class:
   java Main
* Warning: Running directly from the `src` folder may cause the application to create new `.dat` files in `src` rather than reading the existing ones from the root directory. It is highly recommended to use Method 1 or Method 2.

===========================================
DATA FILES & PERSISTENCE
===========================================
The application stores its data in the following relative flat files (.dat):
- student.dat          (Stores all student profiles)
- staff.dat            (Stores all staff profiles)
- librarian.dat        (Stores all librarian and super librarian profiles)
- borrowing.dat        (Stores all book borrowing records)
- books_resource.dat   (Stores all library book inventory)
- fines.dat            (Stores all outstanding fines)
- payments.dat         (Stores payment history)

The system is designed to read these files from the current working directory. Please ensure you are running the application from the root project folder so that the system detects the existing datasets. If deleted, the system will auto-generate default dummy data upon the next startup.

===========================================
DEFAULT LOGIN CREDENTIALS
===========================================
You can try logging in with the following default IDs:

Students:
- 2200001
- 2200002

Staff:
- S001
- S002

Librarian:
- L01 (Super Librarian - Full Access)
- L02 (Normal Librarian)
