package engine;

import exception.InvalidSimulationConfigException;
import exception.LaneCapacityExceededException;
import model.Direction;
import model.EmergencyVehicle;
import model.Lane;
import model.RegularVehicle;
import strategy.AdaptiveTimingStrategy;
import strategy.DensityBasedStrategy;

public class TrafficSimulator {
    private Intersection intersection;
    private SimulationLogger logger;
    private int currentTick;
    private boolean running;

    public TrafficSimulator(int minGreen, int maxGreen, int yellowDuration, double secondsPerPcu, int maxCapacity)
            throws InvalidSimulationConfigException {
        AdaptiveTimingStrategy strategy = new DensityBasedStrategy(minGreen, maxGreen, secondsPerPcu);
        this.intersection = new Intersection(maxCapacity, yellowDuration, strategy);
        this.logger = new SimulationLogger();
        this.currentTick = 0;
        this.running = false;
    }

    public void startSimulation(int totalTicks) {
        if (totalTicks <= 0) {
            logger.logWarning(currentTick, "Jumlah tick simulasi harus lebih dari 0.");
            return;
        }
        running = true;
        for (int i = 0; i < totalTicks && running; i++) {
            step();
        }
        running = false;
    }

    public void step() {
        currentTick++;
        intersection.stepTick(currentTick, logger);
    }

    public void stop() {
        running = false;
        logger.logEvent(currentTick, "Simulasi dihentikan oleh operator.");
    }

    public void addRegularVehicle(Direction direction, String id, String category) {
        try {
            RegularVehicle vehicle = new RegularVehicle(id, category, currentTick);
            intersection.addVehicle(direction, vehicle);
            logger.logEvent(currentTick, "Kendaraan masuk jalur " + direction + ": " + vehicle);
        } catch (LaneCapacityExceededException e) {
            logger.logWarning(currentTick, "Penambahan ditolak - " + e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.logWarning(currentTick, "Data kendaraan tidak valid - " + e.getMessage());
        }
    }

    public void addEmergencyVehicle(Direction direction, String id, String emergencyType, int urgencyLevel) {
        try {
            EmergencyVehicle vehicle = new EmergencyVehicle(id, emergencyType, currentTick, urgencyLevel, true);
            intersection.addVehicle(direction, vehicle);
            logger.logEmergency(currentTick, "Kendaraan darurat masuk jalur " + direction + ": " + vehicle);
        } catch (LaneCapacityExceededException e) {
            logger.logWarning(currentTick, "Penambahan kendaraan darurat ditolak - " + e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.logWarning(currentTick, "Data kendaraan darurat tidak valid - " + e.getMessage());
        }
    }

    public void printCurrentStatus() {
        System.out.printf("--- Status Persimpangan [Tick %03d | Mode: %s] ---%n",
                currentTick, intersection.isEmergencyMode() ? "EMERGENCY" : "NORMAL");
        for (Lane lane : intersection.getLanes()) {
            System.out.printf("  %-5s : %-6s (%2ds) | Antrean: %2d/%-2d | PCU: %4.1f | Darurat: %s%n",
                    lane.getDirection(),
                    lane.getTrafficLight().getState(),
                    lane.getTrafficLight().getRemainingTime(),
                    lane.getQueueLength(),
                    lane.getMaxCapacity(),
                    lane.calculateDensityWeight(),
                    lane.hasEmergencyVehicle() ? "YA" : "TIDAK");
        }
    }

    public void printFinalReport() {
        logger.printSummary(intersection);
    }

    public int getCurrentTick() {
        return currentTick;
    }

    public Intersection getIntersection() {
        return intersection;
    }

    public SimulationLogger getLogger() {
        return logger;
    }
}
