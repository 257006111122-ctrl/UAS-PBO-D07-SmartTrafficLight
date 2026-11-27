package engine;

import model.Lane;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SimulationLogger {
    private List<String> logs;

    public SimulationLogger() {
        this.logs = new ArrayList<>();
    }

    public void logEvent(int tick, String message) {
        String entry = String.format("[Tick %03d] [INFO] %s", tick, message);
        logs.add(entry);
        System.out.println(entry);
    }

    public void logWarning(int tick, String message) {
        String entry = String.format("[Tick %03d] [WARN] %s", tick, message);
        logs.add(entry);
        System.out.println(entry);
    }

    public void logEmergency(int tick, String message) {
        String entry = String.format("[Tick %03d] [EMERGENCY] %s", tick, message);
        logs.add(entry);
        System.out.println(entry);
    }

    public List<String> getLogs() {
        return Collections.unmodifiableList(logs);
    }

    public void printSummary(Intersection intersection) {
        System.out.println("\n============================================================");
        System.out.println("              LAPORAN RINGKASAN SIMULASI LALU LINTAS        ");
        System.out.println("============================================================");
        System.out.println("Total kendaraan berhasil melintas : " + intersection.getTotalVehiclesCleared());
        System.out.printf("Rata-rata waktu tunggu kendaraan  : %.2f detik%n", intersection.getAverageWaitingTime());
        System.out.println("Total log peristiwa tercatat      : " + logs.size());
        System.out.println("------------------------------------------------------------");
        System.out.println("Ringkasan Per Jalur:");
        for (Lane lane : intersection.getLanes()) {
            System.out.printf("  - %-5s | Melintas: %2d | Sisa Antrean: %2d | Lampu: %-6s (%2ds)%n",
                    lane.getDirection(),
                    lane.getTotalPassedVehicles(),
                    lane.getQueueLength(),
                    lane.getTrafficLight().getState(),
                    lane.getTrafficLight().getRemainingTime());
        }
        System.out.println("============================================================");
    }
}
