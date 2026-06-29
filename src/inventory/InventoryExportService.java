package inventory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service xử lý nghiệp vụ xuất kho đã được tối ưu hóa cấp Enterprise.
 * Khắc phục hoàn toàn lỗi OCP ở Factory bằng cách sử dụng ExportStrategyRegistry 
 * và xử lý triệt để bài toán Toàn vẹn dữ liệu trong Stream hàng loạt.
 */
@Service
public class InventoryExportService {

    private final ExportStrategyRegistry strategyRegistry;

    /**
     * Constructor Injection để tiêm Registry chiến lược.
     */
    @Autowired
    public InventoryExportService(ExportStrategyRegistry strategyRegistry) {
        this.strategyRegistry = strategyRegistry;
    }

    /**
     * Xử lý xuất kho cho một sản phẩm đơn lẻ.
     * 
     * @param product sản phẩm cần xuất
     * @param quantity số lượng xuất
     * @param productCategory danh mục sản phẩm dưới dạng chuỗi String
     * @return ExportTicket phiếu xuất kho thành công
     */
    public ExportTicket processExport(Product product, int quantity, String productCategory) {
        // Kiểm tra đối tượng đầu vào
        if (product == null) {
            throw new RuntimeException("Product cannot be null");
        }

        // 1. Kiểm tra tồn kho trước khi thực hiện xuất kho
        if (product.getStockQuantity() < quantity) {
            throw new RuntimeException("Insufficient stock in warehouse for product: " + product.getName());
        }

        System.out.println("Initiating export process for: " + product.getName());

        // 2. Tra cứu chiến lược động từ Registry (Tự động tiêm Map theo Bean Name)
        ExportStrategy strategy = strategyRegistry.getStrategy(productCategory);
        if (strategy == null) {
            throw new RuntimeException("Product category not supported for export: " + productCategory);
        }

        // 3. Thực thi chiến lược xuất kho chuyên biệt
        strategy.execute(product, quantity);

        // 4. Trừ số lượng tồn kho
        product.setStockQuantity(product.getStockQuantity() - quantity);

        return new ExportTicket(product.getId(), quantity, "READY_FOR_DISPATCH");
    }

    /**
     * THÀNH PHẦN 1: Xuất kho hàng loạt Nguyên tử (Atomic) kết hợp Transactional.
     * Nếu bất kỳ yêu cầu nào thất bại, toàn bộ giao dịch sẽ bị rollback, 
     * giải quyết triệt để lỗi bất nhất dữ liệu (Inconsistent State).
     * 
     * @param requests danh sách các yêu cầu xuất kho
     * @return danh sách các phiếu xuất kho được tạo ra tương ứng
     */
    @Transactional(rollbackFor = Exception.class)
    public List<ExportTicket> processBulkExport(List<ExportRequest> requests) {
        if (requests == null) {
            return Collections.emptyList();
        }

        return requests.stream()
                .map(req -> {
                    String categoryStr = (req.getProductCategory() != null) ? req.getProductCategory().name() : null;
                    return processExport(req.getProduct(), req.getQuantity(), categoryStr);
                })
                .collect(Collectors.toList());
    }

    /**
     * THÀNH PHẦN 2: Xuất kho hàng loạt Kiên cường (Resilient).
     * Sử dụng Stream API kết hợp bọc try-catch tinh tế ở tầng map,
     * trả về danh sách BulkExportResult (chứa thông tin Success/Failure),
     * chứng minh luồng Stream có thể bỏ qua phần tử lỗi để tiếp tục xử lý phần tử hợp lệ.
     * 
     * @param requests danh sách các yêu cầu xuất kho
     * @return danh sách kết quả chứa thông tin thành công/thất bại tương ứng
     */
    public List<BulkExportResult> processBulkExportResilient(List<ExportRequest> requests) {
        if (requests == null) {
            return Collections.emptyList();
        }

        return requests.stream()
                .map(req -> {
                    String productId = (req.getProduct() != null) ? req.getProduct().getId() : "UNKNOWN";
                    try {
                        String categoryStr = (req.getProductCategory() != null) ? req.getProductCategory().name() : null;
                        ExportTicket ticket = processExport(req.getProduct(), req.getQuantity(), categoryStr);
                        return new BulkExportResult(ticket);
                    } catch (Exception e) {
                        System.err.println("Failed to export product [" + productId + "]: " + e.getMessage());
                        return new BulkExportResult(productId, e.getMessage());
                    }
                })
                .collect(Collectors.toList());
    }
}
