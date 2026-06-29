package inventory;

import org.springframework.stereotype.Component;

/**
 * Chiến lược xuất kho chuyên biệt cho Hóa chất độc hại (HAZARDOUS_CHEMICALS).
 * Được đăng ký tự động vào Spring Context với Bean Name là "HAZARDOUS_CHEMICALS".
 */
@Component("HAZARDOUS_CHEMICALS")
public class HazardousChemicalsExportStrategy implements ExportStrategy {

    @Override
    public void execute(Product product, int quantity) {
        System.out.println("Applying hazard labeling...");
        System.out.println("Ensuring airtight containment...");
    }
}
