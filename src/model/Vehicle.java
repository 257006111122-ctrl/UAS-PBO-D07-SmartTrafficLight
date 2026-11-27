package model;

public abstract class Vehicle {
    protected String vehicleId;
    protected String vehicleType;
    protected int arrivalTime;
    protected double pcuWeight;

    public Vehicle(String vehicleId, String vehicleType, int arrivalTime, double pcuWeight) {
        this.vehicleId = vehicleId;
        this.vehicleType = vehicleType;
        this.arrivalTime = arrivalTime;
        this.pcuWeight = pcuWeight;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public int getArrivalTime() {
        return arrivalTime;
    }

    public double getPcuWeight() {
        return pcuWeight;
    }

    public abstract boolean isEmergency();

    public abstract int getPriorityLevel();

    public abstract int getPassTime();

    @Override
    public String toString() {
        return String.format("%s[%s, PCU=%.1f, tiba=%ds]", vehicleType, vehicleId, pcuWeight, arrivalTime);
    }
}
