package inventory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Registry đóng vai trò Factory động, loại bỏ hoàn toàn switch-case/hardcoded Map.
 * Tận dụng cơ chế Spring Boot để tự động nhận dạng các Bean và map với Bean Name tương ứng.
 */
@Component
public class ExportStrategyRegistry {

    // Spring tự động inject Map với Key là tên Bean (ví dụ: "ELECTRONICS") và Value là Bean Instance.
    private final Map<String, ExportStrategy> strategies;

    @Autowired
    public ExportStrategyRegistry(Map<String, ExportStrategy> strategies) {
        this.strategies = strategies;
    }

    /**
     * Tra cứu chiến lược xuất kho dựa trên tên danh mục sản phẩm (Bean Name).
     * 
     * @param categoryName tên danh mục sản phẩm (ví dụ: "ELECTRONICS")
     * @return ExportStrategy chiến lược tương ứng, hoặc null nếu không hỗ trợ
     */
    public ExportStrategy getStrategy(String categoryName) {
        if (categoryName == null) {
            return null;
        }
        return strategies.get(categoryName.toUpperCase());
    }
}
