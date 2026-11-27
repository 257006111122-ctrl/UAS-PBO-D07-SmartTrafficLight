package strategy;

import model.Lane;

public interface AdaptiveTimingStrategy {
    int calculateGreenDuration(Lane lane);
}
