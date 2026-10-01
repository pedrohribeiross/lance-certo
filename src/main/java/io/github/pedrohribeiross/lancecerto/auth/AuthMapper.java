package io.github.pedrohribeiross.lancecerto.auth;

import io.github.pedrohribeiross.lancecerto.auth.dto.RegisterResponse;
import io.github.pedrohribeiross.lancecerto.user.User;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {

    public RegisterResponse toRegisterResponse(User entity){
        if (entity == null) return null;

        return new RegisterResponse(
                entity.getId(),
                entity.getName(),
                entity.getEmail(),
                entity.getRole(),
                entity.getQualificationStatus()
        );
    }
}
