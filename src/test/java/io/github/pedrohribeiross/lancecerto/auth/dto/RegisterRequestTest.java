package io.github.pedrohribeiross.lancecerto.auth.dto;

import io.github.pedrohribeiross.lancecerto.support.fixtures.RegisterRequests;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RegisterRequestTest {

    @Test
    @DisplayName("should normalize the email to lowercase and remove spaces")
    void shouldNormalizeEmailToLowerCaseAndRemoveSpaces() {
        var request = RegisterRequests.withEmail(" John.Doe@Email.com");

        assertThat(request.email()).isEqualTo("john.doe@email.com");
    }

    @Test
    @DisplayName("Should accept a nullable email without failing")
    void shouldAcceptNullableEmailWithoutFailing() {
        var request = RegisterRequests.withEmail(null);
        assertThat(request.email()).isNull();
    }

    @Test
    @DisplayName("Should not expose the password in toString")
    void shouldNotExposeThePasswordInToString() {
        var request = RegisterRequests.withEmail("john.doe@email.com");

        assertThat(request.toString()).doesNotContain("mockPassword");
    }
}