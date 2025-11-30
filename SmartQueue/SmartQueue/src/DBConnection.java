import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    // 🔁 CHANGE these according to your installation
    private static final String URL = "jdbc:mysql://localhost:3306/smart_queue_db";
    private static final String USER = "root";
    private static final String PASSWORD = "nithidd30"; // change if needed

    public static Connection getConnection() throws SQLException {
        // For older drivers you can also do:
        // Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
