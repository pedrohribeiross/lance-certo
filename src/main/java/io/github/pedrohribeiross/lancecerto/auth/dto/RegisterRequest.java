package io.github.pedrohribeiross.lancecerto.auth.dto;

import io.github.pedrohribeiross.lancecerto.user.Emails;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record RegisterRequest(
        @NotBlank(message = "O nome é obrigatório")
        String name,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "Formato de e-mail inválido")
        String email,

        @NotBlank(message = "A senha é obrigatória")
        @Size(min = 8, max = 32, message = "A senha deve ter entre 8 e 32 caracteres")
        String password
) {

    public RegisterRequest {
        email = Emails.normalize(email);
    }

    @Override
    public String toString() {
        return String.format("RegisterRequest[name=%s, email=%s]", name, email);
    }
}
