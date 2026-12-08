package kotsura.sport_store.users.service;

import jakarta.validation.Valid;
import kotsura.sport_store.orders.api.dto.OrderDto;
import kotsura.sport_store.orders.api.dto.OrderItemsDto;
import kotsura.sport_store.orders.model.OrderEntity;
import kotsura.sport_store.users.api.dto.UserLoginDto;
import kotsura.sport_store.users.api.dto.UserRegistrationDto;
import kotsura.sport_store.users.model.UserEntity;
import kotsura.sport_store.users.model.UserRole;
import kotsura.sport_store.users.repository.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class UserService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserRegistrationDto RegistrateUser(UserRegistrationDto userToRegistrate) {
        if (repository.findByEmail(userToRegistrate.email()).isPresent()){
            throw new RuntimeException("Email allready taken");
        }
        var userToSave = new UserEntity(
                null,
                userToRegistrate.name(),
                userToRegistrate.surname(),
                userToRegistrate.email(),
                UserRole.CUSTOMER,
                passwordEncoder.encode(userToRegistrate.password())
        );
        var registratedUser = repository.save(userToSave);
        return toDomainUser(registratedUser);

    }

    private UserRegistrationDto toDomainUser(UserEntity user){
        return new UserRegistrationDto(
                user.getId(),
                user.getName(),
                user.getSurname(),
                user.getEmail(),
                user.getPassword()
        );
    }

    public UserLoginDto LoginUser(@Valid UserLoginDto userToLogin) {
        UserEntity user = repository.findByEmail(userToLogin.email())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        if (!passwordEncoder.matches(userToLogin.password(), user.getPassword())){
            throw new BadCredentialsException("Incorrect password");

        }
    }
}
