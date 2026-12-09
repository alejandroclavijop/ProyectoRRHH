import java.io.*;
import java.net.*;
import java.sql.*;

public class ServidorRRHH {
    private static final int PUERTO = 5000;

    public static void main(String[] args) {
        System.out.println("Servidor RRHH iniciado en el puerto " + PUERTO + ". Esperando clientes...");

        try (ServerSocket serverSocket = new ServerSocket(PUERTO)) {
            while (true) {
                Socket cliente = serverSocket.accept();
                System.out.println("Cliente conectado desde: " + cliente.getInetAddress().getHostAddress());
                atenderCliente(cliente);
            }
        } catch (IOException e) {
            System.out.println("Error en el servidor: " + e.getMessage());
        }
    }

    private static void atenderCliente(Socket socket) {
        try (
            BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter salida = new PrintWriter(socket.getOutputStream(), true)
        ) {
            String peticion;
            while ((peticion = entrada.readLine()) != null) {
                if (peticion.equalsIgnoreCase("SALIR")) {
                    salida.println("Conexión finalizada por el cliente.");
                    salida.println("FIN");
                    break;
                }
                String respuesta = procesarTransaccion(peticion);
                salida.println(respuesta);
                salida.println("FIN"); // Marca el fin de la respuesta para el cliente
            }
        } catch (IOException e) {
            System.out.println("Cliente desconectado.");
        }
    }

    private static String procesarTransaccion(String peticion) {
        String[] d = peticion.split("\\|");
        String comando = d[0];

        try (Connection conn = ConexionBD.conectar()) {
            switch (comando) {
                case "LISTAR_CARGOS":
                    return listarCargos(conn);
                case "INSERT_PAIS":
                    return insertarPais(conn, Integer.parseInt(d[1]), d[2]);
                case "INSERT_CIUDAD":
                    return insertarCiudad(conn, Integer.parseInt(d[1]), Integer.parseInt(d[2]), d[3]);
                case "INSERT_LOCALIZACION":
                    return insertarLocalizacion(conn, Integer.parseInt(d[1]), Integer.parseInt(d[2]), d[3]);
                case "INSERT_DEPARTAMENTO":
                    return insertarDepartamento(conn, Integer.parseInt(d[1]), d[2], Integer.parseInt(d[3]));
                case "INSERT_CARGO":
                    return insertarCargo(conn, Integer.parseInt(d[1]), d[2], Double.parseDouble(d[3]), Double.parseDouble(d[4]));
                case "INSERT_EMPLEADO":
                    return insertarEmpleado(conn, d);
                case "SELECT_EMPLEADO":
                    return consultarEmpleado(conn, Integer.parseInt(d[1]));
                case "UPDATE_UBICACION":
                    return actualizarUbicacion(conn, Integer.parseInt(d[1]), d[2], Integer.parseInt(d[3]));
                case "DELETE_EMPLEADO":
                    return retirarEmpleado(conn, Integer.parseInt(d[1]), d[2]);
                default:
                    return "Operación no reconocida.";
            }
        } catch (Exception e) {
            return "ERROR en la transacción: " + e.getMessage();
        }
    }

    // --- LISTADO DE CARGOS PARA EL DESPLEGABLE ---

