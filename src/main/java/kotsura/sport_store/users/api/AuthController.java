package kotsura.sport_store.users.api;


import jakarta.validation.Valid;
import kotsura.sport_store.security.dto.JwtAuthenticationDto;
import kotsura.sport_store.users.api.dto.RefreshTokenDto;
import kotsura.sport_store.users.api.dto.UserLoginDto;
import kotsura.sport_store.users.api.dto.UserRegistrationDto;
import kotsura.sport_store.users.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;


@RequiredArgsConstructor
@RestController
@RequestMapping("/user")
public class AuthController {
    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody UserLoginDto dto) {
        try {
            return ResponseEntity.ok(userService.login(dto));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Неправильна пошта або пароль"));
        }
    }

    @PostMapping("/refresh")
    public JwtAuthenticationDto refresh(@RequestBody RefreshTokenDto refreshTokenDto) throws  Exception{
        return userService.refreshToken(refreshTokenDto);
    }
}
