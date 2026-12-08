package kotsura.sport_store.users.api;

import jakarta.validation.Valid;
import kotsura.sport_store.users.api.dto.UserLoginDto;
import kotsura.sport_store.users.api.dto.UserRegistrationDto;
import kotsura.sport_store.users.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/user")
public class UserController {
    private final UserService userService;

    public static final Logger log = LoggerFactory.getLogger(UserController.class);
    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("register")
    public ResponseEntity<UserRegistrationDto> Register(
            @Valid
            @RequestBody UserRegistrationDto userToRegistrate
    ){
        log.info("Log called method Register");
        return ResponseEntity.ok(userService.RegistrateUser(userToRegistrate));
    }
    @PostMapping("login")
    public ResponseEntity<UserLoginDto> Login(
            @Valid
            @RequestBody UserLoginDto userToLogin
    ){
        log.info("Log called method Register");
        return ResponseEntity.ok(userService.LoginUser(userToLogin));
    }

}
