package io.github.pedrohribeiross.lancecerto.auth.dto;

import io.github.pedrohribeiross.lancecerto.user.Emails;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "Formato de e-mail inválido")
        String email,

        @NotBlank(message = "A senha é obrigatória")
        String password
) {
    public LoginRequest {
        email = Emails.normalize(email);
    }

    @Override
    public String toString() {
        return String.format("LoginRequest[email=%s]", email);
    }
}
