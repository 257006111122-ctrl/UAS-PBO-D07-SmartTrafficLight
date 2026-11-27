package engine;

import exception.InvalidSimulationConfigException;
import exception.LaneCapacityExceededException;
import model.Direction;
import model.EmergencyVehicle;
import model.Lane;
import model.LightState;
import model.TrafficLight;
import model.Vehicle;
import strategy.AdaptiveTimingStrategy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Intersection {
    private List<Lane> lanes;
    private AdaptiveTimingStrategy timingStrategy;
    private int activeLaneIndex;
    private boolean emergencyMode;
    private int emergencyTargetIndex;
    private boolean pendingPreemption;
    private int totalWaitingTime;
    private int totalVehiclesCleared;
    private final boolean skipEmptyLane = true;

    public Intersection(int maxCapacityPerLane, int yellowDuration, AdaptiveTimingStrategy strategy)
            throws InvalidSimulationConfigException {
        if (maxCapacityPerLane <= 0) {
            throw new InvalidSimulationConfigException("maxCapacityPerLane", "harus lebih besar dari 0.");
        }
        if (yellowDuration <= 0) {
            throw new InvalidSimulationConfigException("yellowDuration", "harus lebih besar dari 0.");
        }
        if (strategy == null) {
            throw new InvalidSimulationConfigException("timingStrategy", "tidak boleh null.");
        }

        this.lanes = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            this.lanes.add(new Lane(direction, maxCapacityPerLane, yellowDuration));
        }

        this.timingStrategy = strategy;
        this.activeLaneIndex = -1;
        this.emergencyMode = false;
        this.emergencyTargetIndex = -1;
        this.pendingPreemption = false;
        this.totalWaitingTime = 0;
        this.totalVehiclesCleared = 0;
    }

    public List<Lane> getLanes() {
        return Collections.unmodifiableList(lanes);
    }

    public Lane getLaneByDirection(Direction direction) {
        if (direction == null) {
            throw new IllegalArgumentException("Direction tidak boleh null.");
        }
        for (Lane lane : lanes) {
            if (lane.getDirection() == direction) {
                return lane;
            }
        }
        throw new IllegalArgumentException("Jalur dengan arah " + direction + " tidak ditemukan.");
    }

    public Lane getActiveLane() {
        if (activeLaneIndex < 0 || activeLaneIndex >= lanes.size()) {
            return null;
        }
        return lanes.get(activeLaneIndex);
    }

    public boolean isEmergencyMode() {
        return emergencyMode;
    }

    public void addVehicle(Direction direction, Vehicle vehicle) throws LaneCapacityExceededException {
        Lane targetLane = getLaneByDirection(direction);
        targetLane.enqueueVehicle(vehicle);
    }

    public void stepTick(int currentTick, SimulationLogger logger) {
        int detectedEmergencyIndex = detectEmergencyLaneIndex();
        if (detectedEmergencyIndex != -1) {
            emergencyTargetIndex = detectedEmergencyIndex;
            handleEmergencyPreemption(currentTick, logger);
            return;
        }

        if (emergencyMode) {
            emergencyMode = false;
            emergencyTargetIndex = -1;
            pendingPreemption = false;
            logger.logEmergency(currentTick, "Seluruh kendaraan darurat telah melintas. Kembali ke mode adaptif normal.");
        }

        if (activeLaneIndex == -1) {
            switchToNextNormalLane(currentTick, logger);
            return;
        }

        Lane activeLane = lanes.get(activeLaneIndex);
        TrafficLight activeLight = activeLane.getTrafficLight();

        if (activeLight.getState() == LightState.GREEN) {
            processVehiclePassing(activeLane, currentTick, logger);
            activeLight.tick();

            if (activeLight.isExpired()) {
                activeLight.setYellow();
                logger.logEvent(currentTick, "Jalur " + activeLane.getDirection()
                        + " beralih GREEN -> YELLOW (" + activeLight.getYellowDuration() + "s).");
            }
        } else if (activeLight.getState() == LightState.YELLOW) {
            activeLight.tick();
            if (activeLight.isExpired()) {
                activeLight.setRed();
                logger.logEvent(currentTick, "Jalur " + activeLane.getDirection() + " beralih YELLOW -> RED.");
                switchToNextNormalLane(currentTick, logger);
            }
        } else {
            switchToNextNormalLane(currentTick, logger);
        }
    }

    private int detectEmergencyLaneIndex() {
        int bestIndex = -1;
        EmergencyVehicle bestEmergency = null;

        for (int i = 0; i < lanes.size(); i++) {
            Lane lane = lanes.get(i);
            if (lane.hasEmergencyVehicle()) {
                EmergencyVehicle candidate = lane.getHighestPriorityEmergency();
                if (candidate != null) {
                    if (bestEmergency == null
                            || candidate.getPriorityLevel() > bestEmergency.getPriorityLevel()
                            || (candidate.getPriorityLevel() == bestEmergency.getPriorityLevel()
                            && candidate.getArrivalTime() < bestEmergency.getArrivalTime())) {
                        bestEmergency = candidate;
                        bestIndex = i;
                    }
                }
            }
        }
        return bestIndex;
    }

    private void handleEmergencyPreemption(int currentTick, SimulationLogger logger) {
        Lane emergencyLane = lanes.get(emergencyTargetIndex);
        EmergencyVehicle priorityVehicle = emergencyLane.getHighestPriorityEmergency();

        if (!emergencyMode) {
            emergencyMode = true;
            logger.logEmergency(currentTick, "Terdeteksi " + priorityVehicle
                    + " di jalur " + emergencyLane.getDirection() + "!");
        }

        if (activeLaneIndex == -1) {
            activateEmergencyLane(emergencyLane, currentTick, logger);
            return;
        }

        Lane activeLane = lanes.get(activeLaneIndex);
        TrafficLight activeLight = activeLane.getTrafficLight();

        if (activeLaneIndex == emergencyTargetIndex) {
            if (activeLight.getState() == LightState.GREEN) {
                int neededTicks = emergencyLane.estimateTimeToClearEmergency();
                if (activeLight.getRemainingTime() < neededTicks) {
                    int extra = neededTicks - activeLight.getRemainingTime();
                    activeLight.extendGreen(extra);
                    logger.logEmergency(currentTick, "Perpanjang lampu GREEN jalur " + emergencyLane.getDirection()
                            + " +" + extra + "s agar kendaraan darurat selesai melintas.");
                }

                processVehiclePassing(emergencyLane, currentTick, logger);
                activeLight.tick();

                if (!emergencyLane.hasEmergencyVehicle()) {
                    emergencyMode = false;
                    emergencyTargetIndex = -1;
                    pendingPreemption = false;
                    activeLight.setYellow();
                    logger.logEmergency(currentTick, "Kendaraan darurat di jalur " + emergencyLane.getDirection()
                            + " telah melintas! Transisi ke YELLOW (" + activeLight.getYellowDuration()
                            + "s) untuk pemulihan mode normal.");
                }
            } else if (activeLight.getState() == LightState.YELLOW) {
                activateEmergencyLane(emergencyLane, currentTick, logger);
            } else {
                activateEmergencyLane(emergencyLane, currentTick, logger);
            }
        } else {
            if (activeLight.getState() == LightState.GREEN) {
                activeLight.setYellow();
                pendingPreemption = true;
                logger.logEmergency(currentTick, "Preemption aktif: jalur " + activeLane.getDirection()
                        + " dipaksa GREEN -> YELLOW (" + activeLight.getYellowDuration()
                        + "s) demi keselamatan sebelum memprioritaskan jalur " + emergencyLane.getDirection() + ".");
            } else if (activeLight.getState() == LightState.YELLOW) {
                activeLight.tick();
                if (activeLight.isExpired()) {
                    activeLight.setRed();
                    logger.logEmergency(currentTick, "Jalur " + activeLane.getDirection()
                            + " selesai transisi aman (YELLOW -> RED).");
                    activateEmergencyLane(emergencyLane, currentTick, logger);
                }
            } else {
                activateEmergencyLane(emergencyLane, currentTick, logger);
            }
        }
    }

    private void activateEmergencyLane(Lane emergencyLane, int currentTick, SimulationLogger logger) {
        activeLaneIndex = emergencyTargetIndex;
        pendingPreemption = false;
        int neededTicks = emergencyLane.estimateTimeToClearEmergency();
        int priorityDuration = Math.max(neededTicks + 1, 3);
        emergencyLane.getTrafficLight().setGreen(priorityDuration);
        logger.logEmergency(currentTick, "Jalur darurat " + emergencyLane.getDirection()
                + " diaktifkan GREEN (durasi prioritas " + priorityDuration + "s).");
    }

    private void switchToNextNormalLane(int currentTick, SimulationLogger logger) {
        int totalLanes = lanes.size();
        int startIndex = (activeLaneIndex + 1) % totalLanes;

        boolean anyLaneHasVehicles = false;
        for (Lane lane : lanes) {
            if (lane.getQueueLength() > 0) {
                anyLaneHasVehicles = true;
                break;
            }
        }

        int chosenIndex = startIndex;
        if (skipEmptyLane && anyLaneHasVehicles) {
            for (int offset = 0; offset < totalLanes; offset++) {
                int candidateIndex = (startIndex + offset) % totalLanes;
                Lane candidateLane = lanes.get(candidateIndex);
                if (candidateLane.getQueueLength() > 0) {
                    chosenIndex = candidateIndex;
                    break;
                } else {
                    logger.logEvent(currentTick, "[SKIP] Jalur " + candidateLane.getDirection()
                            + " kosong (0 kendaraan), dilewati menuju jalur berikutnya.");
                }
            }
        } else if (!anyLaneHasVehicles) {
            logger.logEvent(currentTick, "Keempat jalur kosong. Menjalankan siklus minimum pada jalur "
                    + lanes.get(chosenIndex).getDirection() + ".");
        }

        activeLaneIndex = chosenIndex;
        Lane nextLane = lanes.get(activeLaneIndex);
        double densityPcu = nextLane.calculateDensityWeight();
        int greenDuration = timingStrategy.calculateGreenDuration(nextLane);
        nextLane.getTrafficLight().setGreen(greenDuration);

        logger.logEvent(currentTick, String.format(
                "Jalur %s diaktifkan GREEN selama %ds (Antrean=%d, Bobot PCU=%.1f).",
                nextLane.getDirection(), greenDuration, nextLane.getQueueLength(), densityPcu));
    }

    private void processVehiclePassing(Lane lane, int currentTick, SimulationLogger logger) {
        Vehicle passed = lane.processGreenTick(currentTick);
        if (passed != null) {
            int waitTime = Math.max(0, currentTick - passed.getArrivalTime());
            totalWaitingTime += waitTime;
            totalVehiclesCleared++;
            logger.logEvent(currentTick, "Melintas dari jalur " + lane.getDirection()
                    + ": " + passed + " (waktu tunggu=" + waitTime + "s).");
        }
    }

    public double getAverageWaitingTime() {
        if (totalVehiclesCleared == 0) {
            return 0.0;
        }
        return (double) totalWaitingTime / totalVehiclesCleared;
    }

    public int getTotalVehiclesCleared() {
        return totalVehiclesCleared;
    }
}
