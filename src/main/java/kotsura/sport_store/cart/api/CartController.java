package kotsura.sport_store.cart.api;

import kotsura.sport_store.cart.api.dto.CartItemRequestDto;
import kotsura.sport_store.cart.api.dto.CartResponseDto;
import kotsura.sport_store.cart.service.CartService;
import kotsura.sport_store.orders.api.OrderController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/cart")
public class CartController {
    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    private final CartService cartService;
    public static final Logger log = LoggerFactory.getLogger(OrderController.class);

    @PostMapping("/calculate")
    public ResponseEntity<CartResponseDto> calculate(@RequestBody List<CartItemRequestDto> cartItems) {
        return ResponseEntity.ok(cartService.getCartDetails(cartItems));
    }
}
