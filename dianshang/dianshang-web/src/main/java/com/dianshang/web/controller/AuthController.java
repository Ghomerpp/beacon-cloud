package com.dianshang.web.controller;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.auth.LoginRequest;
import com.dianshang.domain.dto.auth.LoginResponse;
import com.dianshang.service.auth.AuthService;
import com.dianshang.web.auth.AuthInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        return Result.ok(authService.login(request.getUsername(), request.getPassword()));
    }

    @GetMapping("/me")
    public Result<LoginResponse> me(HttpServletRequest request) {
        return Result.ok((LoginResponse) request.getAttribute(AuthInterceptor.ATTR_USER));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        String token = auth != null && auth.startsWith("Bearer ") ? auth.substring(7).trim() : request.getHeader("X-Token");
        authService.logout(token);
        return Result.ok();
    }
}
