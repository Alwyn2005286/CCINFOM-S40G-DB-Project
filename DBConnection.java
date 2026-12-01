import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/g11_gunpermit";
    private static final String USER = "root";
    private static final String PASSWORD = "p@ssword"; //Input your password here if you have one 

    public static Connection getConnection() throws SQLException{
        try {
            System.out.println("Database successfully connected.");
            return DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (SQLException e) {
            System.out.println("Failed to connect to database");
            e.printStackTrace();
            return null;
        }
    }
}