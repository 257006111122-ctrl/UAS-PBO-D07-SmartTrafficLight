package model;

public class EmergencyVehicle extends Vehicle {
    private String emergencyType;
    private int urgencyLevel;
    private boolean sirenActive;

    public EmergencyVehicle(String vehicleId, String emergencyType, int arrivalTime, int urgencyLevel, boolean sirenActive) {
        super(vehicleId, normalizeType(emergencyType), arrivalTime, 1.5);
        if (urgencyLevel < 1 || urgencyLevel > 3) {
            throw new IllegalArgumentException("Urgency level harus berada di antara 1 sampai 3.");
        }
        this.emergencyType = normalizeType(emergencyType);
        this.urgencyLevel = urgencyLevel;
        this.sirenActive = sirenActive;
    }

    private static String normalizeType(String emergencyType) {
        if (emergencyType == null || emergencyType.trim().isEmpty()) {
            throw new IllegalArgumentException("Tipe kendaraan darurat tidak boleh kosong.");
        }
        return emergencyType.trim().toUpperCase();
    }

    public String getEmergencyType() {
        return emergencyType;
    }

    public boolean isSirenActive() {
        return sirenActive;
    }

    public void setSirenActive(boolean active) {
        this.sirenActive = active;
    }

    @Override
    public boolean isEmergency() {
        return sirenActive;
    }

    @Override
    public int getPriorityLevel() {
        return sirenActive ? urgencyLevel : 0;
    }

    @Override
    public int getPassTime() {
        return 1;
    }

    @Override
    public String toString() {
        return String.format("%s[%s, urgency=%d, siren=%s, tiba=%ds]",
                emergencyType, vehicleId, urgencyLevel, sirenActive ? "ON" : "OFF", arrivalTime);
    }
}
