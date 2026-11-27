package model;

public class TrafficLight {
    private LightState state;
    private int remainingTime;
    private int yellowDuration;

    public TrafficLight(int yellowDuration) {
        this.state = LightState.RED;
        this.remainingTime = 0;
        this.yellowDuration = yellowDuration;
    }

    public LightState getState() {
        return state;
    }

    public int getRemainingTime() {
        return remainingTime;
    }

    public int getYellowDuration() {
        return yellowDuration;
    }

    public void setGreen(int duration) {
        if (duration <= 0) {
            throw new IllegalArgumentException("Durasi lampu hijau harus lebih dari 0.");
        }
        this.state = LightState.GREEN;
        this.remainingTime = duration;
    }

    public void setYellow() {
        this.state = LightState.YELLOW;
        this.remainingTime = yellowDuration;
    }

    public void setRed() {
        this.state = LightState.RED;
        this.remainingTime = 0;
    }

    public void extendGreen(int extraSeconds) {
        if (this.state == LightState.GREEN && extraSeconds > 0) {
            this.remainingTime += extraSeconds;
        }
    }

    public void tick() {
        if (remainingTime > 0) {
            remainingTime--;
        }
    }

    public boolean isExpired() {
        return remainingTime <= 0;
    }
}
