package kotsura.sport_store.cart.api.dto;

public record CartItemRequestDto(
        Long productId,
        int quantity
) {
}
