import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.Socket;

public class ClienteRRHH extends JFrame {
    private static final String IP_SERVIDOR = "127.0.0.1";
    private static final int PUERTO_SERVIDOR = 5000;

    private Socket socket;
    private PrintWriter salida;
    private BufferedReader entrada;

    private JTextArea areaRespuesta;
    private JLabel lblEstado;

    // Componentes para el desplegable de cargos y salario automático
    private JComboBox<CargoItem> cmbCargo;
    private JTextField txtSueldoEmp;

    // Clase auxiliar para guardar los datos de cada cargo en el desplegable
    private static class CargoItem {
        int id;
        String nombre;
        double sueldoMin;

        CargoItem(int id, String nombre, double sueldoMin) {
            this.id = id;
            this.nombre = nombre;
            this.sueldoMin = sueldoMin;
        }

        @Override
        public String toString() {
            return id + " - " + nombre;
        }
    }

    public ClienteRRHH() {
        setTitle("Sistema Transaccional RRHH - Cliente Socket");
        setSize(740, 640);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Barra superior de estado
        JPanel panelEstado = new JPanel(new BorderLayout(10, 5));
        panelEstado.setBorder(BorderFactory.createEmptyBorder(8, 10, 0, 10));
        lblEstado = new JLabel("Estado: Desconectado");
        lblEstado.setFont(new Font("SansSerif", Font.BOLD, 13));
        JButton btnReconectar = new JButton("Reconectar");
        btnReconectar.addActionListener(e -> conectarServidor());
        panelEstado.add(lblEstado, BorderLayout.WEST);
        panelEstado.add(btnReconectar, BorderLayout.EAST);
        add(panelEstado, BorderLayout.NORTH);

        // Pestañas principales
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Consultar / Editar / Retirar", crearPanelGestion());
        tabs.addTab("Crear Empleado", crearPanelEmpleado());
        tabs.addTab("Catálogos (País, Ciudad, etc.)", crearPanelCatalogos());
        add(tabs, BorderLayout.CENTER);

        // Área inferior de respuestas del servidor
        areaRespuesta = new JTextArea(8, 50);
        areaRespuesta.setEditable(false);
        areaRespuesta.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JScrollPane scrollRespuesta = new JScrollPane(areaRespuesta);
        scrollRespuesta.setBorder(new TitledBorder("Respuesta del Servidor (Socket)"));
        add(scrollRespuesta, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cerrarConexion();
            }
        });

        conectarServidor();
    }

    private void conectarServidor() {
        try {
            cerrarConexion();
            socket = new Socket(IP_SERVIDOR, PUERTO_SERVIDOR);
            salida = new PrintWriter(socket.getOutputStream(), true);
            entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            lblEstado.setText("Estado: Conectado a " + IP_SERVIDOR + ":" + PUERTO_SERVIDOR);
            lblEstado.setForeground(new Color(0, 128, 0));
            cargarCargos(); // Carga automática del desplegable de cargos
            mostrarRespuesta("Conectado exitosamente al Servidor RRHH.");
        } catch (IOException e) {
            lblEstado.setText("Estado: Sin conexión (inicia ServidorRRHH primero)");
            lblEstado.setForeground(Color.RED);
            mostrarRespuesta("No se pudo conectar al servidor: " + e.getMessage());
        }
    }

    private void cerrarConexion() {
        try {
            if (salida != null) salida.println("SALIR");
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {}
    }

    private String enviarPeticionSilenciosa(String peticion) {
        if (salida == null || socket == null || socket.isClosed()) return null;
        try {
            salida.println(peticion);
            StringBuilder sb = new StringBuilder();
            String linea;
            while ((linea = entrada.readLine()) != null && !linea.equals("FIN")) {
                sb.append(linea).append("\n");
            }
            return sb.toString().trim();
        } catch (IOException e) {
            return null;
        }
    }

    private void enviarPeticion(String peticion) {
        String resp = enviarPeticionSilenciosa(peticion);
        if (resp == null) {
            mostrarRespuesta("ERROR: No hay conexión con el servidor. Haz clic en 'Reconectar'.");
        } else {
            mostrarRespuesta(resp);
        }
    }

    private void cargarCargos() {
        String resp = enviarPeticionSilenciosa("LISTAR_CARGOS");
        if (resp == null || resp.isEmpty() || resp.startsWith("ERROR")) return;

        cmbCargo.removeAllItems();
        for (String linea : resp.split("\n")) {
            String[] partes = linea.split("\\|");
            if (partes.length == 3) {
                cmbCargo.addItem(new CargoItem(
                    Integer.parseInt(partes[0]),
                    partes[1],
                    Double.parseDouble(partes[2])
                ));
            }
        }
    }

    private void mostrarRespuesta(String texto) {
        areaRespuesta.setText(texto);
    }

    // --- PESTAÑA 1: SELECT, UPDATE y DELETE ---
    private JPanel crearPanelGestion() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel pSelect = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pSelect.setBorder(new TitledBorder("Consultar Empleado (SELECT)"));
        JTextField txtIdSelect = new JTextField(10);
        JButton btnSelect = new JButton("Consultar");
        btnSelect.addActionListener(e -> enviarPeticion("SELECT_EMPLEADO|" + txtIdSelect.getText().trim()));
        pSelect.add(new JLabel("ID Empleado:"));
        pSelect.add(txtIdSelect);
        pSelect.add(btnSelect);

        JPanel pUpdate = new JPanel(new GridLayout(4, 2, 8, 6));
        pUpdate.setBorder(new TitledBorder("Cambiar Dirección y Ciudad (UPDATE)"));
        JTextField txtIdUpd = new JTextField();
        JTextField txtNuevaDir = new JTextField();
        JTextField txtNuevaCiu = new JTextField();
        JButton btnUpdate = new JButton("Actualizar Ubicación");
        btnUpdate.addActionListener(e -> enviarPeticion(
            "UPDATE_UBICACION|" + txtIdUpd.getText().trim() + "|" +
            txtNuevaDir.getText().trim() + "|" + txtNuevaCiu.getText().trim()
        ));
        pUpdate.add(new JLabel("ID Empleado:")); pUpdate.add(txtIdUpd);
        pUpdate.add(new JLabel("Nueva Dirección:")); pUpdate.add(txtNuevaDir);
        pUpdate.add(new JLabel("Nuevo ID Ciudad:")); pUpdate.add(txtNuevaCiu);
        pUpdate.add(new JLabel("")); pUpdate.add(btnUpdate);

        JPanel pDelete = new JPanel(new GridLayout(3, 2, 8, 6));
        pDelete.setBorder(new TitledBorder("Retirar Empleado -> Borrado Lógico + Histórico (DELETE)"));
        JTextField txtIdDel = new JTextField();
        JTextField txtFechaRet = new JTextField("2026-12-08");
        JButton btnDelete = new JButton("Retirar Empleado");
        btnDelete.addActionListener(e -> enviarPeticion(
            "DELETE_EMPLEADO|" + txtIdDel.getText().trim() + "|" + txtFechaRet.getText().trim()
        ));
        pDelete.add(new JLabel("ID Empleado:")); pDelete.add(txtIdDel);
        pDelete.add(new JLabel("Fecha Retiro (YYYY-MM-DD):")); pDelete.add(txtFechaRet);
        pDelete.add(new JLabel("")); pDelete.add(btnDelete);

        panel.add(pSelect);
        panel.add(Box.createVerticalStrut(10));
        panel.add(pUpdate);
        panel.add(Box.createVerticalStrut(10));
        panel.add(pDelete);
        return panel;
    }

    // --- PESTAÑA 2: INSERT EMPLEADO ---
    private JPanel crearPanelEmpleado() {
        JPanel panel = new JPanel(new GridLayout(11, 2, 8, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        JTextField txtId = new JTextField();
        JTextField txtPNom = new JTextField();
        JTextField txtSNom = new JTextField();
        JTextField txtEmail = new JTextField();
        JTextField txtFecha = new JTextField("1995-05-15");
        JTextField txtComision = new JTextField("0");
        JTextField txtGerente = new JTextField("NULL");
        JTextField txtDpto = new JTextField();

        // Desplegable de cargos
        cmbCargo = new JComboBox<>();

        // Campo de sueldo automático + botón para personalizar
        txtSueldoEmp = new JTextField();
        txtSueldoEmp.setEditable(false);
        JButton btnOtroSalario = new JButton("Otro salario");
        btnOtroSalario.addActionListener(e -> {
            txtSueldoEmp.setEditable(true);
            txtSueldoEmp.requestFocus();
            txtSueldoEmp.selectAll();
        });

        JPanel panelSueldo = new JPanel(new BorderLayout(5, 0));
        panelSueldo.add(txtSueldoEmp, BorderLayout.CENTER);
        panelSueldo.add(btnOtroSalario, BorderLayout.EAST);

        // Al seleccionar un cargo, asigna automáticamente su salario y bloquea el campo
        cmbCargo.addActionListener(e -> {
            CargoItem seleccionado = (CargoItem) cmbCargo.getSelectedItem();
            if (seleccionado != null) {
                txtSueldoEmp.setText(String.format("%.0f", seleccionado.sueldoMin));
                txtSueldoEmp.setEditable(false);
            }
        });

        JButton btnCrear = new JButton("Registrar Empleado (INSERT)");
        btnCrear.addActionListener(e -> {
            CargoItem cargoSel = (CargoItem) cmbCargo.getSelectedItem();
            if (cargoSel == null) {
                mostrarRespuesta("ERROR: No hay cargos cargados. Reconecta o crea un cargo primero.");
                return;
            }
            enviarPeticion(
                "INSERT_EMPLEADO|" + txtId.getText().trim() + "|" + txtPNom.getText().trim() + "|" +
                txtSNom.getText().trim() + "|" + txtEmail.getText().trim() + "|" + txtFecha.getText().trim() + "|" +
                txtSueldoEmp.getText().trim() + "|" + txtComision.getText().trim() + "|" + cargoSel.id + "|" +
                txtGerente.getText().trim() + "|" + txtDpto.getText().trim()
            );
        });

        panel.add(new JLabel("ID Empleado:")); panel.add(txtId);
        panel.add(new JLabel("Primer Nombre:")); panel.add(txtPNom);
        panel.add(new JLabel("Segundo Nombre:")); panel.add(txtSNom);
        panel.add(new JLabel("Email:")); panel.add(txtEmail);
        panel.add(new JLabel("Fecha Nacimiento (YYYY-MM-DD):")); panel.add(txtFecha);
        panel.add(new JLabel("Cargo:")); panel.add(cmbCargo);
        panel.add(new JLabel("Sueldo (según cargo):")); panel.add(panelSueldo);
        panel.add(new JLabel("Comisión:")); panel.add(txtComision);
        panel.add(new JLabel("ID Gerente (o NULL):")); panel.add(txtGerente);
        panel.add(new JLabel("ID Departamento:")); panel.add(txtDpto);
        panel.add(new JLabel("")); panel.add(btnCrear);

        return panel;
    }

    // --- PESTAÑA 3: INSERT CATÁLOGOS ---
    private JScrollPane crearPanelCatalogos() {
        JPanel contenedor = new JPanel();
        contenedor.setLayout(new BoxLayout(contenedor, BoxLayout.Y_AXIS));
        contenedor.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel pPais = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pPais.setBorder(new TitledBorder("1. Crear País"));
        JTextField pId = new JTextField(5), pNom = new JTextField(15);
        JButton btnPais = new JButton("Crear");
        btnPais.addActionListener(e -> enviarPeticion("INSERT_PAIS|" + pId.getText().trim() + "|" + pNom.getText().trim()));
        pPais.add(new JLabel("ID:")); pPais.add(pId);
        pPais.add(new JLabel("Nombre:")); pPais.add(pNom);
        pPais.add(btnPais);

        JPanel pCiudad = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pCiudad.setBorder(new TitledBorder("2. Crear Ciudad"));
        JTextField cId = new JTextField(5), cPais = new JTextField(5), cNom = new JTextField(12);
        JButton btnCiudad = new JButton("Crear");
        btnCiudad.addActionListener(e -> enviarPeticion("INSERT_CIUDAD|" + cId.getText().trim() + "|" + cPais.getText().trim() + "|" + cNom.getText().trim()));
        pCiudad.add(new JLabel("ID:")); pCiudad.add(cId);
        pCiudad.add(new JLabel("ID País:")); pCiudad.add(cPais);
        pCiudad.add(new JLabel("Nombre:")); pCiudad.add(cNom);
        pCiudad.add(btnCiudad);

        JPanel pLoc = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pLoc.setBorder(new TitledBorder("3. Crear Localización"));
        JTextField lId = new JTextField(5), lCiu = new JTextField(5), lDir = new JTextField(15);
        JButton btnLoc = new JButton("Crear");
        btnLoc.addActionListener(e -> enviarPeticion("INSERT_LOCALIZACION|" + lId.getText().trim() + "|" + lCiu.getText().trim() + "|" + lDir.getText().trim()));
        pLoc.add(new JLabel("ID:")); pLoc.add(lId);
        pLoc.add(new JLabel("ID Ciudad:")); pLoc.add(lCiu);
        pLoc.add(new JLabel("Dirección:")); pLoc.add(lDir);
        pLoc.add(btnLoc);

        JPanel pDpto = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pDpto.setBorder(new TitledBorder("4. Crear Departamento"));
        JTextField dId = new JTextField(5), dNom = new JTextField(12), dLoc = new JTextField(5);
        JButton btnDpto = new JButton("Crear");
        btnDpto.addActionListener(e -> enviarPeticion("INSERT_DEPARTAMENTO|" + dId.getText().trim() + "|" + dNom.getText().trim() + "|" + dLoc.getText().trim()));
        pDpto.add(new JLabel("ID:")); pDpto.add(dId);
        pDpto.add(new JLabel("Nombre:")); pDpto.add(dNom);
        pDpto.add(new JLabel("ID Localiz:")); pDpto.add(dLoc);
        pDpto.add(btnDpto);

        JPanel pCargo = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pCargo.setBorder(new TitledBorder("5. Crear Cargo"));
        JTextField carId = new JTextField(4), carNom = new JTextField(10), carMin = new JTextField(7), carMax = new JTextField(7);
        JButton btnCargo = new JButton("Crear");
        btnCargo.addActionListener(e -> {
            enviarPeticion("INSERT_CARGO|" + carId.getText().trim() + "|" + carNom.getText().trim() + "|" + carMin.getText().trim() + "|" + carMax.getText().trim());
            cargarCargos(); // Actualiza el desplegable inmediatamente
        });
        pCargo.add(new JLabel("ID:")); pCargo.add(carId);
        pCargo.add(new JLabel("Nombre:")); pCargo.add(carNom);
        pCargo.add(new JLabel("Min:")); pCargo.add(carMin);
        pCargo.add(new JLabel("Max:")); pCargo.add(carMax);
        pCargo.add(btnCargo);

        contenedor.add(pPais);
        contenedor.add(pCiudad);
        contenedor.add(pLoc);
        contenedor.add(pDpto);
        contenedor.add(pCargo);

        return new JScrollPane(contenedor);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ClienteRRHH().setVisible(true));
    }
}