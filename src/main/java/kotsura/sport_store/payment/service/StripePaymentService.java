package kotsura.sport_store.payment.service;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import jakarta.persistence.EntityNotFoundException;
import kotsura.sport_store.orders.api.dto.OrderStatus;
import kotsura.sport_store.orders.model.OrderEntity;
import kotsura.sport_store.orders.repository.OrderRepository;
import kotsura.sport_store.payment.api.StripePaymentController;
import kotsura.sport_store.payment.api.dto.CheckoutSessionResponse;
import kotsura.sport_store.users.model.UserEntity;
import kotsura.sport_store.users.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class StripePaymentService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    public static final Logger log = LoggerFactory.getLogger(StripePaymentService.class);

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${app.stripe.currency:uah}")
    private String currency;

    @Value("${stripe.webhook.secret}")
    private String webhookSecret;

    public StripePaymentService(OrderRepository orderRepository, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    public CheckoutSessionResponse createCheckoutSession(Long orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Order not found: " + orderId));

        UserEntity currentUser = getCurrentAuthenticatedUser();
        if (!currentUser.getId().equals(order.getUserID())) {
            throw new AccessDeniedException("Order #" + orderId + " does not belong to current user");
        }

        if (order.getStatus() == OrderStatus.SUCCESSFUL) {
            throw new IllegalStateException("Order is already paid: " + orderId);
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Cannot pay cancelled order: " + orderId);
        }
        if (order.getTotalAmount() == null || order.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Order totalAmount must be greater than zero");
        }

        long unitAmountMinor = order.getTotalAmount()
                .multiply(BigDecimal.valueOf(100))
                .longValueExact();

        SessionCreateParams.LineItem.PriceData.ProductData productData =
                SessionCreateParams.LineItem.PriceData.ProductData.builder()
                        .setName("Order #" + order.getId())
                        .build();

        SessionCreateParams.LineItem.PriceData priceData =
                SessionCreateParams.LineItem.PriceData.builder()
                        .setCurrency(currency.toLowerCase())
                        .setUnitAmount(unitAmountMinor)
                        .setProductData(productData)
                        .build();

        SessionCreateParams.LineItem lineItem =
                SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(priceData)
                        .build();

        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(baseUrl + "/account?payment=success&orderId=" + order.getId())
                .setCancelUrl(baseUrl + "/cart?payment=cancel&orderId=" + order.getId())
                .putMetadata("orderId", String.valueOf(order.getId()))
                .addLineItem(lineItem)
                .build();

        try {
            Session session = Session.create(params);
            return new CheckoutSessionResponse(
                    session.getId(),
                    session.getUrl(),
                    "SUCCESS",
                    "Checkout session created"
            );
        } catch (StripeException e) {
            throw new IllegalStateException("Failed to create Stripe checkout session: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void handleWebhookEvent(String payload, String sigHeader) {
        Event event;
        try {
            event = Webhook.constructEvent(payload, sigHeader, webhookSecret);
        } catch (SignatureVerificationException e) {
            throw new IllegalArgumentException("Invalid Stripe webhook signature", e);
        }
        log.info("Webhook event received: " + event.getType());

        if ("checkout.session.completed".equals(event.getType())) {
            Session session = (Session) event.getDataObjectDeserializer()
                    .getObject()
                    .orElseThrow(() -> new IllegalStateException("Failed to deserialize Stripe Session"));

            String orderIdRaw = session.getMetadata() != null ? session.getMetadata().get("orderId") : null;
            if (orderIdRaw == null) {
                throw new IllegalStateException("Missing orderId in Stripe session metadata");
            }

            Long orderId = Long.valueOf(orderIdRaw);
            OrderEntity order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new EntityNotFoundException("Order not found: " + orderId));

            if (order.getStatus() != OrderStatus.APPROVED) {
                order.setStatus(OrderStatus.APPROVED);
                orderRepository.save(order);
            }
        }
    }

    private UserEntity getCurrentAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new AccessDeniedException("User is not authenticated");
        }
        return userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + auth.getName()));
    }
}