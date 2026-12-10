import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/watershed_db";
    private static final String USER = "root";
    private static final String PASSWORD = "passwordddd";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void main(String[] args) {
        try (Connection conn = getConnection()) {
            if (conn != null) {
                System.out.println("connection success! java <--> watershed_db");
            }
        } catch (SQLException e) {
            System.out.println("connection to database failed : " + e.getMessage());
        }
    }
}
