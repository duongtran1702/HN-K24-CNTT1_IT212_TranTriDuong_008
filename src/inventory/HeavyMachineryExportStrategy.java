package inventory;

import org.springframework.stereotype.Component;

/**
 * Chiến lược xuất kho chuyên biệt cho Máy móc hạng nặng (HEAVY_MACHINERY).
 * Được đăng ký tự động vào Spring Context với Bean Name là "HEAVY_MACHINERY".
 */
@Component("HEAVY_MACHINERY")
public class HeavyMachineryExportStrategy implements ExportStrategy {

    @Override
    public void execute(Product product, int quantity) {
        System.out.println("Booking forklift and heavy cargo truck...");
        System.out.println("Purchasing additional transit insurance...");
    }
}
