package inventory;

/**
 * Interface chung định nghĩa chiến lược xuất kho cho từng loại sản phẩm.
 * Không cần getCategory() vì Spring Boot tự động định tuyến qua tên Bean (@Component).
 */
public interface ExportStrategy {

    /**
     * Thực thi các bước đóng gói, vận chuyển chuyên biệt cho sản phẩm.
     * 
     * @param product sản phẩm cần xuất
     * @param quantity số lượng xuất
     */
    void execute(Product product, int quantity);
}
