package inventory;

import org.springframework.stereotype.Component;

/**
 * Chiến lược xuất kho chuyên biệt cho sản phẩm Điện tử (ELECTRONICS).
 * Được đăng ký tự động vào Spring Context với Bean Name là "ELECTRONICS".
 */
@Component("ELECTRONICS")
public class ElectronicsExportStrategy implements ExportStrategy {

    @Override
    public void execute(Product product, int quantity) {
        System.out.println("Applying anti-static packaging...");
        System.out.println("Scanning IMEI/Serial numbers...");
    }
}
