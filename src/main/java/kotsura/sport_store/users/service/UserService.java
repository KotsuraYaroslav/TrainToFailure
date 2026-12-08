package kotsura.sport_store.users.service;

import jakarta.validation.Valid;
import kotsura.sport_store.orders.api.dto.OrderDto;
import kotsura.sport_store.orders.api.dto.OrderItemsDto;
import kotsura.sport_store.orders.model.OrderEntity;
import kotsura.sport_store.orders.repository.OrderRepository;
import kotsura.sport_store.orders.service.OrderService;
import kotsura.sport_store.security.JwtService;
import kotsura.sport_store.security.dto.JwtAuthenticationDto;
import kotsura.sport_store.users.api.dto.RefreshTokenDto;
import kotsura.sport_store.users.api.dto.UserDto;
import kotsura.sport_store.users.api.dto.UserLoginDto;
import kotsura.sport_store.users.api.dto.UserRegistrationDto;
import kotsura.sport_store.users.model.UserEntity;
import kotsura.sport_store.users.model.UserRole;
import kotsura.sport_store.users.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.datasource.UserCredentialsDataSourceAdapter;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class UserService {
    private final UserRepository repository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OrderService orderService;

    public UserService(UserRepository repository, OrderRepository orderRepository, PasswordEncoder passwordEncoder, JwtService jwtService, OrderService orderService) {
        this.repository = repository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.orderService = orderService;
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
                passwordEncoder.encode(userToRegistrate.password()),
                userToRegistrate.adress()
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
                user.getPassword(),
                user.getAdress()
        );
    }
//
//    public UserLoginDto LoginUser(@Valid UserLoginDto userToLogin) {
//        UserEntity user = repository.findByEmail(userToLogin.email())
//                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
//
//        if (!passwordEncoder.matches(userToLogin.password(), user.getPassword())){
//            throw new BadCredentialsException("Incorrect password");
//
//        }
//    }

    public JwtAuthenticationDto login(UserLoginDto userToLogin){
        UserEntity user = repository.findByEmail(userToLogin.email())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        if (!passwordEncoder.matches(userToLogin.password(), user.getPassword())) {
            throw  new BadCredentialsException("Incorrect password");
        }
        return jwtService.generateAuthToken(user.getEmail());
    }

    public JwtAuthenticationDto refreshToken(RefreshTokenDto refreshTokenDto){
        String refreshToken = refreshTokenDto.refreshToken();
        if (refreshToken != null && jwtService.validateJwtToken(refreshToken)){
            String email = jwtService.getEmailFromToken(refreshToken);

            UserEntity user = repository.findByEmail(email)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found"));

            return jwtService.refreshBaseToken(user.getEmail(), refreshToken);
        }
        throw new BadCredentialsException("Invalid refresh token");
    }


    public UserDto getUserAccount() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UserEntity user = repository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        List<OrderEntity> orders = orderRepository.findByUserID(user.getId());
        List<OrderDto> orderDtos = orders.stream()
                .map(orderService::toDomainOrder)
                .toList();
        return new UserDto(
                user.getName(),
                user.getSurname(),
                user.getEmail(),
                user.getAdress(),
                orderDtos
        );
    }
}
