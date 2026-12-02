package kotsura.sport_store.orders.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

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
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private final OrderRepository repository;
    private final ProductRepository productRepository;

    public OrderService(OrderRepository repository, ProductRepository productRepository){
        this.repository = repository;
        this.productRepository = productRepository;
    }


    public List<OrderDto> findAllOrders()  {
        List<OrderEntity> allEntities = repository.findAll();
        return allEntities.stream().map(this::toDomainOrder).toList();
    }

    public OrderDto createNewOrder(OrderDto orderToCreate) {
        if (orderToCreate.id() != null){
            throw new IllegalArgumentException("Id should be empty");
        }

        if (orderToCreate.status() != null){
            throw new IllegalArgumentException("Status should be empty");
        }
        var entityToSave = new OrderEntity(
                null,
                orderToCreate.userID(),
                toOrderItem(orderToCreate),
                orderToCreate.orderDate(),
                orderToCreate.totalAmount(),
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
    private OrderDto toDomainOrder(OrderEntity order){
        List<OrderItemsDto> itemsDto = order.getItems().stream()
                .map(item -> new OrderItemsDto(
                        item.getProductId(),
                        item.getQuantity(),
                        item.getPrice()
                ))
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
    private List<OrderItem> toOrderItem(OrderDto orderDto){
        List<OrderItem> orderItems = orderDto.items().stream()
                .map(dto -> new OrderItem(
                        null,
                        dto.productId(),
                        dto.quantity(),
                        dto.price()
                ))
                .toList();
        return orderItems;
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
}