    private static String listarCargos(Connection conn) throws SQLException {
        String sql = "SELECT cargo_ID, cargo_nombre, cargo_sueldo_minimo FROM CARGOS ORDER BY cargo_ID";
        StringBuilder sb = new StringBuilder();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                sb.append(rs.getInt("cargo_ID")).append("|")
                  .append(rs.getString("cargo_nombre")).append("|")
                  .append(rs.getDouble("cargo_sueldo_minimo")).append("\n");
            }
        }
        return sb.toString().trim();
    }

    // --- OPERACIONES INSERT ---

    private static String insertarPais(Connection conn, int id, String nombre) throws SQLException {
        String sql = "INSERT INTO PAISES (pais_ID, pais_nombre) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setString(2, nombre);
            ps.executeUpdate();
            return "OK: País '" + nombre + "' creado con ID " + id + ".";
        }
    }

    private static String insertarCiudad(Connection conn, int id, int paisId, String nombre) throws SQLException {
        String sql = "INSERT INTO CIUDADES (ciud_ID, ciud_pais_ID, ciud_nombre) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, paisId);
            ps.setString(3, nombre);
            ps.executeUpdate();
            return "OK: Ciudad '" + nombre + "' creada con ID " + id + ".";
        }
    }

    private static String insertarLocalizacion(Connection conn, int id, int ciudadId, String direccion) throws SQLException {
        String sql = "INSERT INTO LOCALIZACIONES (localiz_ID, localiz_ciudad_ID, localiz_direccion) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, ciudadId);
            ps.setString(3, direccion);
            ps.executeUpdate();
            return "OK: Localización '" + direccion + "' creada con ID " + id + ".";
        }
    }

    private static String insertarDepartamento(Connection conn, int id, String nombre, int localizId) throws SQLException {
        String sql = "INSERT INTO DEPARTAMENTOS (dpto_ID, dpto_nombre, dpto_localiz_ID) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setString(2, nombre);
            ps.setInt(3, localizId);
            ps.executeUpdate();
            return "OK: Departamento '" + nombre + "' creado con ID " + id + ".";
        }
    }

    private static String insertarCargo(Connection conn, int id, String nombre, double min, double max) throws SQLException {
        String sql = "INSERT INTO CARGOS (cargo_ID, cargo_nombre, cargo_sueldo_minimo, cargo_sueldo_maximo) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setString(2, nombre);
            ps.setDouble(3, min);
            ps.setDouble(4, max);
            ps.executeUpdate();
            return "OK: Cargo '" + nombre + "' creado con ID " + id + ".";
        }
    }

    private static String insertarEmpleado(Connection conn, String[] d) throws SQLException {
        String sql = "INSERT INTO EMPLEADOS (empl_ID, empl_primer_nombre, empl_segundo_nombre, empl_email, " +
                     "empl_fecha_nac, empl_sueldo, empl_comision, empl_cargo_ID, empl_Gerente_ID, empl_dpto_ID, empl_estado) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVO')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Integer.parseInt(d[1]));
            ps.setString(2, d[2]);
            ps.setString(3, d[3]);
            ps.setString(4, d[4]);
            ps.setDate(5, Date.valueOf(d[5])); // Formato YYYY-MM-DD
            ps.setDouble(6, Double.parseDouble(d[6]));
            ps.setDouble(7, Double.parseDouble(d[7]));
            ps.setInt(8, Integer.parseInt(d[8]));
            if (d[9].equalsIgnoreCase("NULL") || d[9].isEmpty()) {
                ps.setNull(9, Types.INTEGER);
            } else {
                ps.setInt(9, Integer.parseInt(d[9]));
            }
            ps.setInt(10, Integer.parseInt(d[10]));
            ps.executeUpdate();
            return "OK: Empleado '" + d[2] + " " + d[3] + "' creado con ID " + d[1] + ".";
        }
    }

    // --- OPERACIÓN SELECT ---

    private static String consultarEmpleado(Connection conn, int emplId) throws SQLException {
        String sql = "SELECT e.empl_ID, e.empl_primer_nombre, e.empl_segundo_nombre, e.empl_email, " +
                     "e.empl_sueldo, e.empl_estado, c.cargo_nombre, dp.dpto_nombre, " +
                     "l.localiz_direccion, ci.ciud_nombre, p.pais_nombre " +
                     "FROM EMPLEADOS e " +
                     "JOIN CARGOS c ON e.empl_cargo_ID = c.cargo_ID " +
                     "JOIN DEPARTAMENTOS dp ON e.empl_dpto_ID = dp.dpto_ID " +
                     "JOIN LOCALIZACIONES l ON dp.dpto_localiz_ID = l.localiz_ID " +
                     "JOIN CIUDADES ci ON l.localiz_ciudad_ID = ci.ciud_ID " +
                     "JOIN PAISES p ON ci.ciud_pais_ID = p.pais_ID " +
                     "WHERE e.empl_ID = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, emplId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return "=== DATOS DEL EMPLEADO ===\n" +
                           "ID: " + rs.getInt("empl_ID") + "\n" +
                           "Nombre: " + rs.getString("empl_primer_nombre") + " " + rs.getString("empl_segundo_nombre") + "\n" +
                           "Email: " + rs.getString("empl_email") + "\n" +
                           "Sueldo: $" + rs.getDouble("empl_sueldo") + "\n" +
                           "Estado: " + rs.getString("empl_estado") + "\n" +
                           "Cargo: " + rs.getString("cargo_nombre") + "\n" +
                           "Departamento: " + rs.getString("dpto_nombre") + "\n" +
                           "Dirección: " + rs.getString("localiz_direccion") + "\n" +
                           "Ciudad: " + rs.getString("ciud_nombre") + "\n" +
                           "País: " + rs.getString("pais_nombre");
                }
                return "No se encontró ningún empleado con ID " + emplId + ".";
            }
        }
    }

    // --- OPERACIÓN UPDATE: Cambio de dirección y ciudad ---

    private static String actualizarUbicacion(Connection conn, int emplId, String nuevaDireccion, int nuevaCiudadId) throws SQLException {
        String sql = "UPDATE LOCALIZACIONES l " +
                     "JOIN DEPARTAMENTOS dp ON dp.dpto_localiz_ID = l.localiz_ID " +
                     "JOIN EMPLEADOS e ON e.empl_dpto_ID = dp.dpto_ID " +
                     "SET l.localiz_direccion = ?, l.localiz_ciudad_ID = ? " +
                     "WHERE e.empl_ID = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nuevaDireccion);
            ps.setInt(2, nuevaCiudadId);
            ps.setInt(3, emplId);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                return "OK: Dirección y ciudad actualizadas para el empleado ID " + emplId + ".";
            }
            return "No se encontró el empleado ID " + emplId + " para actualizar.";
        }
    }

    // --- OPERACIÓN DELETE: Retiro lógico + Registro en HISTORICO :) ---

    private static String retirarEmpleado(Connection conn, int emplId, String fechaRetiro) throws SQLException {
        conn.setAutoCommit(false); // Inicia la transacción atómica
        try {
            // 1. Obtener cargo y departamento actuales del empleado
            int cargoId, dptoId;
            String sqlBuscar = "SELECT empl_cargo_ID, empl_dpto_ID FROM EMPLEADOS WHERE empl_ID = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlBuscar)) {
                ps.setInt(1, emplId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return "No existe el empleado con ID " + emplId + ".";
                    }
                    cargoId = rs.getInt("empl_cargo_ID");
                    dptoId = rs.getInt("empl_dpto_ID");
                }
            }

            // 2. Calcular el siguiente ID para HISTORICO
            int nuevoHistId = 1;
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(emphist_ID), 0) + 1 FROM HISTORICO")) {
                if (rs.next()) nuevoHistId = rs.getInt(1);
            }

            // 3. Insertar en la tabla HISTORICO
            String sqlHist = "INSERT INTO HISTORICO (emphist_ID, emphist_fecha_retiro, emphist_cargo_ID, emphist_dpto_ID, emphist_empl_ID) " +
                             "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sqlHist)) {
                ps.setInt(1, nuevoHistId);
                ps.setDate(2, Date.valueOf(fechaRetiro)); // Formato YYYY-MM-DD
                ps.setInt(3, cargoId);
                ps.setInt(4, dptoId);
                ps.setInt(5, emplId);
                ps.executeUpdate();
            }

            // 4. Marcar el empleado como borrado lógico en EMPLEADOS - No se podría restaurar en caso de que un empleado volviera a la empresa, pero bueno, es lo que hay
            String sqlUpd = "UPDATE EMPLEADOS SET empl_estado = 'RETIRADO' WHERE empl_ID = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlUpd)) {
                ps.setInt(1, emplId);
                ps.executeUpdate();
            }

            conn.commit(); // Confirma ambas operaciones juntas
            return "OK: Empleado ID " + emplId + " marcado como RETIRADO y registrado en HISTORICO (ID Histórico: " + nuevoHistId + ").";

        } catch (SQLException e) {
            conn.rollback(); // Deshace todo si algo falla o no jaja
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }
}