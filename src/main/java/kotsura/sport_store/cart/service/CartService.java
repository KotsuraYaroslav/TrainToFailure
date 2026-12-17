package kotsura.sport_store.cart.service;

import jakarta.persistence.EntityNotFoundException;
import kotsura.sport_store.cart.api.dto.CartItemRequestDto;
import kotsura.sport_store.cart.api.dto.CartResponseDto;
import kotsura.sport_store.products.model.ProductEntity;
import kotsura.sport_store.products.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartService {

    private final ProductRepository productRepository;

    public CartService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public CartResponseDto getCartDetails(List<CartItemRequestDto> cartItems) {
        if (cartItems == null || cartItems.isEmpty()) {
            return new CartResponseDto(List.of(), BigDecimal.ZERO);
        }

        List<CartResponseDto.CartItemDetailsDto> detailsList = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItemRequestDto item : cartItems) {
            if (item == null || item.productId() == null) {
                throw new IllegalArgumentException("Product ID must not be null");
            }
            if (item.quantity() <= 0) {
                throw new IllegalArgumentException("Quantity must be greater than 0 for product ID: " + item.productId());
            }

            ProductEntity product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new EntityNotFoundException("Product not found"));

            if (item.quantity() > product.getStockQuantity()) {
                throw new IllegalArgumentException(
                        "Requested quantity (" + item.quantity() + ") exceeds stock (" + product.getStockQuantity() +
                                ") for product ID: " + product.getId()
                );
            }

            BigDecimal price = product.getPrice() != null ? product.getPrice() : BigDecimal.ZERO;

            detailsList.add(new CartResponseDto.CartItemDetailsDto(
                    product.getId(),
                    product.getName(),
                    price,
                    item.quantity()
            ));

            BigDecimal itemTotal = price.multiply(BigDecimal.valueOf(item.quantity()));
            totalAmount = totalAmount.add(itemTotal);
        }

        return new CartResponseDto(detailsList, totalAmount);
    }
}