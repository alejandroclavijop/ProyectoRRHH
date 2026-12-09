import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionBD {
    private static final String URL = "jdbc:mysql://localhost:3306/recursos_humanos";
    private static final String USER = "root";
    private static final String PASSWORD = "+K0d1t4+";

    public static Connection conectar() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void main(String[] args) {
        try (Connection conn = conectar()) {
            System.out.println("¡Conexión exitosa a recursos_humanos en el puerto 3306!");
        } catch (SQLException e) {
            System.out.println("Error de conexión: " + e.getMessage());
        }
    }
}