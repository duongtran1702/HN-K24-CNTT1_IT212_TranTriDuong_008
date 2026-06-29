package inventory;

/**
 * POJO biểu diễn Phiếu xuất kho (ExportTicket) được sinh ra sau khi xuất kho thành công.
 */
public class ExportTicket {
    private String productId;
    private int quantity;
    private String status;

    public ExportTicket() {
    }

    public ExportTicket(String productId, int quantity, String status) {
        this.productId = productId;
        this.quantity = quantity;
        this.status = status;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
