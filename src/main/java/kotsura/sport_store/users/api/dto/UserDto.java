package kotsura.sport_store.users.api.dto;

import kotsura.sport_store.orders.api.dto.OrderDto;

import java.util.List;

public record UserDto(
        String name,
        String surname,
        String email,
        String address,
        List<OrderDto> orders
) {
}
