package security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Cấu hình bảo mật hệ thống Spring Security (dành cho Spring Boot 3.x).
 * Đăng ký các bộ xử lý ngoại lệ AccessDeniedHandler và AuthenticationEntryPoint.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Kích hoạt phân quyền dựa trên Annotation như @PreAuthorize
public class SecurityConfig {

    private final CustomAccessDeniedHandler accessDeniedHandler;
    private final CustomAuthenticationEntryPoint authenticationEntryPoint;

    public SecurityConfig(CustomAccessDeniedHandler accessDeniedHandler,
                          CustomAuthenticationEntryPoint authenticationEntryPoint) {
        this.accessDeniedHandler = accessDeniedHandler;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Tắt CSRF cho các REST API
            .csrf(csrf -> csrf.disable())
            
            // Cấu hình phân quyền endpoint
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/inventory/admin/**").hasRole("WAREHOUSE_ADMIN")
                .anyRequest().authenticated()
            )
            
            // Đăng ký bộ xử lý Exception tùy chỉnh để trả về JSON cho 401 và 403
            .exceptionHandling(exception -> exception
                .accessDeniedHandler(accessDeniedHandler)
                .authenticationEntryPoint(authenticationEntryPoint)
            );

        return http.build();
    }
}
