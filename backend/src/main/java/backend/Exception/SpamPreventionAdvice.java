
package backend.Exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class SpamPreventionAdvice {

    @ExceptionHandler(SpamPreventionException.class)
    public ResponseEntity<Map<String, String>> handleSpamPreventionException(
            SpamPreventionException exception
    ) {

        return ResponseEntity
                .status(exception.getStatus())
                .body(Map.of(
                        "message",
                        exception.getMessage()
                ));
    }
}
