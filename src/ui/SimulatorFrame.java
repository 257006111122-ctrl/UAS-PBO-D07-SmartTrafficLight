package ui;

import engine.Intersection;
import engine.TrafficSimulator;
import exception.InvalidSimulationConfigException;
import exception.LaneCapacityExceededException;
import model.Direction;
import model.EmergencyVehicle;
import model.Lane;
import model.RegularVehicle;
import model.Vehicle;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class SimulatorFrame extends JFrame {
    private static final int DEFAULT_MIN_GREEN = 10;
    private static final int DEFAULT_MAX_GREEN = 60;
    private static final int DEFAULT_YELLOW_DURATION = 3;
    private static final double DEFAULT_SECONDS_PER_PCU = 2.0;
    private static final int DEFAULT_MAX_CAPACITY = 6;

    private TrafficSimulator simulator;
    private final Map<Direction, Deque<Vehicle>> visualQueues;
    private int vehicleSequence = 1;
    private int renderedLogCount = 0;

    private Timer autoTickTimer;
    private IntersectionPanel intersectionPanel;

    // Kontrol simulasi
    private JButton btnStartPause;
    private JButton btnStep;
    private JTextField txtMinGreen;
    private JTextField txtMaxGreen;
    private JTextField txtMaxCapacity;
    private JButton btnReset;

    // Kontrol tambah kendaraan
    private JComboBox<Direction> cmbDirection;
    private JButton btnAddMotor;
    private JButton btnAddCar;
    private JButton btnAddTruck;
    private JButton btnAddAmbulance;
    private JButton btnAddFireTruck;

    // Statistik & Log
    private JLabel lblTick;
    private JLabel lblMode;
    private JLabel lblTotalCleared;
    private JLabel lblAvgWait;
    private JTextArea txtLog;

    public SimulatorFrame() {
        super("D07. Smart Traffic Light Simulator");
        this.visualQueues = new EnumMap<>(Direction.class);
        initVisualQueues();

        try {
            this.simulator = new TrafficSimulator(
                    DEFAULT_MIN_GREEN, DEFAULT_MAX_GREEN, DEFAULT_YELLOW_DURATION,
                    DEFAULT_SECONDS_PER_PCU, DEFAULT_MAX_CAPACITY);
        } catch (InvalidSimulationConfigException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan Inisialisasi", JOptionPane.ERROR_MESSAGE);
            throw new RuntimeException(e);
        }

        initTimer();
        initUI();
        simulator.getLogger().logEvent(0, "Simulasi GUI siap. Tambahkan kendaraan atau klik Start/Step.");
        refreshUI();
    }

    private void initVisualQueues() {
        visualQueues.clear();
        for (Direction dir : Direction.values()) {
            visualQueues.put(dir, new ArrayDeque<>());
        }
    }

    private void initTimer() {
        autoTickTimer = new Timer(1000, e -> performStep());
    }

    private void initUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(new EmptyBorder(10, 10, 10, 10));

        // Panel Kiri: Kontrol
        add(buildControlPanel(), BorderLayout.WEST);

        // Panel Tengah: Kanvas Persimpangan
        intersectionPanel = new IntersectionPanel(simulator.getIntersection(), visualQueues);
        intersectionPanel.setBorder(BorderFactory.createLineBorder(new Color(148, 163, 184), 1));
        add(intersectionPanel, BorderLayout.CENTER);

        // Panel Kanan: Statistik & Log
        add(buildRightPanel(), BorderLayout.EAST);

        setSize(1200, 750);
        setMinimumSize(new Dimension(1000, 650));
        setLocationRelativeTo(null);
    }

    private JPanel buildControlPanel() {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setPreferredSize(new Dimension(250, 620));

        // 1. Panel Kontrol Simulasi
        JPanel simPanel = new JPanel();
        simPanel.setLayout(new BoxLayout(simPanel, BoxLayout.Y_AXIS));
        simPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Kontrol Simulasi", TitledBorder.LEFT, TitledBorder.TOP));

        btnStartPause = new JButton("Start Auto-Tick");
        btnStartPause.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnStartPause.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        btnStartPause.addActionListener(e -> toggleAutoTick());

        btnStep = new JButton("Step (+1 Tick)");
        btnStep.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnStep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        btnStep.addActionListener(e -> performStep());

        simPanel.add(btnStartPause);
        simPanel.add(Box.createVerticalStrut(6));
        simPanel.add(btnStep);
        simPanel.add(Box.createVerticalStrut(10));

        // Form Reset Konfigurasi
        JPanel formPanel = new JPanel(new GridLayout(3, 2, 6, 6));
        txtMinGreen = new JTextField(String.valueOf(DEFAULT_MIN_GREEN));
        txtMaxGreen = new JTextField(String.valueOf(DEFAULT_MAX_GREEN));
        txtMaxCapacity = new JTextField(String.valueOf(DEFAULT_MAX_CAPACITY));

        formPanel.add(new JLabel("Min Green (s):"));
        formPanel.add(txtMinGreen);
        formPanel.add(new JLabel("Max Green (s):"));
        formPanel.add(txtMaxGreen);
        formPanel.add(new JLabel("Max Capacity:"));
        formPanel.add(txtMaxCapacity);
        formPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        btnReset = new JButton("Reset Simulasi");
        btnReset.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnReset.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        btnReset.addActionListener(e -> resetSimulation());

        simPanel.add(formPanel);
        simPanel.add(Box.createVerticalStrut(8));
        simPanel.add(btnReset);

        // 2. Panel Tambah Kendaraan
        JPanel vehiclePanel = new JPanel();
        vehiclePanel.setLayout(new BoxLayout(vehiclePanel, BoxLayout.Y_AXIS));
        vehiclePanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Tambah Kendaraan", TitledBorder.LEFT, TitledBorder.TOP));

        JPanel dirRow = new JPanel(new BorderLayout(6, 0));
        dirRow.add(new JLabel("Jalur:"), BorderLayout.WEST);
        cmbDirection = new JComboBox<>(Direction.values());
        dirRow.add(cmbDirection, BorderLayout.CENTER);
        dirRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        btnAddMotor = createFullWidthButton("+ Motor (0.5 PCU)", new Color(20, 184, 166), Color.WHITE);
        btnAddMotor.addActionListener(e -> addRegularVehicle("MOTORCYCLE"));

        btnAddCar = createFullWidthButton("+ Mobil (1.0 PCU)", new Color(59, 130, 246), Color.WHITE);
        btnAddCar.addActionListener(e -> addRegularVehicle("CAR"));

        btnAddTruck = createFullWidthButton("+ Truk (2.0 PCU)", new Color(217, 119, 6), Color.WHITE);
        btnAddTruck.addActionListener(e -> addRegularVehicle("TRUCK"));

        btnAddAmbulance = createFullWidthButton("+ Ambulans (DARURAT)", new Color(220, 38, 38), Color.WHITE);
        btnAddAmbulance.setFont(btnAddAmbulance.getFont().deriveFont(Font.BOLD));
        btnAddAmbulance.addActionListener(e -> addEmergencyVehicle("AMBULANCE", 3));

        btnAddFireTruck = createFullWidthButton("+ Damkar (DARURAT)", new Color(185, 28, 28), Color.WHITE);
        btnAddFireTruck.setFont(btnAddFireTruck.getFont().deriveFont(Font.BOLD));
        btnAddFireTruck.addActionListener(e -> addEmergencyVehicle("FIRE_TRUCK", 3));

        vehiclePanel.add(dirRow);
        vehiclePanel.add(Box.createVerticalStrut(10));
        vehiclePanel.add(btnAddMotor);
        vehiclePanel.add(Box.createVerticalStrut(6));
        vehiclePanel.add(btnAddCar);
        vehiclePanel.add(Box.createVerticalStrut(6));
        vehiclePanel.add(btnAddTruck);
        vehiclePanel.add(Box.createVerticalStrut(12));
        vehiclePanel.add(btnAddAmbulance);
        vehiclePanel.add(Box.createVerticalStrut(6));
        vehiclePanel.add(btnAddFireTruck);

        container.add(simPanel);
        container.add(Box.createVerticalStrut(12));
        container.add(vehiclePanel);
        container.add(Box.createVerticalGlue());

        return container;
    }

    private JButton createFullWidthButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setOpaque(true);
        btn.setFocusPainted(false);
        return btn;
    }

    private JPanel buildRightPanel() {
        JPanel rightPanel = new JPanel(new BorderLayout(0, 10));
        rightPanel.setPreferredSize(new Dimension(320, 620));

        // Statistik real-time
        JPanel statsPanel = new JPanel(new GridLayout(4, 2, 6, 6));
        statsPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Statistik Real-Time", TitledBorder.LEFT, TitledBorder.TOP));

        lblTick = new JLabel("0");
        lblTick.setFont(new Font("SansSerif", Font.BOLD, 13));

        lblMode = new JLabel("NORMAL");
        lblMode.setFont(new Font("SansSerif", Font.BOLD, 13));

        lblTotalCleared = new JLabel("0");
        lblTotalCleared.setFont(new Font("SansSerif", Font.BOLD, 13));

        lblAvgWait = new JLabel("0.00 detik");
        lblAvgWait.setFont(new Font("SansSerif", Font.BOLD, 13));

        statsPanel.add(new JLabel("Tick Saat Ini:"));
        statsPanel.add(lblTick);
        statsPanel.add(new JLabel("Mode Sistem:"));
        statsPanel.add(lblMode);
        statsPanel.add(new JLabel("Total Melintas:"));
        statsPanel.add(lblTotalCleared);
        statsPanel.add(new JLabel("Rata-rata Tunggu:"));
        statsPanel.add(lblAvgWait);

        // Area Log real-time
        txtLog = new JTextArea();
        txtLog.setEditable(false);
        txtLog.setLineWrap(true);
        txtLog.setWrapStyleWord(true);
        txtLog.setFont(new Font("Monospaced", Font.PLAIN, 11));

        JScrollPane scrollPane = new JScrollPane(txtLog);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Log Peristiwa Simulasi", TitledBorder.LEFT, TitledBorder.TOP));

        rightPanel.add(statsPanel, BorderLayout.NORTH);
        rightPanel.add(scrollPane, BorderLayout.CENTER);

        return rightPanel;
    }

    private void toggleAutoTick() {
        if (autoTickTimer.isRunning()) {
            autoTickTimer.stop();
            btnStartPause.setText("Start Auto-Tick");
        } else {
            autoTickTimer.start();
            btnStartPause.setText("Pause Auto-Tick");
        }
    }

    private void performStep() {
        simulator.step();
        syncVisualQueues();
        refreshUI();
    }

    private void addRegularVehicle(String category) {
        Direction dir = (Direction) cmbDirection.getSelectedItem();
        String id = category.substring(0, 1) + "-" + String.format("%02d", vehicleSequence++);
        try {
            RegularVehicle vehicle = new RegularVehicle(id, category, simulator.getCurrentTick());
            simulator.getIntersection().addVehicle(dir, vehicle);
            visualQueues.get(dir).offerLast(vehicle);
            simulator.getLogger().logEvent(simulator.getCurrentTick(),
                    "Kendaraan masuk jalur " + dir + ": " + vehicle);
            refreshUI();
        } catch (LaneCapacityExceededException ex) {
            simulator.getLogger().logWarning(simulator.getCurrentTick(), "Penambahan ditolak - " + ex.getMessage());
            refreshUI();
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Antrean Jalur Penuh",
                    JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Data Kendaraan Tidak Valid",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addEmergencyVehicle(String emergencyType, int urgencyLevel) {
        Direction dir = (Direction) cmbDirection.getSelectedItem();
        String prefix = emergencyType.startsWith("FIRE") ? "DMK" : "AMB";
        String id = prefix + "-" + String.format("%02d", vehicleSequence++);
        try {
            EmergencyVehicle vehicle = new EmergencyVehicle(
                    id, emergencyType, simulator.getCurrentTick(), urgencyLevel, true);
            simulator.getIntersection().addVehicle(dir, vehicle);
            visualQueues.get(dir).offerLast(vehicle);
            simulator.getLogger().logEmergency(simulator.getCurrentTick(),
                    "Kendaraan darurat masuk jalur " + dir + ": " + vehicle);
            refreshUI();
        } catch (LaneCapacityExceededException ex) {
            simulator.getLogger().logWarning(simulator.getCurrentTick(),
                    "Penambahan kendaraan darurat ditolak - " + ex.getMessage());
            refreshUI();
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Antrean Jalur Penuh",
                    JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Data Kendaraan Darurat Tidak Valid",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetSimulation() {
        boolean wasRunning = autoTickTimer.isRunning();
        if (wasRunning) {
            autoTickTimer.stop();
            btnStartPause.setText("Start Auto-Tick");
        }

        try {
            int minGreen = Integer.parseInt(txtMinGreen.getText().trim());
            int maxGreen = Integer.parseInt(txtMaxGreen.getText().trim());
            int maxCap = Integer.parseInt(txtMaxCapacity.getText().trim());

            TrafficSimulator newSimulator = new TrafficSimulator(
                    minGreen, maxGreen, DEFAULT_YELLOW_DURATION, DEFAULT_SECONDS_PER_PCU, maxCap);

            this.simulator = newSimulator;
            this.vehicleSequence = 1;
            this.renderedLogCount = 0;
            initVisualQueues();
            txtLog.setText("");

            simulator.getLogger().logEvent(0, String.format(
                    "Simulasi di-reset (minGreen=%ds, maxGreen=%ds, maxCapacity=%d).",
                    minGreen, maxGreen, maxCap));
            intersectionPanel.updateData(simulator.getIntersection(), visualQueues);
            refreshUI();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Nilai minGreen, maxGreen, dan maxCapacity harus berupa bilangan bulat.",
                    "Format Input Tidak Valid",
                    JOptionPane.WARNING_MESSAGE);
        } catch (InvalidSimulationConfigException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Konfigurasi Simulasi Tidak Valid",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void syncVisualQueues() {
        for (Lane lane : simulator.getIntersection().getLanes()) {
            Deque<Vehicle> uiQueue = visualQueues.get(lane.getDirection());
            while (uiQueue.size() > lane.getQueueLength()) {
                uiQueue.pollFirst();
            }
            Vehicle actualFront = lane.peekFrontVehicle();
            while (actualFront != null && !uiQueue.isEmpty() && uiQueue.peekFirst() != actualFront) {
                uiQueue.pollFirst();
            }
        }
    }

    private void refreshUI() {
        Intersection intersection = simulator.getIntersection();

        lblTick.setText(String.valueOf(simulator.getCurrentTick()));
        if (intersection.isEmergencyMode()) {
            lblMode.setText("EMERGENCY");
            lblMode.setForeground(new Color(220, 38, 38));
        } else {
            lblMode.setText("NORMAL");
            lblMode.setForeground(new Color(22, 163, 74));
        }
        lblTotalCleared.setText(String.valueOf(intersection.getTotalVehiclesCleared()));
        lblAvgWait.setText(String.format("%.2f detik", intersection.getAverageWaitingTime()));

        List<String> logs = simulator.getLogger().getLogs();
        if (renderedLogCount < logs.size()) {
            StringBuilder sb = new StringBuilder();
            for (int i = renderedLogCount; i < logs.size(); i++) {
                sb.append(logs.get(i)).append('\n');
            }
            txtLog.append(sb.toString());
            renderedLogCount = logs.size();
            txtLog.setCaretPosition(txtLog.getDocument().getLength());
        }

        intersectionPanel.repaint();
    }
}
