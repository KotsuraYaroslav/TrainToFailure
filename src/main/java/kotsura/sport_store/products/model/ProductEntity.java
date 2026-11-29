package kotsura.sport_store.products.model;

import java.math.BigDecimal;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Table(name="products")
@Entity
public class ProductEntity {
    @Id
    @Column(name="id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="name")
    private String name;

    @Column(name="price")
    private BigDecimal price;

    @Column(name="description")
    private String description;

    @Column(name="image")
    private String image;

    @ManyToOne
    @JoinColumn(name="category_id")
    private CategoryEntity category;

    @Column(name="rating")
    private float rating;

    @Column(name="stock_quantity")
    private int stockQuantity;

    public ProductEntity() {
    }

    public ProductEntity(Long id, String name, BigDecimal price, String description, String image, CategoryEntity category, float rating, int stockQuantity) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.description = description;
        this.image = image;
        this.category = category;
        this.rating = rating;
        this.stockQuantity = stockQuantity;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public CategoryEntity getCategory() {
        return category;
    }

    public void setCategory(CategoryEntity category) {
        this.category = category;
    }

    public float getRating() {
        return rating;
    }

    public void setRating(float rating) {
        this.rating = rating;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }
}
