package kotsura.sport_store.security;

import kotsura.sport_store.security.jwt.JwtFIlter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtFIlter jwtFIlter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/media/**", "/js/**").permitAll()
                        .requestMatchers("/",
                                "/catalog",
                                "/login",
                                "/privacy",
                                "/terms",
                                "/accessibility",
                                "/account",
                                "/products",
                                "/products/**",
                                "/product",
                                "/product/**",
                                "/cart",
                                "/cart/**",
                                "/checkout",
                                "/api/cart/calculate",
                                "/cart/calculate",
                                "/api/cart/**",
                                "/api/checkout",
                                "/api/orders",
                                "/api/payments/stripe/checkout-session/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/user/login", "/user/register", "/user/refresh", "/api/payments/stripe/webhook").permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                )
                .addFilterBefore(jwtFIlter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}