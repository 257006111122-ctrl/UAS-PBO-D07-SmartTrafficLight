package model;

import exception.LaneCapacityExceededException;

import java.util.LinkedList;
import java.util.Queue;

public class Lane {
    private Direction direction;
    private int maxCapacity;
    private TrafficLight trafficLight;
    private Queue<Vehicle> vehicleQueue;
    private int currentPassProgress;
    private int totalPassedVehicles;

    public Lane(Direction direction, int maxCapacity, int yellowDuration) {
        this.direction = direction;
        this.maxCapacity = maxCapacity;
        this.trafficLight = new TrafficLight(yellowDuration);
        this.vehicleQueue = new LinkedList<>();
        this.currentPassProgress = 0;
        this.totalPassedVehicles = 0;
    }

    public Direction getDirection() {
        return direction;
    }

    public TrafficLight getTrafficLight() {
        return trafficLight;
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }

    public int getQueueLength() {
        return vehicleQueue.size();
    }

    public int getTotalPassedVehicles() {
        return totalPassedVehicles;
    }

    public void enqueueVehicle(Vehicle vehicle) throws LaneCapacityExceededException {
        if (vehicle == null) {
            throw new IllegalArgumentException("Kendaraan tidak boleh null.");
        }
        if (vehicleQueue.size() >= maxCapacity) {
            throw new LaneCapacityExceededException(direction, maxCapacity);
        }
        vehicleQueue.offer(vehicle);
    }

    public Vehicle dequeueVehicle() {
        currentPassProgress = 0;
        return vehicleQueue.poll();
    }

    public Vehicle peekFrontVehicle() {
        return vehicleQueue.peek();
    }

    public double calculateDensityWeight() {
        double totalWeight = 0.0;
        for (Vehicle vehicle : vehicleQueue) {
            totalWeight += vehicle.getPcuWeight();
        }
        return totalWeight;
    }

    public boolean hasEmergencyVehicle() {
        for (Vehicle vehicle : vehicleQueue) {
            if (vehicle.isEmergency()) {
                return true;
            }
        }
        return false;
    }

    public EmergencyVehicle getHighestPriorityEmergency() {
        EmergencyVehicle highest = null;
        for (Vehicle vehicle : vehicleQueue) {
            if (vehicle.isEmergency() && vehicle instanceof EmergencyVehicle) {
                EmergencyVehicle candidate = (EmergencyVehicle) vehicle;
                if (highest == null
                        || candidate.getPriorityLevel() > highest.getPriorityLevel()
                        || (candidate.getPriorityLevel() == highest.getPriorityLevel()
                        && candidate.getArrivalTime() < highest.getArrivalTime())) {
                    highest = candidate;
                }
            }
        }
        return highest;
    }

    public int estimateTimeToClearEmergency() {
        int lastEmergencyIndex = -1;
        int index = 0;
        for (Vehicle vehicle : vehicleQueue) {
            if (vehicle.isEmergency()) {
                lastEmergencyIndex = index;
            }
            index++;
        }
        if (lastEmergencyIndex == -1) {
            return 0;
        }

        int totalTicks = 0;
        index = 0;
        for (Vehicle vehicle : vehicleQueue) {
            if (index > lastEmergencyIndex) {
                break;
            }
            totalTicks += vehicle.getPassTime();
            index++;
        }
        return Math.max(1, totalTicks - currentPassProgress);
    }

    public Vehicle processGreenTick(int currentTick) {
        if (vehicleQueue.isEmpty()) {
            currentPassProgress = 0;
            return null;
        }

        Vehicle front = vehicleQueue.peek();
        currentPassProgress++;
        if (currentPassProgress >= front.getPassTime()) {
            Vehicle passed = dequeueVehicle();
            totalPassedVehicles++;
            return passed;
        }
        return null;
    }
}
