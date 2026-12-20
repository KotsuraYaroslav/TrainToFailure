package kotsura.sport_store.users.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserRegistrationDto(
        Long id,
        @NotBlank(message = "Ім'я не може бути порожнім")
        @Size(min = 2, max = 50, message = "Ім'я має містити від 2 до 50 символів")
        @Pattern(
                regexp = "^[\\p{L}]+(?:[ '-][\\p{L}]+)*$",
                message = "Ім'я може містити лише літери, пробіл або дефіс"
        )
        String name,

        @NotBlank(message = "Прізвище не може бути порожнім")
        @Size(min = 2, max = 50, message = "Прізвище має містити від 2 до 50 символів")
        @Pattern(
                regexp = "^[\\p{L}]+(?:[ '-][\\p{L}]+)*$",
                message = "Прізвище може містити лише літери, пробіл або дефіс"
        )
        String surname,

        @NotBlank(message = "Email не може бути порожнім")
        @Email(message = "Некоректний формат email")
        @Pattern(
                regexp = "^[A-Za-z][A-Za-z0-9._%+-]*@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
                message = "Email має починатися з літери та містити коректний домен"
        )
        String email,

        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank
        @Size(min=8, message = "Пароль повинен бути довше ніж 6 символів")
        String password,

        @NotBlank
        String adress
) {

}
