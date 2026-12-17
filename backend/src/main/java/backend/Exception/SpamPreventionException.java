
package backend.Exception;

import org.springframework.http.HttpStatus;

public class SpamPreventionException extends RuntimeException {

    private final HttpStatus status;

    public SpamPreventionException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
