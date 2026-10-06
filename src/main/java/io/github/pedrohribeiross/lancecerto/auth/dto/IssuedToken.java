package io.github.pedrohribeiross.lancecerto.auth.dto;

import java.time.Duration;

public record IssuedToken(String value, Duration expiresIn) {
}
