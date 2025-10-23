import java.sql.*;
import java.util.Scanner;
import java.util.Properties;
import java.io.FileInputStream;

/**
 * Simple Library Management (console) that uses JDBC (MySQL-ready).
 * Adjust database.properties to point to your MySQL server and provide connector at runtime.
 *
 * NOTE: This is a minimal example for portfolio purposes. For production:
 * - Use connection pooling
 * - Use prepared statements everywhere (already used here)
 * - Add input validation and exception handling/logging framework
 */
public class LibraryManagement {
    private static final String PROPS_FILE = "database.properties";

    public static void main(String[] args) {
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(PROPS_FILE)) {
            props.load(in);
        } catch (Exception e) {
            System.err.println("Failed to load " + PROPS_FILE + ". Make sure it exists and contains DB connection info.");
            e.printStackTrace();
            return;
        }

        String url = props.getProperty("jdbc.url");
        String user = props.getProperty("jdbc.user");
        String pass = props.getProperty("jdbc.password");

        try (Connection conn = DriverManager.getConnection(url, user, pass)) {
            ensureSchema(conn);
            runConsole(conn);
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void ensureSchema(Connection conn) throws SQLException {
        String createBooks = """CREATE TABLE IF NOT EXISTS books (
  id INT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(255) NOT NULL,
  author VARCHAR(255),
  copies INT DEFAULT 1
) ENGINE=InnoDB;
""";
        String createMembers = """CREATE TABLE IF NOT EXISTS members (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  email VARCHAR(255)
) ENGINE=InnoDB;
""";
        String createIssued = """CREATE TABLE IF NOT EXISTS issued (
  id INT AUTO_INCREMENT PRIMARY KEY,
  book_id INT,
  member_id INT,
  issued_on DATE,
  returned_on DATE,
  FOREIGN KEY (book_id) REFERENCES books(id),
  FOREIGN KEY (member_id) REFERENCES members(id)
) ENGINE=InnoDB;
""";
        try (Statement st = conn.createStatement()) {
            st.execute(createBooks);
            st.execute(createMembers);
            st.execute(createIssued);
        }
    }

    private static void runConsole(Connection conn) throws SQLException {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.println("--- Library Menu ---");
            System.out.println("1. Add Book"); 
            System.out.println("2. Add Member");
            System.out.println("3. Issue Book");
            System.out.println("4. Return Book");
            System.out.println("5. List Books");
            System.out.println("6. Exit");
            System.out.print("Choose: ");
            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1": addBook(conn, sc); break;
                case "2": addMember(conn, sc); break;
                case "3": issueBook(conn, sc); break;
                case "4": returnBook(conn, sc); break;
                case "5": listBooks(conn); break;
                case "6": System.out.println("Bye"); return;
                default: System.out.println("Invalid choice");
            }
        }
    }

    private static void addBook(Connection conn, Scanner sc) throws SQLException {
        System.out.print("Title: "); String title = sc.nextLine();
        System.out.print("Author: "); String author = sc.nextLine();
        System.out.print("Copies: "); int copies = Integer.parseInt(sc.nextLine());
        String sql = "INSERT INTO books (title, author, copies) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setInt(3, copies);
            ps.executeUpdate();
            System.out.println("Book added.");
        }
    }

    private static void addMember(Connection conn, Scanner sc) throws SQLException {
        System.out.print("Name: "); String name = sc.nextLine();
        System.out.print("Email: "); String email = sc.nextLine();
        String sql = "INSERT INTO members (name, email) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.executeUpdate();
            System.out.println("Member added.");
        }
    }

    private static void issueBook(Connection conn, Scanner sc) throws SQLException {
        System.out.print("Book ID: "); int bookId = Integer.parseInt(sc.nextLine());
        System.out.print("Member ID: "); int memberId = Integer.parseInt(sc.nextLine());
        String check = "SELECT copies FROM books WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(check)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) { System.out.println("Book not found"); return; }
                int copies = rs.getInt(1);
                if (copies <= 0) { System.out.println("No copies available"); return; }
            }
        }
        String issueSql = "INSERT INTO issued (book_id, member_id, issued_on) VALUES (?, ?, CURDATE())";
        try (PreparedStatement ps = conn.prepareStatement(issueSql)) {
            ps.setInt(1, bookId);
            ps.setInt(2, memberId);
            ps.executeUpdate();
        }
        String upd = "UPDATE books SET copies = copies - 1 WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(upd)) {
            ps.setInt(1, bookId);
            ps.executeUpdate();
        }
        System.out.println("Book issued.");
    }

    private static void returnBook(Connection conn, Scanner sc) throws SQLException {
        System.out.print("Issue ID: "); int issueId = Integer.parseInt(sc.nextLine());
        String find = "SELECT book_id FROM issued WHERE id = ? AND returned_on IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(find)) {
            ps.setInt(1, issueId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) { System.out.println("Active issue not found"); return; }
                int bookId = rs.getInt(1);
                String updIssue = "UPDATE issued SET returned_on = CURDATE() WHERE id = ?";
                try (PreparedStatement ps2 = conn.prepareStatement(updIssue)) {
                    ps2.setInt(1, issueId);
                    ps2.executeUpdate();
                }
                String updBook = "UPDATE books SET copies = copies + 1 WHERE id = ?";
                try (PreparedStatement ps3 = conn.prepareStatement(updBook)) {
                    ps3.setInt(1, bookId);
                    ps3.executeUpdate();
                }
                System.out.println("Book returned.");
            }
        }
    }

    private static void listBooks(Connection conn) throws SQLException {
        String sql = "SELECT id, title, author, copies FROM books";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            System.out.println("ID | Title | Author | Copies");
            while (rs.next()) {
                System.out.printf("%d | %s | %s | %d%n", rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4));
            }
        }
    }
}
