package kotsura.sport_store.orders.api.dto;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderDto(
        Long id,
        Long userID,
        List<OrderItemsDto> items,
        LocalDate orderDate,
        BigDecimal totalAmount,
        OrderStatus status,
        String shippingAddress
) {
}
