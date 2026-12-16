package kotsura.sport_store.payment;

import kotsura.sport_store.orders.repository.OrderRepository;
import org.springframework.stereotype.Service;

@Service
public class StripePaymentService {

    private final OrderRepository orderRepository;

    @Value("${stripe.secret.key}")
    private String secretKey;

    @Value("${app.base-url}")
    private String baseUrl;

    public StripePaymentService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public String createCheckoutSession(Long orderId) throws StripeException {
        Stripe.apiKey = secretKey;

        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Order not found: " + orderId));

        long unitAmountMinor = order.getTotalAmount()
                .multiply(BigDecimal.valueOf(100))
                .longValueExact();

        SessionCreateParams.LineItem.PriceData.ProductData productData =
                SessionCreateParams.LineItem.PriceData.ProductData.builder()
                        .setName("Замовлення #" + order.getId())
                        .build();

        SessionCreateParams.LineItem.PriceData priceData =
                SessionCreateParams.LineItem.PriceData.builder()
                        .setCurrency("uah") // проверь, поддерживает ли твой Stripe-аккаунт "uah" в тестовом режиме, иначе используй "usd" или "eur"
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

        Session session = Session.create(params);
        return session.getUrl();
    }
}