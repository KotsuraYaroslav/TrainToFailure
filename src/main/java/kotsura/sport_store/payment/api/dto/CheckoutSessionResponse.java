package kotsura.sport_store.payment.api.dto;

public record CheckoutSessionResponse(
        String sessionId,
        String sessionUrl,
        String status,
        String message
) {
}
