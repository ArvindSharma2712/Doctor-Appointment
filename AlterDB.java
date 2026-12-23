import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class AlterDB {
    public static void main(String[] args) throws Exception {
        Class.forName("org.h2.Driver");
        Connection conn = DriverManager.getConnection("jdbc:h2:~/prescripto_db;MODE=MySQL", "sa", "");
        Statement stmt = conn.createStatement();
        try {
            stmt.execute("ALTER TABLE doctors ADD COLUMN email VARCHAR(100) DEFAULT 'doctor@prescripto.com'");
            System.out.println("Added email column.");
        } catch(Exception e) {
            System.out.println("Email column already exists or error: " + e.getMessage());
        }
        try {
            stmt.execute("ALTER TABLE doctors ADD COLUMN password VARCHAR(255) DEFAULT 'password123'");
            System.out.println("Added password column.");
        } catch(Exception e) {
            System.out.println("Password column already exists or error: " + e.getMessage());
        }
        conn.close();
        System.out.println("Database alteration complete.");
    }
}
