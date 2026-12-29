package com.dianshang.web.config;

import com.dianshang.web.auth.AuthInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * 静态图片映射（/images/** → 本机 data/images）与登录拦截注册
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String dataDir;
    private final AuthInterceptor authInterceptor;

    public WebConfig(@Value("${dianshang.data-dir:data}") String dataDir, AuthInterceptor authInterceptor) {
        this.dataDir = dataDir;
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(dataDir, "images").toAbsolutePath().normalize().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/images/**").addResourceLocations(location);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/health", "/api/auth/login");
    }
}
