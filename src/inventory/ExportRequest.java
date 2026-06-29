package inventory;

/**
 * POJO biểu diễn Yêu cầu xuất kho (ExportRequest) chứa thông tin sản phẩm cần xuất.
 */
public class ExportRequest {
    private Product product;
    private int quantity;
    private ProductCategory productCategory;

    public ExportRequest() {
    }

    public ExportRequest(Product product, int quantity, ProductCategory productCategory) {
        this.product = product;
        this.quantity = quantity;
        this.productCategory = productCategory;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public ProductCategory getProductCategory() {
        return productCategory;
    }

    public void setProductCategory(ProductCategory productCategory) {
        this.productCategory = productCategory;
    }
}
