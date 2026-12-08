package kotsura.sport_store.products.api.dto;
import kotsura.sport_store.products.model.CategoryEntity;

import java.math.BigDecimal;

public record ProductDto (
    Long id,
    String name,
    BigDecimal price,
    String description,
    String image,
    CategoryDto category,
    float rating,
    int stockQuantity
){
}
