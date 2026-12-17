package kotsura.sport_store.cart.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CartItemRequestDto(
        @NotNull Long productId,
        @Min(0) int quantity
) {
}
