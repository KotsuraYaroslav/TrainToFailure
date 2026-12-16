package kotsura.sport_store.payment.api;

public record CheckoutSessionResponse(
        String sessionId,
        String sessionUrl,
        String status,
        String message
) {
}
