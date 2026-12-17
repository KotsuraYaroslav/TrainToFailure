package kotsura.sport_store.payment.api;


import kotsura.sport_store.payment.api.dto.CheckoutSessionResponse;
import kotsura.sport_store.payment.service.StripePaymentService;
import kotsura.sport_store.products.api.ProductController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments/stripe")
public class StripePaymentController {

    private final StripePaymentService stripePaymentService;
    public static final Logger log = LoggerFactory.getLogger(StripePaymentController.class);

    public StripePaymentController(StripePaymentService stripePaymentService) {
        this.stripePaymentService = stripePaymentService;
    }

    @PostMapping("/checkout-session/{orderId}")
    public ResponseEntity<CheckoutSessionResponse> createSession(@PathVariable Long orderId) {
        CheckoutSessionResponse response = stripePaymentService.createCheckoutSession(orderId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> handleWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String sigHeader) {
        stripePaymentService.handleWebhookEvent(payload, sigHeader);
        return ResponseEntity.noContent().build();
    }
}