package kotsura.sport_store.cart.api.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartResponseDto(
        List<CartItemDetailsDto> items,
        BigDecimal totalAmount
) {
    public record CartItemDetailsDto(
            Long productId,
            String name,
            BigDecimal price,
            int quantity
            ){
    }
}
