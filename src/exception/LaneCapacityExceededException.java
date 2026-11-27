package exception;

import model.Direction;

public class LaneCapacityExceededException extends Exception {
    private final Direction direction;
    private final int maxCapacity;

    public LaneCapacityExceededException(Direction direction, int maxCapacity) {
        super("Kapasitas jalur " + direction + " sudah penuh (maksimum " + maxCapacity + " kendaraan).");
        this.direction = direction;
        this.maxCapacity = maxCapacity;
    }

    public Direction getDirection() {
        return direction;
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }
}
