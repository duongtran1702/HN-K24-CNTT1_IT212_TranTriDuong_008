package inventory;

import org.springframework.stereotype.Component;

/**
 * Chiến lược xuất kho chuyên biệt cho Thực phẩm dễ hỏng (PERISHABLE_FOOD).
 * Được đăng ký tự động vào Spring Context với Bean Name là "PERISHABLE_FOOD".
 */
@Component("PERISHABLE_FOOD")
public class PerishableFoodExportStrategy implements ExportStrategy {

    @Override
    public void execute(Product product, int quantity) {
        System.out.println("Checking expiration dates...");
        System.out.println("Packing with dry ice and thermal insulation...");
        System.out.println("Booking fast-track cold chain transport...");
    }
}
