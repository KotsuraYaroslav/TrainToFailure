package kotsura.sport_store.products.repository;

import kotsura.sport_store.orders.model.OrderEntity;
import kotsura.sport_store.products.model.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<ProductEntity, Long>{
}

