package security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Xử lý lỗi xác thực (401 Unauthorized) tại tầng Filter Chain.
 * Sử dụng ObjectMapper được tiêm từ Spring Context để serialize DTO ErrorResponse.
 */
@Component
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Autowired
    public CustomAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException, ServletException {
        // Cấu hình phản hồi dạng JSON UTF-8
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // HTTP 401

        // Tạo DTO lỗi xác thực
        ErrorResponse errorResponse = new ErrorResponse(
                "UNAUTHORIZED",
                "Yêu cầu xác thực không hợp lệ hoặc đã hết hạn",
                401
        );

        // Serialize đối tượng sang chuỗi JSON sử dụng ObjectMapper do Spring quản lý
        String jsonPayload = objectMapper.writeValueAsString(errorResponse);

        response.getWriter().write(jsonPayload);
    }
}
