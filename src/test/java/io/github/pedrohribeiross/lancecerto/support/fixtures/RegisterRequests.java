package io.github.pedrohribeiross.lancecerto.support.fixtures;

import io.github.pedrohribeiross.lancecerto.auth.dto.RegisterRequest;

public final class RegisterRequests {

    private RegisterRequests() {
    }

    public static RegisterRequest withEmail(String email) {
        return new RegisterRequest("John Doe", email, "mockPassword");
    }
}
