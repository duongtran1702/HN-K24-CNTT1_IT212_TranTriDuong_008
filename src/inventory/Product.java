package inventory;

/**
 * POJO biểu diễn thực thể Sản phẩm (Product) chứa thông tin tồn kho.
 */
public class Product {
    private String id;
    private String name;
    private int stockQuantity;

    public Product() {
    }

    public Product(String id, String name, int stockQuantity) {
        this.id = id;
        this.name = name;
        this.stockQuantity = stockQuantity;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }
}
