package kotsura.sport_store.users.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRegistrationDto(
        Long id,
        @NotBlank
        String name,

        @NotBlank
        String surname,

        @NotBlank
        @Email
        String email,

        @JsonIgnore
        @NotBlank
        @Size(min=6, message = "Пароль повинен бути довше ніж 6 символів")
        String password
) {

}
