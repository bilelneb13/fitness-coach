package app.fitnesscoach.common;

/** Thrown when a resource does not exist or the caller may not know that it exists. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
