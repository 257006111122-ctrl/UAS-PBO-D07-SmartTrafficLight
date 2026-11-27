package exception;

public class InvalidSimulationConfigException extends Exception {
    private final String invalidParameter;

    public InvalidSimulationConfigException(String invalidParameter, String message) {
        super("Konfigurasi tidak valid pada parameter '" + invalidParameter + "': " + message);
        this.invalidParameter = invalidParameter;
    }

    public String getInvalidParameter() {
        return invalidParameter;
    }
}
