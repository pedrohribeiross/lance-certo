package io.github.pedrohribeiross.lancecerto.shared.exception;

import io.github.pedrohribeiross.lancecerto.security.AuthErrorMessages;
import org.springframework.http.HttpStatus;

public class InvalidCredentialsException extends DomainException{
    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, AuthErrorMessages.INVALID_CREDENTIALS);
    }
}
