package strategy;

import exception.InvalidSimulationConfigException;
import model.Lane;

public class DensityBasedStrategy implements AdaptiveTimingStrategy {
    private int minGreenTime;
    private int maxGreenTime;
    private double secondsPerPcu;

    public DensityBasedStrategy(int minGreenTime, int maxGreenTime, double secondsPerPcu)
            throws InvalidSimulationConfigException {
        if (minGreenTime <= 0) {
            throw new InvalidSimulationConfigException("minGreenTime", "harus lebih besar dari 0.");
        }
        if (maxGreenTime < minGreenTime) {
            throw new InvalidSimulationConfigException("maxGreenTime", "tidak boleh lebih kecil dari minGreenTime.");
        }
        if (secondsPerPcu <= 0) {
            throw new InvalidSimulationConfigException("secondsPerPcu", "harus lebih besar dari 0.");
        }

        this.minGreenTime = minGreenTime;
        this.maxGreenTime = maxGreenTime;
        this.secondsPerPcu = secondsPerPcu;
    }

    @Override
    public int calculateGreenDuration(Lane lane) {
        if (lane == null) {
            return minGreenTime;
        }
        double totalPcu = lane.calculateDensityWeight();
        int rawDuration = minGreenTime + (int) Math.ceil(totalPcu * secondsPerPcu);
        return Math.min(Math.max(rawDuration, minGreenTime), maxGreenTime);
    }

    public int getMinGreenTime() {
        return minGreenTime;
    }

    public int getMaxGreenTime() {
        return maxGreenTime;
    }

    public double getSecondsPerPcu() {
        return secondsPerPcu;
    }
}
