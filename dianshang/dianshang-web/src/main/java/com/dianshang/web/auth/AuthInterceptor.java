package com.dianshang.web.auth;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.auth.LoginResponse;
import com.dianshang.service.auth.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * 登录 + 角色拦截：
 * - 除 /api/health、/api/auth/login 外都要求登录（Authorization: Bearer token 或 X-Token）
 * - 写操作按角色矩阵校验（见 requiredRoles）
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_USER = "currentUser";

    private static final Set<String> PURCHASER = Set.of("PURCHASER");
    private static final Set<String> WAREHOUSE = Set.of("WAREHOUSE");
    private static final Set<String> FINANCE = Set.of("FINANCE");
    private static final Set<String> BOSS = Set.of("BOSS");

    private final AuthService authService;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(AuthService authService, ObjectMapper objectMapper) {
        this.authService = authService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        if ("OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }
        if (uri.equals("/api/health") || uri.equals("/api/auth/login")) {
            return true;
        }

        String token = extractToken(request);
        LoginResponse user = authService.me(token);
        if (user == null) {
            writeJson(response, 401, Result.fail(401, "未登录或登录已过期，请重新登录"));
            return false;
        }
        request.setAttribute(ATTR_USER, user);

        // 老板拥有全部操作权限，跳过角色校验
        if ("BOSS".equals(user.getRole())) {
            return true;
        }
        Set<String> required = requiredRoles(method, uri);
        if (required != null && !required.contains(user.getRole())) {
            writeJson(response, 403, Result.fail(403, "当前角色无此操作权限"));
            return false;
        }
        return true;
    }

    /** 返回允许的角色集合；null 表示登录即可 */
    private Set<String> requiredRoles(String method, String uri) {
        if ("PUT".equalsIgnoreCase(method)) {
            if (uri.matches("/api/product/skus/\\d+")) {
                return Set.of("WAREHOUSE", "BOSS");
            }
            if (uri.matches("/api/warehouse/batches/\\d+")) {
                return Set.of("WAREHOUSE", "BOSS");
            }
            if (uri.matches("/api/purchase/orders/\\d+")) {
                return PURCHASER;
            }
            return null;
        }
        if (!"POST".equalsIgnoreCase(method)) {
            return null;
        }
        if (uri.matches("/api/finance/reconciliations/\\d+/confirm")) {
            return BOSS;
        }
        if (uri.matches("/api/finance/reconciliations/\\d+/pay")) {
            return FINANCE;
        }
        if (uri.matches("/api/finance/reconciliations/\\d+/items/\\d+/handle")) {
            return FINANCE;
        }
        if (uri.matches("/api/purchase/orders/\\d+/finish-receiving")) {
            return Set.of("PURCHASER", "WAREHOUSE");
        }
        if (uri.startsWith("/api/purchase/")) {
            return PURCHASER;
        }
        if (uri.equals("/api/warehouse/sales-out")) {
            return Set.of("WAREHOUSE", "BOSS");
        }
        if (uri.startsWith("/api/warehouse/")) {
            return WAREHOUSE;
        }
        if (uri.startsWith("/api/ai/")) {
            return Set.of("PURCHASER", "BOSS");
        }
        if (uri.startsWith("/api/offer/")) {
            return PURCHASER;
        }
        if (uri.startsWith("/api/admin/")) {
            return BOSS;
        }
        return null;
    }

    private String extractToken(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7).trim();
        }
        String xt = request.getHeader("X-Token");
        return xt == null ? null : xt.trim();
    }

    private void writeJson(HttpServletResponse response, int status, Result<?> result) throws Exception {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getOutputStream().write(objectMapper.writeValueAsString(result).getBytes(StandardCharsets.UTF_8));
    }
}
