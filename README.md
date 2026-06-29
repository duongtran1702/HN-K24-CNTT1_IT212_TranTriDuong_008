# BÁO CÁO BÀI THI HACKATHON AI - ĐỀ DE008

*   **Thí sinh:** Trần Trí Dương
*   **Mã số sinh viên:** PTIT1702
*   **Đề thi:** DE008 (Quản lý kho hàng & Bảo mật & Thiết kế HealthCare Plus)

---

## PHẦN 1: TÁI CẤU TRÚC HỆ THỐNG ĐỂ DỄ MỞ RỘNG (INVENTORY EXPORT)

### 1. Mục tiêu kỹ thuật & Giải pháp kiến trúc
*   **Vấn đề:** Lớp `InventoryExportService` cũ sử dụng chuỗi lệnh `if-else` lồng nhau kiểm tra giá trị `String` của danh mục sản phẩm, vi phạm nghiêm trọng nguyên lý **Open/Closed Principle (OCP)** của SOLID. Khi thêm loại hàng mới, bắt buộc phải sửa trực tiếp mã nguồn của Service.
*   **Giải pháp:**
    *   **Strategy Pattern:** Tách biệt logic đóng gói và xử lý chuyên biệt cho từng danh mục sản phẩm (`ELECTRONICS`, `PERISHABLE_FOOD`, `HEAVY_MACHINERY`, `HAZARDOUS_CHEMICALS`) thành các lớp chiến lược độc lập cùng triển khai interface chung [ExportStrategy](file:///d:/hakathon_it212/src/inventory/ExportStrategy.java).
    *   **Spring Bean Map Registry (Dynamic Factory):** Xây dựng lớp [ExportStrategyRegistry](file:///d:/hakathon_it212/src/inventory/ExportStrategyRegistry.java) sử dụng Constructor Injection để tự động gom toàn bộ các bean triển khai `ExportStrategy` vào một `Map<String, ExportStrategy>` dựa trên tên bean được định nghĩa tại `@Component("TEN_CATEGORIES")`. Tránh hoàn toàn việc hardcode khởi tạo hoặc switch-case.
    *   **Java Streams & Transactional (Data Integrity):**
        *   Hàm `processBulkExport` đi kèm `@Transactional` đảm bảo tính nguyên tử (Atomic) - tự động rollback toàn bộ mẻ xuất nếu một phần tử gặp sự cố, loại bỏ lỗi bất nhất dữ liệu (Inconsistent State).
        *   Hàm `processBulkExportResilient` sử dụng luồng Stream kết hợp try-catch nội bộ để bắt các ngoại lệ của từng phần tử lỗi, tiếp tục thực thi các phần tử hợp lệ còn lại và trả về kết quả thông qua đối tượng bọc [BulkExportResult](file:///d:/hakathon_it212/src/inventory/BulkExportResult.java).

### 2. Phân tích lỗi thiết kế của AI & Giải pháp khắc phục

#### Các điểm lỗi / chưa tối ưu ở phiên bản đầu tiên
*   **Lỗi 1 (Dịch chuyển điểm vi phạm OCP - Hardcoded Factory):** Lần đầu sinh mã, các mô hình AI thường tạo ra một lớp Factory hoặc Registry thủ công, sử dụng cấu trúc `switch-case` hoặc tự tạo Map tĩnh bằng cách thủ công gọi từ khóa `new` (ví dụ: `new ElectronicsExportStrategy()`). Điều này vô tình chuyển "vùng vi phạm OCP" từ Service sang Factory, khiến hệ thống vẫn phải sửa code Factory khi thêm Category mới.
*   **Lỗi 2 (Bất nhất trạng thái bộ nhớ RAM khi xử lý hàng loạt):** Hàm `processBulkExport` sử dụng luồng Stream API thô sơ, ánh xạ trực tiếp `processExport`. Khi một phần tử ở giữa danh sách bị lỗi (ví dụ: thiếu hàng), toàn bộ luồng bị dừng và ném ngoại lệ đột ngột. Hệ quả là các sản phẩm trước đó đã bị trừ kho trong RAM không thể rollback, gây ra tình trạng bất nhất dữ liệu kho nghiêm trọng.

#### Cách sinh viên chỉnh sửa và khắc phục
*   **Khắc phục Lỗi 1:** Thay vì hardcode Map hoặc switch-case, sinh viên sử dụng cơ chế **Dependency Injection (DI)** của Spring Boot. Inject trực tiếp `Map<String, ExportStrategy> strategies` vào Constructor của [ExportStrategyRegistry](file:///d:/hakathon_it212/src/inventory/ExportStrategyRegistry.java). Tên bean cấu hình tại `@Component("TEN_CATEGORIES")` tự động làm Key. Khi thêm `HAZARDOUS_CHEMICALS`, ta chỉ cần tạo class mới có `@Component("HAZARDOUS_CHEMICALS")` kế thừa `ExportStrategy` mà không chạm vào bất kỳ dòng code nào hiện tại.
*   **Khắc phục Lỗi 2:** Sử dụng annotation `@Transactional(rollbackFor = Exception.class)` trên hàm xử lý hàng loạt để tự động rollback khi gặp lỗi. Đồng thời, sinh viên xây dựng thêm phương thức `processBulkExportResilient` bọc try-catch cục bộ bên trong hàm `map` của Stream để bỏ qua phần tử lỗi, đóng gói kết quả vào [BulkExportResult](file:///d:/hakathon_it212/src/inventory/BulkExportResult.java) và tiếp tục xử lý các phần tử hợp lệ khác mà không làm dừng luồng.

---

## PHẦN 2: DEBUGGING BẢO MẬT VÀ XỬ LÝ LỖI HỆ THỐNG (SPRING SECURITY)

### 1. Mục tiêu kỹ thuật & Nguyên nhân gốc rễ (Root Cause)
*   **Nguyên nhân gốc rễ (Root Cause):**
    *   Spring Security hoạt động như một chuỗi các bộ lọc (**Filter Chain**) nằm trước servlet chính của Spring MVC là `DispatcherServlet`. Khi sử dụng bảo mật ở mức phương thức (Method Security) qua annotation `@PreAuthorize`, một Aspect Proxy sẽ được tạo ra để bao bọc các Controller.
    *   Khi một request không có đủ quyền hạn truy cập, proxy sẽ ném ra ngoại lệ `AccessDeniedException`.
    *   Nếu ngoại lệ này không được bắt bởi `@RestControllerAdvice` (lớp này chỉ hoạt động hiệu quả khi lỗi nằm trong phạm vi quản lý của `DispatcherServlet`), nó sẽ trôi ngược ra ngoài bộ lọc và bị máy chủ servlet (như Tomcat) bắt giữ. Spring Boot theo mặc định sẽ chuyển hướng request lỗi này tới endpoint `/error` để sinh trang Whitelabel HTML 403 mặc định, gây đổ vỡ luồng parse lỗi JSON ở phía Client (Frontend).
*   **Mục tiêu giải pháp:** Thiết lập cơ chế **phòng thủ 2 lớp (Defense in Depth)** để ép hệ thống luôn trả về JSON lỗi đồng nhất dù lỗi phân quyền kích hoạt ở tầng Filter Chain (URL-based) hay tầng Controller Proxy (Method-based `@PreAuthorize`).

### 2. Bảng so sánh 401 Unauthorized vs 403 Forbidden

| Tiêu chí | 401 Unauthorized (`AuthenticationEntryPoint`) | 403 Forbidden (`AccessDeniedHandler`) |
| :--- | :--- | :--- |
| **Bản chất lỗi** | Lỗi xác thực (Authentication Failure). | Lỗi phân quyền (Authorization/Access Denied). |
| **Ngữ cảnh xảy ra** | Hệ thống **chưa biết** người dùng là ai (chưa đăng nhập, thiếu token JWT, hoặc token JWT không hợp lệ/hết hạn). | Hệ thống **đã biết** danh tính người dùng (đã xác thực thành công), nhưng người dùng **không có vai trò** hoặc quyền hạn cần thiết để truy cập tài nguyên. |
| **Thành phần xử lý** | [CustomAuthenticationEntryPoint](file:///d:/hakathon_it212/src/security/CustomAuthenticationEntryPoint.java) | [CustomAccessDeniedHandler](file:///d:/hakathon_it212/src/security/CustomAccessDeniedHandler.java) & [GlobalExceptionHandler](file:///d:/hakathon_it212/src/security/GlobalExceptionHandler.java) |
| **Phản hồi HTTP** | HTTP Status Code: `401 Unauthorized` kèm header `WWW-Authenticate`. | HTTP Status Code: `403 Forbidden`. |

### 3. Phân tích lỗi thiết kế của AI & Giải pháp khắc phục

#### Các điểm lỗi / chưa tối ưu ở phiên bản đầu tiên
*   **Lỗi 1 (Chỉ xử lý lỗi ở 1 trong 2 tầng):** AI thường chỉ cấu hình xử lý lỗi phân quyền tại tầng Filter Chain (URL-based) mà bỏ quên tầng Method Security (`@PreAuthorize` ở Controller), hoặc ngược lại. Khi đó, lỗi phân quyền phát sinh từ proxy của `@PreAuthorize` vẫn bị đẩy ra Whitelabel HTML của Tomcat thay vì trả về JSON.
*   **Lỗi 2 (Hardcode ObjectMapper):** AI tự tạo thực thể `new ObjectMapper()` thủ công trong Handler, dẫn đến việc bỏ qua các cấu hình serializer/deserializer toàn cục của Spring Boot (mất định dạng cấu trúc Date/Time hoặc lỗi font tiếng Việt do không đồng bộ encoding UTF-8).

#### Cách sinh viên chỉnh sửa và khắc phục
*   **Khắc phục Lỗi 1 (Thiết lập Phòng thủ 2 lớp):** 
    *   *Lớp 1 (Tầng Filter):* Đăng ký custom [CustomAccessDeniedHandler](file:///d:/hakathon_it212/src/security/CustomAccessDeniedHandler.java) và [CustomAuthenticationEntryPoint](file:///d:/hakathon_it212/src/security/CustomAuthenticationEntryPoint.java) trực tiếp vào `SecurityFilterChain` của Spring Security để kiểm soát lỗi xác thực/phân quyền URL-based.
    *   *Lớp 2 (Tầng Controller):* Tạo lớp [GlobalExceptionHandler](file:///d:/hakathon_it212/src/security/GlobalExceptionHandler.java) sử dụng `@RestControllerAdvice` cấu hình `@ExceptionHandler(AccessDeniedException.class)` từ package `org.springframework.security.access` để bắt các ngoại lệ phân quyền phát sinh từ `@PreAuthorize`.
*   **Khắc phục Lỗi 2:** Tiêm trực tiếp `ObjectMapper` từ Spring Container vào Constructor của các Handler để tận dụng cấu hình serializer chung của hệ thống, ghi đè response với UTF-8 và DTO [ErrorResponse](file:///d:/hakathon_it212/src/security/ErrorResponse.java) để đảm bảo 100% phản hồi trả về là JSON đồng bộ.

---

## PHẦN 3: PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG HEALTHCARE PLUS

### 1. Đề xuất Giải pháp Công nghệ (Tech Stack) & Phân tích phản biện
*   **Đề xuất Tech Stack cho Monolithic Web App:**
    *   *Core Backend:* Java 21, Spring Boot 3.x (Spring Data JPA, Spring Security, Spring WebFlux `WebClient`, Resilience4j).
    *   *Database:* PostgreSQL (hoặc MySQL) - Hệ quản trị cơ sở dữ liệu quan hệ mạnh mẽ, hỗ trợ Indexing tốt các mối quan hệ 1-N và N-N.
    *   *Frontend:* HTML5, CSS3, JavaScript (hoặc dùng Thymeleaf/React tích hợp để render UI mượt mà).
*   **Lý do thuyết phục khách hàng:** Java và Spring Boot cung cấp độ tin cậy và hiệu năng cấp doanh nghiệp, bảo mật tốt (Spring Security) và hỗ trợ Reactive programming để tích hợp đối tác không nghẽn luồng.
*   **Nhận xét phản biện của sinh viên:** Đồng ý với đề xuất. Tuy nhiên phản biện rằng cần tránh sử dụng `RestTemplate` đồng bộ trong Spring Boot cho việc kiểm tra thẻ BHYT vì nó có thể làm cạn kiệt Tomcat Thread Pool khi cổng đối tác phản hồi chậm. Bắt buộc phải thay bằng `WebClient` bất đồng bộ phi nghẽn mạch kết hợp với Resilience4j Circuit Breaker để bảo vệ luồng vận hành chính của phòng khám.

### 2. Phân tích thực thể (Entity Analysis) & Toàn vẹn dữ liệu
Để bảo toàn tính toàn vẹn dữ liệu lịch sử (**Historical Data Integrity**), các thực thể được thiết kế chuẩn hóa và lưu trữ snapshot trạng thái động:
1.  **Patient (Bệnh nhân):** Lưu trữ thông tin cá nhân.
2.  **Medication (Danh mục thuốc gốc):** Lưu thông tin thuốc và `currentPrice` (Giá hiện hành động).
3.  **Prescription (Đơn thuốc):** Ghi chép chẩn đoán lâm sàng của bác sĩ.
4.  **PrescriptionDetail (Bảng trung gian đơn thuốc):** 
    *   Bắt buộc tách biệt thuộc tính `priceAtDetail` (Giá thực tế tại thời điểm kê đơn) để độc lập với giá danh mục gốc.
    *   Lưu trữ `dosageInstruction` (Liều dùng y lệnh chi tiết cho từng đơn thuốc riêng biệt).
5.  **InsuranceVerificationSnapshot (Snapshot lịch sử xác thực BHYT):** Lưu vết (Audit Log) chính xác `insuranceCardNumber`, `status` và `responsePayload` (JSON phản hồi gốc từ cổng API BHYT) tại thời điểm bệnh nhân vào khám để đối soát tài chính y tế.

### 3. Phân tích lỗi thiết kế của AI & Giải pháp khắc phục

#### Các điểm lỗi / chưa tối ưu ở phiên bản đầu tiên
*   **Lỗi 1 (Hiệu năng Stream API xử lý thô trên RAM):** AI lạm dụng Java Stream API bằng cách thực hiện các câu truy vấn tải toàn bộ dữ liệu thô (Bulk Load) của hàng triệu bệnh án từ cơ sở dữ liệu lên RAM, rồi mới sử dụng `.filter()` để phân nhóm, thống kê, gây quá tải Heap JVM và lỗi `OutOfMemoryError` (OOM).
*   **Lỗi 2 (Nghẽn luồng tích hợp cổng đối tác BHYT):** AI sử dụng HTTP Client đồng bộ `RestTemplate` để kiểm tra thẻ BHYT. Khi cổng BHYT phản hồi chậm hoặc sập, luồng xử lý Tomcat của ứng dụng bị treo (blocked), dẫn đến cạn kiệt Thread Pool và làm tê liệt hệ thống đăng ký khám bệnh.
*   **Lỗi 3 (Thiếu thực thể lịch sử y tế trong ERD):** AI thiết kế quan hệ trực tiếp N-N giữa Đơn thuốc và Thuốc chỉ chứa khoá ngoại mà không lưu giá thực tế tại thời điểm kê đơn. Khi danh mục thuốc cập nhật giá mới, các đơn thuốc đã kê trong lịch sử sẽ tự động bị thay đổi giá trị theo giá mới, gây sai lệch báo cáo tài chính y khoa.

#### Cách sinh viên chỉnh sửa và khắc phục
*   **Khắc phục Lỗi 1:** Đẩy bớt các tác vụ tính toán tập hợp lớn xuống tầng Database qua các câu lệnh **SQL Aggregation** (`COUNT`, `GROUP BY`) bằng các câu truy vấn JPQL Custom trong Spring Data JPA. Kết hợp phân trang `Pageable`/`Slice` tại tầng Service để chia nhỏ dữ liệu đọc theo lô (Batch Processing).
*   **Khắc phục Lỗi 2:** Thay thế bằng **`WebClient` phi nghẽn mạch (Non-blocking)** của Spring WebFlux để gửi yêu cầu kiểm tra thẻ BHYT. Đồng thời tích hợp cơ chế **Resilience4j Circuit Breaker** tự động ngắt mạch (Open Circuit) và chạy cơ chế dự phòng **Fallback** (ghi nhận trạng thái ngoại tuyến tạm thời để bệnh nhân khám trước, đồng bộ sau) giúp cô lập lỗi đối tác.
*   **Khắc phục Lỗi 3:** Thiết kế bảng trung gian `PrescriptionDetail` có snapshot thuộc tính `priceAtDetail` (Giá thực tế thời điểm kê đơn) và `dosageInstruction` (Y lệnh liều lượng chi tiết của ca bệnh). Bổ sung thực thể `InsuranceVerificationSnapshot` lưu vết (Audit Log) chính xác thông tin xác thực thẻ BHYT và JSON payload tại thời điểm khám.

---

### 4. Sơ đồ ERD tối ưu hóa (Mermaid Diagram & Image)
*   Sơ đồ ERD dạng hình ảnh độ nét cao được đặt tại thư mục tài liệu: [erd_diagram.png](file:///d:/hakathon_it212/docs/erd_diagram.png).

#### Bản vẽ ERD nhúng trực tiếp:
![Sơ đồ ERD HealthCare Plus](file:///d:/hakathon_it212/docs/erd_diagram.png)

#### Sơ đồ bản vẽ ERD trực quan (Image Spec)
Sơ đồ ERD dạng hình ảnh độ nét cao được đặt tại thư mục tài liệu: [erd_diagram.png](docs/erd_diagram.png).

![Sơ đồ ERD HealthCare Plus](docs/erd_diagram.png)

#### Mã Mermaid ERD:
```mermaid
erDiagram
    PATIENT ||--o{ PRESCRIPTION : "nhan don thuoc"
    PATIENT ||--o{ INSURANCE_VERIFICATION_SNAPSHOT : "luu vet xac thuc BHYT"
    PRESCRIPTION ||--|{ PRESCRIPTION_DETAIL : "chua chi tiet ke don"
    MEDICATION ||--o{ PRESCRIPTION_DETAIL : "duoc tham chieu"

    PATIENT {
        Long id PK
        String fullName
        Date dateOfBirth
        String gender
        String phoneNumber
    }

    MEDICATION {
        Long id PK
        String name
        String activeIngredient
        String unit
        BigDecimal currentPrice
    }

    PRESCRIPTION {
        Long id PK
        Long patientId FK
        Long doctorId FK
        Timestamp createdAt
        String diagnosis
    }

    PRESCRIPTION_DETAIL {
        Long id PK
        Long prescriptionId FK
        Long medicationId FK
        Integer quantity
        BigDecimal priceAtDetail "Snapshot gia ban thoi diem ke don"
        String dosageInstruction "Y lenh lieng luong chi tiet"
    }

    INSURANCE_VERIFICATION_SNAPSHOT {
        Long id PK
        Long patientId FK
        Timestamp verificationTime
        String insuranceCardNumber "Snapshot ma the BHYT luc vao kham"
        String status "Trang thai: VALID / INVALID"
        String responsePayload "Luu tru chuoi JSON doi soat tu API"
        Date expirationDate "Snapshot han dung the luc kham"
    }
```

---

## LỊCH SỬ PROMPT CHUYÊN SÂU (PROMPT CHAIN DETAILS)

Dưới đây là toàn bộ chuỗi các câu lệnh (Prompt Chain) đã nhập vào AI được trích xuất chi tiết từ file [prompt.txt](file:///d:/hakathon_it212/docs/prompt.txt):

### Prompt 1
```text
Bạn là một chuyên gia lập trình Java Spring Boot cao cấp. Hãy giúp tôi tạo cấu trúc thư mục và viết mã nguồn cho một dự án Hackathon với cấu trúc chính xác như sau:

RE12345_NguyenVanA_Hackathon_AI_DE008
├── src                    # Nơi chứa toàn bộ mã nguồn Java
│   ├── inventory          # Code InventoryExportService đã được tái cấu trúc (Phần 1)
│   └── security           # Code xử lý lỗi tập trung JWT bằng Resolver/EntryPoint (Phần 2)
├── docs                   # Nơi chứa các tài liệu đính kèm
│   └── erd_diagram.png    # Hình ảnh sơ đồ ERD xuất ra từ AI (Phần 3)
├── README.md              # [QUAN TRỌNG NHẤT] Nơi viết Báo cáo & Lịch sử Prompt
└── .gitignore             # Ẩn các file build/IDE (.class, .idea)

Hãy triển khai chi tiết các phần sau:

1. Trong thư mục `src/inventory`: Viết class `InventoryExportService` đã được tái cấu trúc (Clean Code, tối ưu hóa hiệu năng, áp dụng Design Pattern phù hợp nếu cần). Nhớ tạo đầy đủ các class bổ trợ liên quan nếu có.
2. Trong thư mục `src/security`: Viết giải pháp xử lý lỗi tập trung cho JWT bằng cách sử dụng `HandlerExceptionResolver` kết hợp với `AuthenticationEntryPoint` trong Spring Security để bắt các lỗi như ExpiredJwtException, MalformedJwtException,...
3. Trong thư mục gốc:
   - Tạo file `.gitignore` tiêu chuẩn cho dự án Java/Spring Boot (ẩn `.class`, `.idea`, `target/`,...).
   - Tạo file `README.md` (Đây là phần quan trọng nhất). File này phải chứa:
     * Tên dự án, thông tin thí sinh (Nguyễn Văn A - RE12345).
     * Báo cáo giải pháp kỹ thuật cho Phần 1 và Phần 2.
     * Lịch sử các câu Prompt chính mà tôi và bạn đã dùng để hoàn thành bài thi này.

Yêu cầu: Hãy xuất ra cấu trúc cây thư mục bằng text và viết mã nguồn chi tiết cho từng file để tôi chỉ cần copy-paste vào project của mình.
```

---

### Prompt 2
```text
# ROLE & CONTEXT
Bạn là một Chuyên gia Kiến trúc Phần mềm Senior (Java/Spring Boot) kiêm Chuyên gia Tối ưu mã nguồn (Refactoring Specialist). Bạn có nhiệm vụ giải quyết một bài toán thiết kế hệ thống trong một cuộc thi Hackathon AI, tập trung vào tính mở rộng và tuân thủ các nguyên lý SOLID.

# INPUT ARTIFACT (CODE SMELL)
Dưới đây là đoạn mã nguồn xử lý nghiệp vụ xuất kho (Inventory Export) hiện tại. Đoạn code này đang vi phạm nghiêm trọng nguyên tắc Open/Closed Principle (OCP) vì chứa các câu lệnh if-else lồng nhau dựa trên Product Category. Mỗi khi thêm loại hàng mới, dev phải sửa trực tiếp vào hàm `processExport`:

public class InventoryExportService {
    public ExportTicket processExport(Product product, int quantity, String productCategory) {
        if (product.getStockQuantity() < quantity) {
            throw new RuntimeException("Insufficient stock in warehouse");
        }

        System.out.println("Initiating export process for: " + product.getName());

        if (productCategory.equals("ELECTRONICS")) {
            System.out.println("Applying anti-static packaging...");
            System.out.println("Scanning IMEI/Serial numbers...");
        } 
        else if (productCategory.equals("PERISHABLE_FOOD")) {
            System.out.println("Checking expiration dates...");
            System.out.println("Packing with dry ice and thermal insulation...");
            System.out.println("Booking fast-track cold chain transport...");
        } 
        else if (productCategory.equals("HEAVY_MACHINERY")) {
            System.out.println("Booking forklift and heavy cargo truck...");
            System.out.println("Purchasing additional transit insurance...");
        } 
        else {
            throw new RuntimeException("Product category not supported for export");
        }

        product.setStockQuantity(product.getStockQuantity() - quantity);
        return new ExportTicket(product.getId(), quantity, "READY_FOR_DISPATCH");
    }
}

# TASK & REQUIREMENTS
Hãy thực hiện tái cấu trúc (Refactor) đoạn mã trên đáp ứng các tiêu chuẩn kỹ thuật sau:

1. ARCHITECTURE & DESIGN PATTERN:
   - Áp dụng kết hợp Strategy Pattern và Factory Pattern (hoặc Map-based Registry).
   - Biến mỗi quy trình đóng gói/xử lý (ELECTRONICS, PERISHABLE_FOOD, HEAVY_MACHINERY) thành một Class Chiến lược riêng biệt kế thừa từ một Interface chung (ví dụ: `ExportStrategy`).
   - Khuyến khích thiết kế theo chuẩn Spring Boot: Sử dụng Dependency Injection để tự động gom các Strategy Bean vào một Map/List mà không cần hardcode khởi tạo thủ công (Loose Coupling).

2. CORE LOGIC CONSTRAINTS:
   - Hàm `processExport` trong `InventoryExportService` tuyệt đối ĐỒNG với việc sửa đổi. Khi có loại sản phẩm mới, không được chỉnh sửa bất kỳ dòng code nào trong hàm này.
   - Thêm một class chiến lược mới đại diện cho danh mục "HAZARDOUS_CHEMICALS" (Hóa chất độc hại) với các bước: "Applying hazard labeling...", "Ensuring airtight containment..." để chứng minh mã nguồn tuân thủ OCP thành công.

3. DATA PROCESSING TACTICS:
   - Viết thêm một hàm xử lý xuất kho hàng loạt `processBulkExport(List<ExportRequest> requests)` và bắt buộc sử dụng Java Streams API để xử lý danh sách thay vì vòng lặp `for/while` truyền thống.

4. COMPILATION GUARANTEE:
   - Cung cấp đầy đủ định nghĩa code cho các POJO/Entity bổ trợ: `Product`, `ExportTicket`, `ExportRequest` để đảm bảo hệ thống có thể biên dịch (compile) hoàn chỉnh mà không bị thiếu class.

# EXPECTED OUTPUT FORMAT
Hãy trả về kết quả theo cấu trúc rõ ràng sau:
1. Architectural Overview: Giải thích ngắn gọn mô hình thiết kế mới (Bằng text hoặc Markdown Table) chỉ ra cách bóc tách bài toán thành các cấu trúc OOP linh hoạt.
2. Source Code: Xuất ra mã nguồn chi tiết của từng File/Class, sắp xếp theo cấu trúc thư mục từ Interface -> Concrete Strategies -> Factory -> Service. Có comment giải thích các đoạn xử lý quan trọng.
3. README Documentation Snippet: Một đoạn phân tích ngắn (bằng Tiếng Việt) chứng minh mã nguồn mới đã giải quyết triệt để "Code Smell" và tuân thủ OCP như thế nào, để tôi đưa thẳng vào báo cáo Hackathon.
```

---

### Prompt 3
```text
# TASK & CONTEXT
Tôi đang chuẩn bị nội dung cho phần tiếp theo của báo cáo Hackathon AI: "Phân tích lỗi AI & Giải pháp khắc phục của sinh viên". 

Hãy đóng vai một Ban Giám Khảo khó tính (AI Auditor), phân tích và chỉ ra ít nhất 1 điểm CHƯA TỐI ƯU hoặc SAI LẦM PHỔ BIẾN mà các AI (hoặc các bạn Dev Junior) thường mắc phải trong lần đầu tiên sinh mã nguồn tái cấu trúc (Refactor) cho bài toán Strategy Pattern trên. Sau đó, hãy viết phần "Cách sinh viên khắc phục" để đưa vào báo cáo.

# YÊU CẦU PHÂN TÍCH (GỢI Ý CÁC LỖI KỸ THUẬT SÂU):
Hãy chọn phân tích một trong các lỗi kỹ thuật thực tế sau (hoặc cả hai nếu cần) để tăng tính thuyết phục cho báo cáo:
1. Lỗi Hardcode Factory / Thiếu tính năng Đăng ký tự động (Bean Map Injection): Lần đầu AI thường dùng câu lệnh switch-case hoặc tạo Map thủ công bằng `new` trong một class Factory. Điều này vô tình chuyển "vùng vi phạm OCP" từ Service sang Factory, khiến hệ thống vẫn phải sửa code Factory khi thêm Category mới.
2. Lỗi Quản lý trạng thái (State Validation) & Giao dịch (Transactional Integrity): Luồng chạy của Stream API trong xử lý hàng loạt (`processBulkExport`) có thể gặp lỗi runtime nửa chừng (ví dụ: phần tử thứ 3 bị thiếu hàng hoặc sai category). Nếu không cấu hình Rollback hoặc gom lỗi (Exception Handling) chuẩn, hệ thống sẽ bị trạng thái "data không nhất quán" (Inconsistent State) — các sản phẩm trước đã bị trừ kho, các sản phẩm sau thì không.

# FORMAT ĐẦU RA YÊU CẦU (Tiếng Việt, ngắn gọn, học thuật):
Hãy trình bày theo cấu trúc chuẩn để tôi đưa thẳng vào báo cáo:
- Tên lỗi/Điểm chưa tối ưu ở phiên bản đầu tiên của AI: (Nêu rõ bản chất lỗi kỹ thuật).
- Hệ quả (Consequence): Tại sao lỗi này làm mất điểm trong cuộc thi Hackathon.
- Cách sinh viên khắc phục (Our Solution): Giải trình cách mã nguồn hiện tại của chúng ta (sử dụng Autowired Map của Spring Boot + Cách xử lý Stream/Validation) đã giải quyết triệt để lỗi này như thế nào.
```

---

### Prompt 4
```text
# ROLE & CONTEXT
Bạn là một Chuyên gia Kiến trúc Phần mềm Senior (Java/Spring Boot) kiêm AI Quality Auditor. Nhiệm vụ của bạn là kiểm tra, sửa đổi và tối ưu hóa nâng cao mã nguồn hệ thống Xuất kho (Inventory Export) dựa trên các lỗ hổng kiến trúc đã được chỉ ra.

# THE CRITIQUE (PHÂN TÍCH LỖI PHIÊN BẢN CŨ)
Mã nguồn phiên bản cũ đang mắc phải 2 điểm chí mạng sau:
1. Vi phạm OCP tại Factory: Lớp Factory đang được cấu hình thủ công (hoặc dùng switch-case/hardcoded Map), dẫn đến việc khi thêm danh mục "HAZARDOUS_CHEMICALS", dev vẫn phải vào sửa code Factory.
2. Lỗi Toàn vẹn dữ liệu (Data Integrity): Hàm `processBulkExport` sử dụng Stream API thô sơ, khi một phần tử ở giữa danh sách bị lỗi sẽ làm sập toàn bộ luồng, khiến các sản phẩm phía trước đã bị trừ kho không thể rollback, gây bất nhất dữ liệu (Inconsistent State).

# TASK & REQUIREMENTS (YÊU CẦU SỬA ĐỔI)
Hãy thực hiện viết lại toàn bộ mã nguồn đáp ứng chính xác các tiêu chuẩn Enterprise sau:

1. KHẮC PHỤC LỖI OCP BẰNG SPRING BEAN REGISTRY MAP:
   - Tuyệt đối KHÔNG hardcode khởi tạo trong Factory. Hãy sử dụng cơ chế Dependency Injection của Spring Boot để tự động gom tất cả các Bean triển khai `ExportStrategy` vào một `Map<String, ExportStrategy> strategies` thông qua Constructor Injection trong lớp `ExportStrategyRegistry`.
   - Các lớp chiến lược cụ thể (`ELECTRONICS`, `PERISHABLE_FOOD`, `HEAVY_MACHINERY`, và lớp mới `HAZARDOUS_CHEMICALS`) phải được đánh dấu bằng `@Component("TEN_CATEGORIES_VIET_HOA")`.

2. KHẮC PHỤC LỖI STREAM & TRANSACTIONAL (Data Integrity):
   - Hãy cấu hình hàm `processBulkExport` đi kèm với `@Transactional` để đảm bảo tính toàn vẹn dữ liệu (Atomic): Nếu một phần tử thất bại, toàn bộ giao dịch phải được rollback.
   - Viết thêm một hàm biến thể `processBulkExportResilient` sử dụng Stream API kết hợp xử lý Exception tinh tế (bọc try-catch bên trong map hoặc trả về một Wrapper Object chứa thông tin Success/Failure) để chứng minh luồng Stream có khả năng bỏ qua các phần tử lỗi và tiếp tục xử lý các phần tử hợp lệ khác mà không làm sập hệ thống.

3. COMPILATION GUARANTEE:
   - Cung cấp đầy đủ mã nguồn cho toàn bộ hệ thống bao gồm: Entities/POJOs (`Product`, `ExportTicket`, `ExportRequest`, `BulkExportResult`), Interface `ExportStrategy`, các Class triển khai chiến lược, lớp `ExportStrategyRegistry`, và lớp `InventoryExportService`. Có comment giải thích chi tiết các điểm mấu chốt.
```

---

### Prompt 5
```text
# ROLE & CONTEXT
Bạn là một Chuyên gia Bảo mật Phần mềm Senior (Cybersecurity & Spring Security Architect). Bạn đang tham gia một cuộc thi Hackathon AI và cần giải quyết bài toán xử lý lỗi phân quyền (403 Forbidden) bị trả về trang HTML mặc định (White-label Error Page) thay vì JSON chuẩn hóa khi sử dụng `@PreAuthorize` trên các Endpoint API Xuất kho vật tư.

# INPUT ARTIFACT (SECURITY BUG)
Hiện tại, hệ thống quản lý xuất kho đang cấu hình endpoint phân quyền như sau:

@RestController
@RequestMapping("/api/v1/inventory/admin")
public class AdminInventoryController {

    @PreAuthorize("hasRole('WAREHOUSE_ADMIN')")
    @GetMapping("/revenue-report")
    public String getRevenueReport() {
        return "{\"report\": \"Total Export Revenue: $1,000,000\"}";
    }
}

* Sự cố: Khi nhân viên kho thông thường (không có role WAREHOUSE_ADMIN) gọi API này, hệ thống không trả về JSON lỗi mà trả về một trang HTML 403 mặc định của Spring Boot, làm sập logic parse lỗi của Frontend.

# TASK & REQUIREMENTS
Hãy thực hiện các yêu cầu sau để hoàn thiện báo cáo giải pháp bảo mật:

1. UNDERSTAND THE CORE: Giải thích ngắn gọn Nguyên nhân gốc rễ (Root Cause) dựa trên cơ chế hoạt động của `ExceptionTranslationFilter` trong Spring Security. Tại sao `@RestControllerAdvice` thông thường lại KHÔNG bắt được ngoại lệ `AccessDeniedException` khi nó xảy ra ở tầng Filter chain (hoặc cơ chế proxy của Method Security)?
2. THE ARCHITECTURAL DISTINCTION: Trình bày một bảng so sánh tường minh để phân biệt bản chất, trách nhiệm và vị trí cấu hình giữa:
   - 401 Unauthorized (`AuthenticationEntryPoint`)
   - 403 Forbidden (`AccessDeniedHandler`)
3. IMPLEMENTATION: Cung cấp mã nguồn chi tiết cấu hình Spring Security (`SecurityFilterChain`), lớp tùy chỉnh `CustomAccessDeniedHandler` để ép hệ thống luôn trả về JSON có cấu trúc sau khi bị lỗi 403:
   {"error": "FORBIDDEN", "message": "Bạn không có quyền truy cập tài nguyên này", "status": 403}

# EXPECTED OUTPUT FORMAT
Trả về cấu trúc rõ ràng:
1. Root Cause Analysis (Tiếng Việt, phân tích sâu luồng đi của Filter).
2. Concept Comparison Table (401 vs 403).
3. Production-Ready Code (Đầy đủ cấu hình Java, cấu trúc JSON tùy chỉnh).
```

---

### Prompt 6
```text
# TASK & CONTEXT
Tôi đang làm phần "Phân tích lỗi AI & Giải pháp khắc phục của sinh viên" cho Phần 2 (Spring Security Exception Handling).

Hãy đóng vai một Ban Giám Khảo/AI Auditor khó tính, chỉ ra ít nhất 1 điểm SAI LẦM KINH ĐIỂN hoặc CHƯA TỐI ƯU mà các AI thông thường (hoặc Dev Junior) hay viết khi được yêu cầu xử lý lỗi `AccessDeniedException` từ `@PreAuthorize`.

# GỢI Ý CÁC LỖI CHÍ MẠNG ĐỂ PHÂN TÍCH:
Hãy bóc tách một trong hai lỗi sau để đưa vào báo cáo:
1. Lỗi ngộ nhận `@RestControllerAdvice`: AI thường chỉ viết một hàm `@ExceptionHandler(AccessDeniedException.class)` trong lớp ControllerAdvice toàn cục. Tuy nhiên, nếu không cấu hình `CustomAccessDeniedHandler` trong `SecurityFilterChain`, các lỗi 403 phát sinh sớm ở tầng Filter (hoặc khi Filter kiểm tra token/quyền truy cập endpoint trước khi vào Controller) sẽ lọt hoàn toàn qua ControllerAdvice và vẫn trả về trang HTML White-label.
2. Lỗi hardcode định dạng ghi đè Header (Response Flow): AI thường viết hàm `response.getWriter().write(...)` trong Handler nhưng quên thiết lập `response.setContentType("application/json;charset=UTF-8")` hoặc quên cấu hình `ObjectMapper` của Jackson để đồng bộ hóa Format Date/Time của dự án, dẫn đến lỗi font chữ tiếng Việt hoặc sai cấu trúc chuỗi JSON.

# FORMAT ĐẦU RA YÊU CẦU:
Trình bày theo form chuẩn báo cáo:
- Tên lỗi/Điểm chưa tối ưu ở phiên bản đầu tiên của AI:
- Hệ quả (Consequence) đối với ứng dụng Enterprise:
- Cách sinh viên khắc phục (Our Solution): (Giải trình cách kết hợp cả `AccessDeniedHandler` để bọc tầng Filter và `@RestControllerAdvice` để bọc tầng Controller/Method Security nhằm tạo ra hệ thống phòng thủ lỗi 2 lớp - Defense in Deep).
```

---

### Prompt 7
```text
# ROLE & CONTEXT
Bạn là một Chuyên gia Kiến trúc Phần mềm Senior (Java/Spring Boot Security). Hãy sửa đổi và tối ưu hóa toàn bộ hệ thống xử lý lỗi bảo mật dựa trên các lỗ hổng đã được phê bình.

# YÊU CẦU TÁI CẤU TRÚC NÂNG CAO (PHÒNG THỦ 2 LỚP - DEFENSE IN DEEP)
Hãy viết lại mã nguồn xử lý lỗi Spring Security đạt chuẩn Enterprise để giải quyết triệt để cả lỗi ở tầng Filter lẫn tầng Method Security (`@PreAuthorize`):

1. TẦNG FILTER (Tùy chỉnh Handler):
   - Xây dựng `CustomAccessDeniedHandler` triển khai `AccessDeniedHandler`. Sử dụng `ObjectMapper` của Jackson (được inject từ Spring Context thay vì `new ObjectMapper()`) để chuyển đổi Object lỗi sang JSON, đảm bảo giữ nguyên cấu hình cấu trúc Date/Time và mã hóa `UTF-8` cho tiếng Việt.
   - Xây dựng `CustomAuthenticationEntryPoint` để xử lý lỗi 401 Unauthorized một cách đồng bộ.
   - Đăng ký cả hai vào cấu hình `SecurityFilterChain` của Spring Security (sử dụng cú pháp Lambda của Spring Security 6.x trở lên).

2. TẦNG METHOD SECURITY (Tùy chỉnh ControllerAdvice):
   - Tạo lớp `GlobalExceptionHandler` sử dụng `@RestControllerAdvice`. Khai báo `@ExceptionHandler(AccessDeniedException.class)` từ package `org.springframework.security.access`.
   - Đảm bảo rằng dù lỗi 403 bị kích hoạt bởi `SecurityFilterChain` (URL-based) hay bởi `@PreAuthorize` tại Controller (Method-based), client API luôn luôn nhận được 1 định dạng Object JSON đồng nhất 100%.

3. COMPILATION GUARANTEE:
   - Xuất ra đầy đủ mã nguồn cấu trúc: Lớp DTO phản hồi lỗi (`ErrorResponse`), Lớp Handler (403), Lớp EntryPoint (401), Lớp Cấu hình Security (`SecurityConfig`), và lớp `GlobalExceptionHandler`. Thêm comment phân tích cách luồng dữ liệu lỗi di chuyển.
```

---

### Prompt 8
```text
# ROLE & CONTEXT
Bạn là một Chuyên viên Phân tích Hệ thống Senior (Lead System Analyst) kiêm Kiến trúc sư Giải pháp Java/Spring Boot. Bạn đang tham gia cuộc thi Hackathon AI để thiết kế hệ thống "HealthCare Plus" – Nền tảng Monolithic Quản lý Lịch khám và Hồ sơ bệnh án cho chuỗi phòng khám tư nhân. 

# BUSINESS REQUIREMENTS
Hệ thống cần đáp ứng 4 nghiệp vụ cốt lõi sau:
1. Quản lý người dùng: Phân quyền Method Security (Spring Security) 3 nhóm: Bác sĩ, Bệnh nhân, Lễ tân.
2. Hồ sơ bệnh án & Kê đơn thuốc: Chuẩn hóa 100% Cơ sở dữ liệu quan hệ (RDBMS). Tuyệt đối KHÔNG dùng cột JSON/Array để lưu danh mục thuốc trong đơn. Bắt buộc tách thành các bảng quan hệ (1-N, N-N) rõ ràng.
3. Thống kê báo cáo: Xử lý hàng nghìn bệnh án trên tầng Service bằng Java Streams API để phân loại độ tuổi và bệnh lý phổ biến (Không dùng vòng lặp for/while truyền thống).
4. Tích hợp đối tác: Gọi API đến Cổng thông tin Bảo hiểm Y tế (Health Insurance Portal) để kiểm tra thẻ BHYT.

# TASK & REQUIREMENTS
Hãy thực hiện 3 nhiệm vụ phân tích hệ thống sau đây:

## Nhiệm vụ 1: Đề xuất Giải pháp Công nghệ (Tech Stack)
- Đề xuất bộ Tech Stack chi tiết cho kiến trúc Monolithic này (Ngôn ngữ, Framework, Database, Security, API Client, Testing).
- Đưa ra các lập luận kỹ thuật thuyết phục và lợi ích kinh tế (ROI) để trình bày trước khách hàng (Ban giám đốc chuỗi phòng khám).

## Nhiệm vụ 2: Phân tích Thực thể (Entity Analysis)
- Bóc tách nghiệp vụ để xác định các thực thể (Entities) cốt lõi của Database.
- Đối với nghiệp vụ Kê đơn thuốc, hãy mô tả chi tiết giải pháp chuẩn hóa dữ liệu quan hệ (Các thực thể trung gian, khóa ngoại, quan hệ giữa Bệnh án - Đơn thuốc - Danh mục thuốc).
- Liệt kê các thuộc tính quan trọng cho từng thực thể.

## Nhiệm vụ 3: Thiết kế Sơ đồ quan hệ thực thể (ERD)
- Tạo mã nguồn vẽ sơ đồ ERD bằng ngôn ngữ Mermaid (định dạng `mermaid` code block) thể hiện tường minh mối quan hệ giữa các thực thể vừa bóc tách (Kèm theo chỉ số quan hệ 1-1, 1-N, N-N).

# EXPECTED OUTPUT FORMAT
Hãy trình bày kết quả một cách mạch lạc, mang tính học thuật cao theo 3 phần tương ứng với 3 nhiệm vụ trên.
```

---

### Prompt 9
```text
# TASK & CONTEXT
Tôi đang hoàn thiện phần "Phân tích lỗi AI & Giải pháp khắc phục của sinh viên" cho Phần 3 (Thiết kế hệ thống HealthCare Plus) để đưa vào báo cáo Hackathon.

Hãy đóng vai một Ban Giám Khảo/AI Auditor cực kỳ khắt khe, chỉ ra ít nhất 2 điểm SAI LẦM PHỔ BIẾN hoặc CHƯA TỐI ƯU về mặt kiến trúc Enterprise mà các AI thông thường thường mắc phải ở lần đầu tiên sinh giải pháp cho hệ thống này.

# GỢI Ý CÁC LỖI KIẾN TRÚC SÂU ĐỂ PHÂN TÍCH:
1. Lỗi Hiệu năng Stream API trên Memory (Tầng Service): AI thường lạm dụng Java Stream để kéo "hàng nghìn" hoặc "hàng triệu" bản ghi bệnh án từ DB lên RAM rồi mới `.filter()` hoặc `.collect(Collectors.groupingBy())`. Trong môi trường thực tế, điều này gây nghẽn cổ chai (Out Of Memory - OOM). Tại sao không kết hợp phân trang (Paging) hoặc đẩy bớt logic xử lý gom cụm (Aggregation) xuống tầng Database thông qua SQL (GROUP BY, COUNT)?
2. Lỗi Nghẽn luồng khi gọi API Đối tác (Synchronous Blocking): Khi gọi API Bảo hiểm Y tế, AI thường đề xuất dùng `RestTemplate` thô sơ (Đồng bộ - Synchronous). Nếu cổng BHYT phản hồi chậm hoặc bị sập, luồng (Thread) xử lý của Monolithic sẽ bị giữ lại (blocked), gây cạn kiệt Thread Pool và làm sập toàn bộ hệ thống phòng khám.
3. Lỗi Thiết kế ERD thiếu thực thể lịch sử (Audit Log/Snapshot): Đối với đơn thuốc, giá thuốc hoặc thông tin bảo hiểm thay đổi theo thời gian. Nếu AI thiết kế bảng quan hệ trực tiếp mà không lưu "Giá tại thời điểm kê đơn" hoặc "Mã thẻ BHYT tại thời điểm khám", dữ liệu báo cáo tài chính/lịch sử y tế trong tương lai sẽ bị sai lệch hoàn toàn khi danh mục thuốc cập nhật giá mới.

# FORMAT ĐẦU RA YÊU CẦU:
Trình bày bằng Tiếng Việt, ngắn gọn, đậm chất kỹ thuật:
- Lỗi 1: Tên lỗi -> Hệ quả hệ thống -> Nhận xét phản biện của sinh viên.
- Lỗi 2: Tên lỗi -> Hệ quả hệ thống -> Nhận xét phản biện của sinh viên.
```

---

### Prompt 10
```text
# ROLE & CONTEXT
Bạn là một Chuyên gia Kiến trúc Phần mềm Senior (Enterprise Solutions Architect). Hãy thực hiện sửa đổi, nâng cấp và tối ưu hóa toàn bộ giải pháp thiết kế hệ thống "HealthCare Plus" để giải quyết triệt để các lỗ hổng hệ thống nghiêm trọng đã được chỉ ra ở bước phân tích lỗi.

# TASK & YÊU CẦU TÁI CẤU TRÚC NÂNG CAO (ĐỐI CHIẾU SỬA LỖI 1-1)

Hãy viết lại giải pháp công nghệ, danh sách thực thể và mã sơ đồ ERD đáp ứng chính xác các tiêu chuẩn Enterprise sau:

1. KHẮC PHỤC LỖI HIỆU NĂNG STREAM API TRÊN MEMORY (Đối chiếu Lỗi 1):
   - Tuyệt đối KHÔNG đề xuất giải pháp kéo hàng loạt (Bulk Load) toàn bộ dữ liệu bệnh án lên RAM để xử lý Stream thô sơ.
   - Hãy tối ưu bằng cách: Kết hợp phân trang xử lý theo lô (Batch/Chunk Processing) sử dụng `Slice` hoặc `Pageable` trong Spring Data JPA để bọc ngoài Java Streams API, HOẶC đẩy bớt các tác vụ tính toán tập hợp lớn (Aggregation) xuống tầng Database qua Custom JPQL Query (`COUNT`, `GROUP BY`) trước khi map thành DTO Stream ở tầng Service.

2. KHẮC PHỤC LỖI NGHẼN LUỒNG API ĐỐI TÁC (Đối chiếu Lỗi 2):
   - Loại bỏ hoàn toàn giải pháp gọi API đồng bộ blocking (`RestTemplate` thô sơ) để check thẻ BHYT.
   - Hãy thay thế bằng một kiến trúc chịu lỗi và không nghẽn mạch (Fault-Tolerant & Non-blocking): Sử dụng `WebClient` của Spring WebFlux để gọi API bất đồng bộ, HOẶC tích hợp cấu hình Circuit Breaker (Resilience4j) bao bọc quanh HTTP Client để tự động ngắt mạch (Open Circuit) và kích hoạt cơ chế Fallback (trả về trạng thái ngoại tuyến tạm thời) khi cổng BHYT sập, bảo vệ luồng vận hành chính của phòng khám.

3. KHẮC PHỤC LỖI THIẾT KẾ DATABASE THIẾU THỰC THỂ LỊCH SỬ (Đối chiếu Lỗi 3):
   - Thay đổi cấu trúc ERD để chống sai lệch dữ liệu theo thời gian (Historical Data Integrity). 
   - Trong bảng trung gian của Đơn thuốc (`PrescriptionDetail` hoặc `PrescriptionItem`), BẮT BUỘC phải tách biệt các thuộc tính động: `priceAtDetail` (Giá thuốc thực tế tại thời điểm kê đơn) và `dosageInstruction` (Liều lượng dùng riêng biệt cho từng ca bệnh) để độc lập hoàn toàn với bảng danh mục gốc `Medication`.
   - Bổ sung thực thể `InsuranceLog` hoặc `VerificationSnapshot` để lưu vết dữ liệu lịch sử thẻ BHYT tại chính thời điểm bệnh nhân vào khám.

# EXPECTED OUTPUT FORMAT
Hãy xuất ra kết quả hoàn chỉnh bao gồm:
1. Tech Stack & Solution Architecture: Đã được cập nhật các công nghệ chống nghẽn mạch và tối ưu bộ nhớ.
2. Entity Attribute Details: Mô tả chi tiết các thuộc tính lịch sử (Snapshot/Audit) và kiểu dữ liệu chuẩn hóa của các thực thể quan hệ (Tuyệt đối không dùng JSON/Array).
3. Optimized ERD (Mermaid Code): Mã bản vẽ ERD mới thể hiện rõ ràng các bảng trung gian, thuộc tính giá thời điểm và cơ chế lưu vết lịch sử khám chữa bệnh.
```

---
*Chúc bạn hoàn thành tốt bài thi Hackathon!*
