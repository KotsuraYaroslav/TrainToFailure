package kotsura.sport_store.users.api;

import jakarta.validation.Valid;
import kotsura.sport_store.orders.api.dto.OrderDto;
import kotsura.sport_store.users.api.dto.UserDto;
import kotsura.sport_store.users.api.dto.UserLoginDto;
import kotsura.sport_store.users.api.dto.UserRegistrationDto;
import kotsura.sport_store.users.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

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

    @GetMapping("")
    public ResponseEntity<UserDto> getAccount(
    ) {
        log.info("Log called method getAccount");
        return ResponseEntity.ok(userService.getUserAccount());
    }
}
