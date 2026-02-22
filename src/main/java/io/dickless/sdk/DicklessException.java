package io.dickless.sdk;

/**
 * Thrown when the dickless.io API returns an error response (success=false).
 */
public class DicklessException extends RuntimeException {

    private final String code;

    public DicklessException(String message, String code) {
        super(message);
        this.code = code;
    }

    /**
     * Returns the machine-readable error code from the API.
     */
    public String getCode() {
        return code;
    }
}
