package security;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Bộ xử lý ngoại lệ toàn cục tại tầng MVC (Spring MVC Controller).
 * Đóng vai trò lớp bảo vệ thứ 2 (Defense in Depth) để bắt các ngoại lệ từ Method Security (@PreAuthorize).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Bắt lỗi AccessDeniedException được ném ra từ @PreAuthorize tại Controller.
     * Đảm bảo cấu trúc JSON lỗi trả về đồng nhất 100% với CustomAccessDeniedHandler ở tầng Filter.
     * 
     * @param ex ngoại lệ AccessDeniedException
     * @return ResponseEntity chứa DTO ErrorResponse lỗi 403
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(AccessDeniedException ex) {
        // Tạo DTO lỗi 403 đồng bộ
        ErrorResponse errorResponse = new ErrorResponse(
                "FORBIDDEN",
                "Bạn không có quyền truy cập tài nguyên này",
                403
        );

        // Trả về ResponseEntity kèm mã trạng thái 403 Forbidden
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(errorResponse);
    }
}
