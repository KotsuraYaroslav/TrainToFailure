package kotsura.sport_store.orders.api.dto;

import java.math.BigDecimal;

public record OrderItemsDto(
        Long productId,
        int quantity,
        BigDecimal price,
        String productName,
        String imageUrl
) {
}