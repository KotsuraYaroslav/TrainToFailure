package kotsura.sport_store.orders.repository;


import kotsura.sport_store.orders.model.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
}
