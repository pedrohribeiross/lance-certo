package io.github.pedrohribeiross.lancecerto.auth;

import io.github.pedrohribeiross.lancecerto.auth.dto.*;
import io.github.pedrohribeiross.lancecerto.auth.issuance.TokenIssuer;
import io.github.pedrohribeiross.lancecerto.shared.exception.EmailAlreadyRegisteredException;
import io.github.pedrohribeiross.lancecerto.shared.exception.InvalidCredentialsException;
import io.github.pedrohribeiross.lancecerto.user.User;
import io.github.pedrohribeiross.lancecerto.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String DUMMY_HASH =
            "$2a$10$KzcqIs9PRJR29CKRO9AmrORAtKdgAoEGMZb8jSpjr3v/8nA0gl.Fu";

    private final UserRepository userRepository;
    private final AuthMapper authMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenIssuer tokenIssuer;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        boolean emailAlreadyExist = userRepository.existsByEmail(request.email());
        if (emailAlreadyExist) {
            throw new EmailAlreadyRegisteredException();
        }
        String passwordHash = passwordEncoder.encode(request.password());
        User newBidder = User.newBidder(request.name(), request.email(), passwordHash);

        return authMapper.toRegisterResponse(userRepository.save(newBidder));
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = authenticate(request);
        IssuedToken token = tokenIssuer.issue(user);

        return authMapper.toLoginResponse(token);
    }

    private User authenticate(LoginRequest request) {
        Optional<User> found = userRepository.findByEmail(request.email());

        if (found.isEmpty()) {
            // E-mail não existe: roda o BCrypt mesmo assim e descarta o resultado.
            // Serve apenas para gastar o mesmo tempo quando o e-mail não existe. Nunca autentica ninguém.
            passwordEncoder.matches(request.password(), DUMMY_HASH);
            throw new InvalidCredentialsException();
        }

        User user = found.get();
        var isPasswordMatching = passwordEncoder.matches(request.password(), user.getPassword());

        if (!isPasswordMatching) {
            throw new InvalidCredentialsException();
        }

        return user;
    }
}
