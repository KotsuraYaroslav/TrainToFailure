package kotsura.sport_store.orders.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import kotsura.sport_store.orders.api.dto.OrderDto;
import kotsura.sport_store.orders.api.dto.OrderItemsDto;
import kotsura.sport_store.orders.api.dto.OrderStatus;
import kotsura.sport_store.orders.model.OrderEntity;
import kotsura.sport_store.orders.model.OrderItem;
import kotsura.sport_store.orders.repository.OrderRepository;
import kotsura.sport_store.products.model.ProductEntity;
import kotsura.sport_store.products.repository.ProductRepository;
import kotsura.sport_store.users.model.UserEntity;
import kotsura.sport_store.users.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private final OrderRepository repository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public OrderService(OrderRepository repository, UserRepository userRepository, ProductRepository productRepository){
        this.repository = repository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }


    public List<OrderDto> findAllOrders()  {
        List<OrderEntity> allEntities = repository.findAll();
        return allEntities.stream().map(this::toDomainOrder).toList();
    }

    @Transactional
    public OrderDto createNewOrder(OrderDto orderToCreate) {
        UserEntity currentUser = getCurrentAuthenticatedUser();

        if (orderToCreate.id() != null){
            throw new IllegalArgumentException("Id should be empty");
        }

        if (orderToCreate.status() != null){
            throw new IllegalArgumentException("Status should be empty");
        }

        List<OrderItem> items = toOrderItemAndDeductStock(orderToCreate.items());

        BigDecimal totalAmount = items.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        var entityToSave = new OrderEntity(
                null,
                currentUser.getId(),
                items,
                LocalDate.now(),
                totalAmount,
                OrderStatus.PENDING,
                orderToCreate.shippingAddress()
        );

        var savedEntity = repository.save(entityToSave);
        return toDomainOrder(savedEntity);
    }

    public OrderDto GetOrderByID(Long id) {
        OrderEntity orderEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No element with "+id+"ID"));

        return toDomainOrder(orderEntity);
    }

    public OrderDto updateOrder(Long id, OrderDto orderToUpdate) {
        if (!repository.existsById(id)){
            throw new NoSuchElementException("Order with such ID not found");
        }
        var orderEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No element with "+id+"ID"));
        if (orderEntity.getStatus() !=  OrderStatus.PENDING){
            throw new IllegalArgumentException("You cannot change order with such status");
        }
        var orderToSave = new OrderEntity(
                orderEntity.getId(),
                orderToUpdate.userID(),
                toOrderItem(orderToUpdate),
                orderToUpdate.orderDate(),
                orderToUpdate.totalAmount(),
                OrderStatus.PENDING,
                orderToUpdate.shippingAddress()
        );
        var updatedOrder = repository.save(orderToSave);
        return toDomainOrder(updatedOrder);
    }

    public void deleteOrder(Long id ) {
        if (!repository.existsById(id)){
            throw new NoSuchElementException("Order with such ID not found");
        }
        repository.deleteById(id);
    }
    // Перекладывает из БД формата в DTO формат для фронта
    public OrderDto toDomainOrder(OrderEntity order) {
        List<OrderItemsDto> itemsDto = order.getItems() == null
                ? List.of()
                : order.getItems().stream()
                .map(item -> {
                    Long productId = item.getProductId();
                    ProductEntity product = productId == null
                            ? null
                            : productRepository.findById(productId).orElse(null);

                    String productName = product != null ? product.getName() : "";
                    String imageUrl = product != null ? product.getImage() : "";

                    return new OrderItemsDto(
                            productId,
                            item.getQuantity(),
                            item.getPrice(),
                            productName,
                            imageUrl
                    );
                })
                .toList();

        return new OrderDto(
                order.getId(),
                order.getUserID(),
                itemsDto,
                order.getOrderDate(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getShippingAddress()
        );
    }

    // Перекладывает из DTO формата в Entity формат
    private List<OrderItem> toOrderItem(OrderDto orderDto) {
        if (orderDto.items() == null) {
            return List.of();
        }
        return orderDto.items().stream().map(dto -> {
            ProductEntity product = productRepository.findById(dto.productId()).orElseThrow(() -> new EntityNotFoundException("Product not found: " + dto.productId()));

            BigDecimal dbPrice = product.getPrice();
            return new OrderItem(null, dto.productId(), dto.quantity(), dbPrice);
        })
                .toList();
    }

    private List<OrderItem> toOrderItemAndDeductStock(List<OrderItemsDto> itemsDto) {
        return itemsDto.stream().map(dto -> {
            if (dto.productId() == null || dto.quantity() <= 0) {
                throw new IllegalArgumentException("Invalid productId or quantity");
            }

            ProductEntity product = productRepository.findById(dto.productId())
                    .orElseThrow(() -> new EntityNotFoundException("Product not found: " + dto.productId()));

            if (dto.quantity() > product.getStockQuantity()) {
                throw new IllegalArgumentException(
                        "Requested quantity (" + dto.quantity() + ") exceeds stock (" + product.getStockQuantity() +
                                ") for product ID: " + product.getId()
                );
            }

            product.setStockQuantity(product.getStockQuantity() - dto.quantity());
            productRepository.save(product);

            BigDecimal dbPrice = product.getPrice() != null ? product.getPrice() : BigDecimal.ZERO;
            return new OrderItem(null, dto.productId(), dto.quantity(), dbPrice);
        }).toList();
    }

    @Transactional
    public OrderDto cancelOrder(Long id) {
        var orderEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No element with "+id+"ID"));
        if(orderEntity.getStatus() == OrderStatus.CANCELLED ||
                orderEntity.getStatus() == OrderStatus.SUCCESSFUL){
            throw new IllegalStateException("You cannot cancel order with this status");
        }
        for (OrderItem item : orderEntity.getItems()){
            ProductEntity product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new EntityNotFoundException("Product not found"));

            product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
            productRepository.save(product);
        }

        orderEntity.setStatus(OrderStatus.valueOf("CANCELLED"));
        var cancelledOrder = repository.save(orderEntity);
        return toDomainOrder(cancelledOrder);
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
