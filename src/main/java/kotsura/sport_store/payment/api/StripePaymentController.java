package kotsura.sport_store.payment;

import kotsura.sport_store.payment.service.StripePaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/payments/stripe")
public class StripePaymentController {
    private final StripePaymentService stripePaymentService;

    public StripePaymentController(StripePaymentService stripePaymentService) {
        this.stripePaymentService = stripePaymentService;
    }

    @PostMapping("/checkout-session/{orderId}")
    public ResponseEntity> createSession(@PathVariable Long orderId) {
        String url = stripePaymentService.createCheckoutSessionUrl(orderId);
        return ResponseEntity.ok(Map.of("url", url));
    }
}
