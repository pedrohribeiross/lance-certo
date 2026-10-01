package io.github.pedrohribeiross.lancecerto.auth;

import io.github.pedrohribeiross.lancecerto.auth.dto.RegisterRequest;
import io.github.pedrohribeiross.lancecerto.auth.dto.RegisterResponse;
import io.github.pedrohribeiross.lancecerto.shared.exception.EmailAlreadyRegisteredException;
import io.github.pedrohribeiross.lancecerto.user.User;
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
}