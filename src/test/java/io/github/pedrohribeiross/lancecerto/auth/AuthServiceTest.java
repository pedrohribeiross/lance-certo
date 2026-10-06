package io.github.pedrohribeiross.lancecerto.auth;

import io.github.pedrohribeiross.lancecerto.auth.dto.*;
import io.github.pedrohribeiross.lancecerto.auth.issuance.TokenIssuer;
import io.github.pedrohribeiross.lancecerto.shared.exception.EmailAlreadyRegisteredException;
import io.github.pedrohribeiross.lancecerto.shared.exception.InvalidCredentialsException;
import io.github.pedrohribeiross.lancecerto.support.fixtures.Users;
import io.github.pedrohribeiross.lancecerto.user.User;
import io.github.pedrohribeiross.lancecerto.user.UserQualificationStatus;
import io.github.pedrohribeiross.lancecerto.user.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthMapper authMapper;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TokenIssuer tokenIssuer;

    @InjectMocks
    private AuthService service;

    @Nested
    class Register {

        @Test
        @DisplayName("Should register a user with an encrypted password")
        void shouldRegisterUserWithEncryptedPassword() {
            RegisterRequest request = new RegisterRequest("John Doe", "john.doe@email.com", "mockPassword");
            RegisterResponse expected = mock(RegisterResponse.class);

            when(userRepository.existsByEmail("john.doe@email.com")).thenReturn(false);
            when(passwordEncoder.encode("mockPassword")).thenReturn("hash-fake");
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
            when(authMapper.toRegisterResponse(any(User.class))).thenReturn(expected);

            RegisterResponse result = service.register(request);

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            User actual = captor.getValue();

            assertThat(actual.getName()).isEqualTo("John Doe");
            assertThat(actual.getEmail()).isEqualTo("john.doe@email.com");
            assertThat(actual.getPassword()).isEqualTo("hash-fake");

            verify(authMapper).toRegisterResponse(actual);
            assertThat(result).isSameAs(expected);
        }

        @Test
        @DisplayName("Should reject user registration when the email already exists")
        void shouldRejectUserRegistrationWhenEmailAlreadyExists() {
            RegisterRequest request = new RegisterRequest("John Doe", "john.doe@email.com", "mockPassword");
            when(userRepository.existsByEmail("john.doe@email.com")).thenReturn(true);

            assertThatThrownBy(() -> service.register(request)).isInstanceOf(EmailAlreadyRegisteredException.class);

            verify(userRepository, never()).save(any());
            verifyNoInteractions(passwordEncoder);
        }
    }

    @Nested
    class Login {

        private static final String EMAIL = "john.doe@email.com";
        private static final String PASSWORD = "anyPassword";

        @Test
        @DisplayName("Should return the issued token as Bearer when the credentials are valid")
        void shouldReturnIssuedTokenAsBearerWhenCredentialsAreValid() {
            User user = Users.bidder(EMAIL);
            LoginRequest request = new LoginRequest(EMAIL, PASSWORD);
            IssuedToken issuedToken = new IssuedToken("known-token", Duration.ofHours(1));
            LoginResponse expected = mock(LoginResponse.class);

            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches(PASSWORD, user.getPassword())).thenReturn(true);
            when(tokenIssuer.issue(user)).thenReturn(issuedToken);
            when(authMapper.toLoginResponse(issuedToken)).thenReturn(expected);

            LoginResponse result = service.login(request);

            verify(tokenIssuer).issue(user);
            verify(authMapper).toLoginResponse(issuedToken);
            assertThat(result).isSameAs(expected);
        }

        @Test
        @DisplayName("Should throw InvalidCredentialsException when the password does not match")
        void shouldThrowInvalidCredentialsExceptionWhenPasswordDoesNotMatch() {
            User user = Users.bidder(EMAIL);

            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("wrongPassword", "hash-fake")).thenReturn(false);

            assertThatThrownBy(() -> service.login(new LoginRequest(EMAIL, "wrongPassword")))
                    .isInstanceOf(InvalidCredentialsException.class);

            verifyNoInteractions(tokenIssuer);
            verifyNoInteractions(authMapper);
        }

        @Test
        @DisplayName("Should still check the password against a dummy hash when the email does not exist")
        void shouldStillCheckPasswordAgainstDummyHashWhenEmailDoesNotExist() {
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.login(new LoginRequest(EMAIL, PASSWORD)))
                    .isInstanceOf(InvalidCredentialsException.class);

            verify(passwordEncoder).matches(eq(PASSWORD), startsWith("$2a$"));
            verifyNoInteractions(tokenIssuer);
        }

        @Test
        @DisplayName("Should log in successfully when the user qualification is still pending")
        void shouldLogInSuccessfullyWhenUserQualificationIsPending() {
            User pendingUser = Users.bidder(EMAIL);
            assertThat(pendingUser.getQualificationStatus()).isEqualTo(UserQualificationStatus.PENDING);

            IssuedToken issuedToken = new IssuedToken("known-token", Duration.ofHours(1));
            LoginResponse expected = mock(LoginResponse.class);

            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(pendingUser));
            when(passwordEncoder.matches(PASSWORD, "hash-fake")).thenReturn(true);
            when(tokenIssuer.issue(pendingUser)).thenReturn(issuedToken);
            when(authMapper.toLoginResponse(issuedToken)).thenReturn(expected);

            LoginResponse result = service.login(new LoginRequest(EMAIL, PASSWORD));

            assertThat(result).isSameAs(expected);
            verify(tokenIssuer).issue(pendingUser);
        }
    }
}