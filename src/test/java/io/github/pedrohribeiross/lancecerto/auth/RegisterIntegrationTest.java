package io.github.pedrohribeiross.lancecerto.auth;

import io.github.pedrohribeiross.lancecerto.support.IntegrationTest;
import io.github.pedrohribeiross.lancecerto.support.fixtures.RegisterRequests;
import io.github.pedrohribeiross.lancecerto.support.fixtures.Users;
import io.github.pedrohribeiross.lancecerto.user.User;
import io.github.pedrohribeiross.lancecerto.user.UserQualificationStatus;
import io.github.pedrohribeiross.lancecerto.user.UserRepository;
import io.github.pedrohribeiross.lancecerto.user.UserRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Stream;

import static io.github.pedrohribeiross.lancecerto.support.web.ErrorResponseMatchers.errorResponse;
import static io.github.pedrohribeiross.lancecerto.support.web.ErrorResponseMatchers.hasOnlyErrorResponseFields;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@Transactional
class RegisterIntegrationTest extends IntegrationTest {

    private static final String URL = "/auth/register";

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("Should return a 201 response when creating a user with the BIDDER role and PENDING qualification status")
    void shouldReturnCreatedWhenCreatingUserWithBidderRoleAndPendingQualificationStatus() throws Exception {
        register(toJson(RegisterRequests.withEmail("john.doe@email.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("John Doe"))
                .andExpect(jsonPath("$.email").value("john.doe@email.com"))
                .andExpect(jsonPath("$.role").value(UserRole.BIDDER.toString()))
                .andExpect(jsonPath("$.qualificationStatus").value(UserQualificationStatus.PENDING.toString()))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("Should save the password as a BCrypt hash")
    void shouldSavePasswordAsBcryptHash() throws Exception {
        var request = RegisterRequests.withEmail("john.doe@email.com");
        register(toJson(request))
                .andExpect(status().isCreated());

        User userSaved = userRepository.findByEmail(request.email()).orElseThrow();

        assertThat(userSaved.getPassword()).startsWith("$2");
        assertThat(userSaved.getPassword()).isNotEqualTo(request.password());
        assertThat(passwordEncoder.matches(request.password(), userSaved.getPassword())).isTrue();
    }

    @Test
    @DisplayName("Should ignore the role and qualification status when they are provided in the request")
    void shouldIgnoreRoleAndQualificationStatusWhenProvidedInRequest() throws Exception {
        register("""
                {
                "name": "John Doe",
                "email": "john.doe@email.com",
                "password": "mockPassword",
                "role": "ADMIN",
                "qualificationStatus": "APPROVED"
                }
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value(UserRole.BIDDER.toString()))
                .andExpect(jsonPath("$.qualificationStatus").value(UserQualificationStatus.PENDING.toString()));
    }

    @Test
    @DisplayName("Should return a 409 response when the email already exists")
    void shouldReturnConflictWhenEmailAlreadyExists() throws Exception {
        var request = RegisterRequests.withEmail("john.doe@email.com");
        userRepository.save(Users.bidder(request.email()));

        register(toJson(request))
                .andExpect(errorResponse(HttpStatus.CONFLICT))
                .andExpect(jsonPath("$.message").value("E-mail já cadastrado"))
                .andExpect(hasOnlyErrorResponseFields());

        long count = userRepository.findAll().stream()
                .filter(u -> u.getEmail().equals(request.email()))
                .count();
        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("Should return a 400 response when the email is malformed")
    void shouldReturnBadRequestWhenEmailIsMalformed() throws Exception {
        register(toJson(RegisterRequests.withEmail("not-email")))
                .andExpect(errorResponse(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'email')]").exists())
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'email')].message").value("Formato de e-mail inválido"));
    }

    @Test
    @DisplayName("Should treat an email address with uppercase letters and spaces as the same")
    void shouldTreatEmailWithUppercaseLettersAndSpacesAsTheSame() throws Exception {
        register(toJson(RegisterRequests.withEmail("john.doe@email.com")))
                .andExpect(status().isCreated());

        register(toJson(RegisterRequests.withEmail("  John.DOE@Email.com  ")))
                .andExpect(errorResponse(HttpStatus.CONFLICT));
    }

    @ParameterizedTest(name = "Should return a 400 response when the {0}")
    @MethodSource("invalidFields")
    void shouldReturnBadRequestWhenRequestBodyFieldIsInvalid(String description, String json, String field) throws Exception {
        register(json)
                .andExpect(errorResponse(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == '" + field + "')]").exists());
    }

    static Stream<Arguments> invalidFields() {
        return Stream.of(
                Arguments.of("name is missing from the request body", """
                        { "email": "john.doe@email.com", "password": "mockPassword" }
                        """, "name"),
                Arguments.of("email is missing from the request body", """
                        { "name": "John Doe", "password": "mockPassword" }
                        """, "email"),
                Arguments.of("password is missing from the request body", """
                        { "name": "John Doe", "email": "john.doe@email.com" }
                        """, "password"),
                Arguments.of("password in the request body is too short", """
                        { "name": "John Doe", "email": "john.doe@email.com", "password": "abc" }
                        """, "password"),
                Arguments.of("password in the request body is too large", """
                        { "name": "John Doe", "email": "john.doe@email.com", "password": "%s" }
                        """.formatted("a".repeat(33)), "password")
        );
    }

    private ResultActions register(String json) throws Exception {
        return mockMvc.perform(post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}
