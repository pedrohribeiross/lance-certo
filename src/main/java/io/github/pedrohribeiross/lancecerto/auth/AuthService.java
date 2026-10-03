package io.github.pedrohribeiross.lancecerto.auth;

import io.github.pedrohribeiross.lancecerto.auth.dto.RegisterRequest;
import io.github.pedrohribeiross.lancecerto.auth.dto.RegisterResponse;
import io.github.pedrohribeiross.lancecerto.shared.exception.EmailAlreadyRegisteredException;
import io.github.pedrohribeiross.lancecerto.user.User;
import io.github.pedrohribeiross.lancecerto.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final AuthMapper authMapper;
    private final PasswordEncoder passwordEncoder;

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
}
