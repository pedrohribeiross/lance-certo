package io.github.pedrohribeiross.lancecerto.auth.dto;

import io.github.pedrohribeiross.lancecerto.user.UserQualificationStatus;
import io.github.pedrohribeiross.lancecerto.user.UserRole;

import java.util.UUID;

public record RegisterResponse(
        UUID id,
        String name,
        String email,
        UserRole role,
        UserQualificationStatus qualificationStatus
) {
}
