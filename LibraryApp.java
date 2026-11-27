import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Scanner;

public class LibraryApp {
    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        int choice = -1;
        do {
            System.out.println();
            System.out.println("Enter 1 Add Book");
            System.out.println("Enter 2 View Books");
            System.out.println("Enter 3 Add Member");
            System.out.println("Enter 4 Issue Book");
            System.out.println("Enter 5 Return Book");
            System.out.println("Enter 0 Exit");
            System.out.print("Choice: ");

            try {
                choice = Integer.parseInt(sc.nextLine().trim());
                switch (choice) {
                    case 1:
                        addBook();
                        break;
                    case 2:
                        viewBooks();
                        break;
                    case 3:
                        addMember();
                        break;
                    case 4:
                        issueBook();
                        break;
                    case 5:
                        returnBook();
                        break;
                    case 0:
                        System.out.println("Thank You");
                        break;
                    default:
                        System.out.println("Invalid choice");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
                choice = -1;
            }
        } while (choice != 0);
    }

    static void addBook() throws SQLException {
        System.out.print("Book Name: ");
        String title = sc.nextLine();
        System.out.print("Author: ");
        String author = sc.nextLine();

        String sql = "INSERT INTO books (title, author) VALUES (?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.executeUpdate();
            System.out.println("Book Added");
        }
    }

    static void viewBooks() throws SQLException {
        String sql = "SELECT book_id, title, author, available FROM books";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                System.out.println(rs.getInt("book_id") + "  || " + rs.getString("title")
                        + " || " + rs.getString("author") + " || "
                        + (rs.getBoolean("available") ? "Available" : "Issued"));
            }
        }
    }

    static void addMember() throws SQLException {
        System.out.print("Name: ");
        String name = sc.nextLine();
        System.out.print("Phone: ");
        String phone = sc.nextLine();

        String sql = "INSERT INTO members (name, phone) VALUES (?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.executeUpdate();
            System.out.println("Member Added");
        }
    }

    static void issueBook() throws SQLException {
        System.out.print("Book ID: ");
        int bookId = Integer.parseInt(sc.nextLine().trim());
        System.out.print("Member ID: ");
        int memberId = Integer.parseInt(sc.nextLine().trim());

        try (Connection con = DBConnection.getConnection();
             PreparedStatement check = con.prepareStatement(
                     "SELECT available FROM books WHERE book_id = ?")) {
            check.setInt(1, bookId);
            try (ResultSet rs = check.executeQuery()) {
                if (!rs.next() || !rs.getBoolean("Available")) {
                    System.out.println("Book not Available");
                    return;
                }
            }

            LocalDate issueDate = LocalDate.now();
            LocalDate dueDate = issueDate.plusDays(5);

            try (PreparedStatement ins = con.prepareStatement(
                    "INSERT INTO issues (book_id, member_id, issue_date, due_date) VALUES (?, ?, ?, ?)");
                 PreparedStatement upd = con.prepareStatement(
                    "UPDATE books SET available = FALSE WHERE book_id = ?")) {
                ins.setInt(1, bookId);
                ins.setInt(2, memberId);
                ins.setDate(3, Date.valueOf(issueDate));
                ins.setDate(4, Date.valueOf(dueDate));
                ins.executeUpdate();

                upd.setInt(1, bookId);
                upd.executeUpdate();
            }
            System.out.println("Book Issued Due date: " + dueDate);
        }
    }

    static void returnBook() throws SQLException {
        System.out.print("Book ID: ");
        int bookId = Integer.parseInt(sc.nextLine().trim());

        try (Connection con = DBConnection.getConnection();
             PreparedStatement find = con.prepareStatement(
                     "SELECT issue_id, due_date FROM issues WHERE book_id = ? AND return_date IS NULL")) {
            find.setInt(1, bookId);
            try (ResultSet rs = find.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("No active issue for this book.");
                    return;
                }
                int issueId = rs.getInt("issue_id");
                LocalDate dueDate = rs.getDate("due_date").toLocalDate();
                LocalDate today = LocalDate.now();

                long lateDays = ChronoUnit.DAYS.between(dueDate, today);
                if (lateDays < 0) {
                    lateDays = 0;
                }
                double fine = lateDays * 10.0;

                try (PreparedStatement upIssue = con.prepareStatement(
                        "UPDATE issues SET return_date = ?, fine = ? WHERE issue_id = ?");
                     PreparedStatement upBook = con.prepareStatement(
                        "UPDATE books SET available = TRUE WHERE book_id = ?")) {
                    upIssue.setDate(1, Date.valueOf(today));
                    upIssue.setDouble(2, fine);
                    upIssue.setInt(3, issueId);
                    upIssue.executeUpdate();

                    upBook.setInt(1, bookId);
                    upBook.executeUpdate();
                }
                System.out.println("Returned Late Days: " + lateDays + " || Fine: Rs." + fine + "||");
            }
        }
    }
}
