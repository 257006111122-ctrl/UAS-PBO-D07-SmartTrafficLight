import engine.TrafficSimulator;
import exception.InvalidSimulationConfigException;
import model.Direction;
import ui.SimulatorFrame;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        if (args.length > 0 && "--console".equalsIgnoreCase(args[0])) {
            runConsoleDemo();
            return;
        }

        SwingUtilities.invokeLater(() -> {
            SimulatorFrame frame = new SimulatorFrame();
            frame.setSize(1200, 750);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            frame.setAlwaysOnTop(true);
            frame.toFront();
            frame.requestFocus();
            frame.setAlwaysOnTop(false);
        });
    }

    private static void runConsoleDemo() {
        System.out.println("============================================================");
        System.out.println("        D07. SMART TRAFFIC LIGHT SIMULATOR (CONSOLE)        ");
        System.out.println("============================================================\n");

        System.out.println(">>> [UJI 1] Validasi Konfigurasi (InvalidSimulationConfigException)");
        try {
            new TrafficSimulator(30, 10, 3, 2.0, 5);
        } catch (InvalidSimulationConfigException e) {
            System.out.println("[CAUGHT] " + e.getMessage());
        }

        try {
            new TrafficSimulator(10, 60, 3, 2.0, 0);
        } catch (InvalidSimulationConfigException e) {
            System.out.println("[CAUGHT] " + e.getMessage());
        }

        System.out.println();

        TrafficSimulator simulator;
        try {
            simulator = new TrafficSimulator(10, 60, 3, 2.0, 4);
        } catch (InvalidSimulationConfigException e) {
            System.out.println("Gagal menginisialisasi simulasi: " + e.getMessage());
            return;
        }

        System.out.println(">>> [UJI 2] Penambahan Kendaraan & Uji LaneCapacityExceededException");
        simulator.addRegularVehicle(Direction.NORTH, "N-01", "CAR");
        simulator.addRegularVehicle(Direction.NORTH, "N-02", "MOTORCYCLE");
        simulator.addRegularVehicle(Direction.NORTH, "N-03", "TRUCK");
        simulator.addRegularVehicle(Direction.NORTH, "N-04", "CAR");
        simulator.addRegularVehicle(Direction.NORTH, "N-05", "CAR");

        simulator.addRegularVehicle(Direction.EAST, "E-01", "CAR");
        simulator.addRegularVehicle(Direction.EAST, "E-02", "CAR");

        simulator.printCurrentStatus();
        System.out.println();

        System.out.println(">>> [UJI 3] Siklus Adaptif PCU & Skip Empty Lane (SOUTH dilewati)");
        simulator.startSimulation(24);
        simulator.printCurrentStatus();
        System.out.println();

        System.out.println(">>> [UJI 4] Interupsi Prioritas Kendaraan Darurat (Ambulans di WEST)");
        simulator.addRegularVehicle(Direction.WEST, "W-01", "CAR");
        simulator.addEmergencyVehicle(Direction.WEST, "AMB-01", "AMBULANCE", 3);

        simulator.startSimulation(16);
        simulator.printCurrentStatus();
        simulator.printFinalReport();
    }
}
