package security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Xử lý lỗi phân quyền (403 Forbidden) tại tầng Filter Chain.
 * Sử dụng ObjectMapper được tiêm động từ Spring Context để serialize DTO ErrorResponse.
 */
@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Autowired
    public CustomAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException, ServletException {
        // Cấu hình phản hồi dạng JSON UTF-8
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(HttpServletResponse.SC_FORBIDDEN); // HTTP 403

        // Tạo DTO lỗi đồng bộ 100%
        ErrorResponse errorResponse = new ErrorResponse(
                "FORBIDDEN",
                "Bạn không có quyền truy cập tài nguyên này",
                403
        );

        // Serialize đối tượng sang chuỗi JSON sử dụng ObjectMapper do Spring quản lý
        String jsonPayload = objectMapper.writeValueAsString(errorResponse);
        
        response.getWriter().write(jsonPayload);
    }
}
