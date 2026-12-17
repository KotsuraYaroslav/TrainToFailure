package kotsura.sport_store.products.api;
import kotsura.sport_store.orders.api.OrderController;
import kotsura.sport_store.orders.api.dto.OrderDto;
import kotsura.sport_store.products.api.dto.ProductDto;
import kotsura.sport_store.products.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;


@RestController
@RequestMapping("/products")
public class ProductController {
    private final ProductService productService;
    public static final Logger log = LoggerFactory.getLogger(ProductController.class);

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping()
    public ResponseEntity<List<ProductDto>> GetAllProducts(){
        log.info("Log called method GetAllProducts");
        return ResponseEntity.ok(productService.findAllProducts());
    }

    @GetMapping("{id}")
    public ResponseEntity<ProductDto> GetProductByID(
            @PathVariable("id") Long id
    ) {
        log.info("Log called method GetProductByID");
        try {
            return ResponseEntity.status(HttpStatus.OK)
                    .body(productService.GetProductByID(id));
        } catch (NoSuchElementException e){
            return ResponseEntity.status(404 ).build();
        }
    }



}
