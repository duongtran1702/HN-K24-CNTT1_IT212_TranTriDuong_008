package inventory;

/**
 * Wrapper chứa kết quả xuất kho của từng phần tử trong lô xuất hàng kiên cường.
 * Hỗ trợ phân biệt giao dịch thành công/thất bại mà không làm dừng luồng xử lý hàng loạt.
 */
public class BulkExportResult {
    private String productId;
    private ExportTicket ticket;
    private boolean success;
    private String errorMessage;

    public BulkExportResult() {
    }

    /**
     * Constructor dùng cho trường hợp thành công.
     */
    public BulkExportResult(ExportTicket ticket) {
        if (ticket != null) {
            this.productId = ticket.getProductId();
        }
        this.ticket = ticket;
        this.success = true;
    }

    /**
     * Constructor dùng cho trường hợp thất bại.
     */
    public BulkExportResult(String productId, String errorMessage) {
        this.productId = productId;
        this.success = false;
        this.errorMessage = errorMessage;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public ExportTicket getTicket() {
        return ticket;
    }

    public void setTicket(ExportTicket ticket) {
        this.ticket = ticket;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
