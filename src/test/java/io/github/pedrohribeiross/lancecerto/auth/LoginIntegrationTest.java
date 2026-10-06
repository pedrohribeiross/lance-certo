package io.github.pedrohribeiross.lancecerto.auth;

import com.jayway.jsonpath.JsonPath;
import io.github.pedrohribeiross.lancecerto.support.IntegrationTest;
import io.github.pedrohribeiross.lancecerto.support.fixtures.Users;
import io.github.pedrohribeiross.lancecerto.user.User;
import io.github.pedrohribeiross.lancecerto.user.UserQualificationStatus;
import io.github.pedrohribeiross.lancecerto.user.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static io.github.pedrohribeiross.lancecerto.support.web.ErrorResponseMatchers.errorResponse;
import static io.github.pedrohribeiross.lancecerto.support.web.ErrorResponseMatchers.hasOnlyErrorResponseFields;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
public class LoginIntegrationTest extends IntegrationTest {

    private static final String URL = "/auth/login";
    private static final String EMAIL = "john.doe@email.com";

    @Autowired
    UserRepository userRepository;

    @Autowired
    JwtDecoder jwtDecoder;

    @Test
    @DisplayName("Should return a 200 response with the token in the OAuth2 format when the credentials are valid")
    void shouldReturnOkWithTokenInOAuth2FormatWhenTheCredentialsAreValid() throws Exception {
        saveBidder();

        login(EMAIL, Users.KNOWN_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isNotEmpty())
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andExpect(jsonPath("$.expires_in").value(3600))
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.tokenType").doesNotExist())
                .andExpect(jsonPath("$.expiresIn").doesNotExist());
    }

    @Test
    @DisplayName("Should authenticate the user on another route when using the token returned by the login")
    void shouldAuthenticateUserOnAnotherRouteWhenUsingTokenReturnedByLogin() throws Exception {
        User user = saveBidder();
        String token = loginAndGetToken();

        mockMvc.perform(withToken(get("/auctions"), token))
                .andExpect(status().isOk())
                .andExpect(authenticated().withUsername(user.getId().toString()));
    }

    @Test
    @DisplayName("Should issue a token with the user id, role and issuer when the login succeeds")
    void shouldIssueTokenWithUserIdRoleAndIssuerWhenLoginSucceeds() throws Exception {
        User user = saveBidder();
        String token = loginAndGetToken();

        Jwt jwt = jwtDecoder.decode(token);

        assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("BIDDER");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("lancecerto");
        assertThat(jwt.getClaims()).doesNotContainKey("qualificationStatus");
    }

    @Test
    @DisplayName("Should return the same 401 response when the password is wrong and when the email does not exist")
    void shouldReturnSameUnauthorizedResponseWhenPasswordIsWrongAndWhenEmailDoesNotExist() throws Exception {
        saveBidder();

        String wrongPasswordBody = login(EMAIL, "wrongPassword")
                .andExpect(errorResponse(HttpStatus.UNAUTHORIZED))
                .andExpect(hasOnlyErrorResponseFields())
                .andExpect(jsonPath("$.message").value("Credenciais inválidas"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        String unknownEmailBody = login("nobody@email.com", Users.KNOWN_PASSWORD)
                .andExpect(errorResponse(HttpStatus.UNAUTHORIZED))
                .andExpect(hasOnlyErrorResponseFields())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        String wrongPasswordMessage = JsonPath.read(wrongPasswordBody, "$.message");
        String unknownEmailMessage = JsonPath.read(unknownEmailBody, "$.message");

        assertThat(unknownEmailMessage).isEqualTo(wrongPasswordMessage);
    }

    @ParameterizedTest(name = "Should return a 400 response when the {0}")
    @MethodSource("invalidFields")
    void shouldReturnBadRequestWhenRequestBodyFieldIsInvalid(String description, String json, String field) throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(errorResponse(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == '" + field + "')]").exists());
    }

    static Stream<Arguments> invalidFields() {
        return Stream.of(
                Arguments.of("email is missing from the request body", """
                        { "password": "anyPassword" }
                        """, "email"),
                Arguments.of("password is missing from the request body", """
                        { "email": "john.doe@email.com" }
                        """, "password"),
                Arguments.of("email in the request body is blank", """
                        { "email": "   ", "password": "anyPassword" }
                        """, "email"),
                Arguments.of("password in the request body is blank", """
                        { "email": "john.doe@email.com", "password": "   " }
                        """, "password")
        );
    }

    @Test
    @DisplayName("Should return a 200 response when the user qualification status is PENDING")
    void shouldReturnOkWhenUserQualificationStatusIsPending() throws Exception {
        User user = saveBidder();
        // Guarda do arranjo: se um dia a fixture deixar de nascer PENDING,
        // o teste avisa em vez de passar provando outra coisa.
        assertThat(user.getQualificationStatus()).isEqualTo(UserQualificationStatus.PENDING);

        login(EMAIL, Users.KNOWN_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isNotEmpty());
    }

    @Test
    @DisplayName("Should return a 200 response when the email is typed with uppercase letters and spaces")
    void shouldReturnOkWhenEmailIsTypedWithUppercaseLettersAndSpaces() throws Exception {
        saveBidder();

        login("  John.Doe@Email.com ", Users.KNOWN_PASSWORD)
                .andExpect(status().isOk());
    }

    private User saveBidder() {
        return userRepository.save(Users.bidder(LoginIntegrationTest.EMAIL,Users.KNOWN_PASSWORD_HASH));
    }

    private ResultActions login(String email, String password) throws Exception {
        String json = """
                { "email": "%s", "password": "%s" }
                """.formatted(email, password);

        return mockMvc.perform(post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String loginAndGetToken() throws Exception {
        String body = login(LoginIntegrationTest.EMAIL, Users.KNOWN_PASSWORD)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        return JsonPath.read(body, "$.access_token");
    }
}
