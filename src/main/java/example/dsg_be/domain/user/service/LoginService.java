package example.dsg_be.domain.user.service;

import example.dsg_be.domain.user.domain.User;
import example.dsg_be.domain.user.exception.PasswordMisMatchException;
import example.dsg_be.domain.user.exception.UserNotFoundException;
import example.dsg_be.domain.user.presentation.dto.request.AuthRequest;
import example.dsg_be.domain.user.presentation.dto.resposnse.TokenWithRoleResponse;
import example.dsg_be.domain.user.repository.UserRepository;
import example.dsg_be.global.security.jwt.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginService {
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;

    @Transactional
    public TokenWithRoleResponse execute(AuthRequest authRequest) {
        String username = authRequest.getUsername();
        loginAttemptService.checkLocked(username);

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    loginAttemptService.recordFailure(username);
                    return UserNotFoundException.EXCEPTION;
                });

        if (!passwordEncoder.matches(authRequest.getPassword(), user.getPassword())) {
            loginAttemptService.recordFailure(username);
            throw PasswordMisMatchException.EXCEPTION;
        }

        loginAttemptService.reset(username);

        return jwtTokenProvider.generateBothToken(authRequest.getUsername(), user.getRole());
    }
}
