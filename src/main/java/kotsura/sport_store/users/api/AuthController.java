package kotsura.sport_store.users.api;


import jakarta.validation.Valid;
import kotsura.sport_store.security.dto.JwtAuthenticationDto;
import kotsura.sport_store.users.api.dto.RefreshTokenDto;
import kotsura.sport_store.users.api.dto.UserLoginDto;
import kotsura.sport_store.users.api.dto.UserRegistrationDto;
import kotsura.sport_store.users.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RequiredArgsConstructor
@RestController
@RequestMapping("/user")
public class AuthController {
    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<JwtAuthenticationDto> login(
            @Valid
            @RequestBody UserLoginDto userToLogin
    ){
        try{
            return ResponseEntity.ok(userService.login(userToLogin));
        }catch (AuthenticationException e){
            throw new RuntimeException("Authentication failed"+ e.getMessage());
        }
    }

    @PostMapping("/refresh")
    public JwtAuthenticationDto refresh(@RequestBody RefreshTokenDto refreshTokenDto) throws  Exception{
        return userService.refreshToken(refreshTokenDto);
    }
}
