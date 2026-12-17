package kotsura.sport_store.products.service;

import jakarta.persistence.EntityNotFoundException;
import kotsura.sport_store.products.api.dto.CategoryDto;
import kotsura.sport_store.products.api.dto.ProductDto;
import kotsura.sport_store.products.model.ProductEntity;
import kotsura.sport_store.products.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductService {
    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<ProductDto> findAllProducts()  {
        List<ProductEntity> allEntities = repository.findAll();
        return allEntities.stream().map(this::toDomainProduct).toList();
    }


    public ProductDto GetProductByID(Long id) {
        ProductEntity productEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No element with "+id+"ID"));
        return toDomainProduct(productEntity);
    }

    // Перекладывает из БД формата в DTO формат для фронта
    private ProductDto toDomainProduct(ProductEntity product){
        CategoryDto categoryDto = null;
        if (product.getCategory() != null) {
            categoryDto = new CategoryDto(
                    product.getCategory().getId(),
                    product.getCategory().getName(),
                    product.getCategory().getSlug()
            );
        }
        return new ProductDto(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getDescription(),
                product.getImage(),
                categoryDto,
                product.getRating(),
                product.getStockQuantity()
        );
    }
}
