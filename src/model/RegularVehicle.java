package model;

public class RegularVehicle extends Vehicle {
    private String category;

    public RegularVehicle(String vehicleId, String category, int arrivalTime) {
        super(vehicleId, normalizeCategory(category), arrivalTime, resolvePcuWeight(category));
        this.category = normalizeCategory(category);
    }

    private static String normalizeCategory(String category) {
        if (category == null) {
            throw new IllegalArgumentException("Kategori kendaraan reguler tidak boleh null.");
        }
        String normalized = category.trim().toUpperCase();
        switch (normalized) {
            case "MOTORCYCLE":
            case "CAR":
            case "TRUCK":
                return normalized;
            default:
                throw new IllegalArgumentException(
                        "Kategori kendaraan reguler tidak dikenal: " + category + " (gunakan MOTORCYCLE, CAR, atau TRUCK).");
        }
    }

    private static double resolvePcuWeight(String category) {
        switch (normalizeCategory(category)) {
            case "MOTORCYCLE":
                return 0.5;
            case "CAR":
                return 1.0;
            case "TRUCK":
                return 2.0;
            default:
                return 1.0;
        }
    }

    public String getCategory() {
        return category;
    }

    @Override
    public boolean isEmergency() {
        return false;
    }

    @Override
    public int getPriorityLevel() {
        return 0;
    }

    @Override
    public int getPassTime() {
        switch (category) {
            case "MOTORCYCLE":
                return 1;
            case "TRUCK":
                return 3;
            case "CAR":
            default:
                return 2;
        }
    }
}
