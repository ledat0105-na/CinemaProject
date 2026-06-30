// src/main/java/hunglcb/example/module5/exception/ValidationException.java
package hunglcb.example.module5.exception;

import org.springframework.validation.Errors;

public class ValidationException extends RuntimeException {

    private final Errors errors;

    public ValidationException(Errors errors) {
        super("Validation failed");
        this.errors = errors;
    }

    public Errors getErrors() {
        return errors;
    }
}