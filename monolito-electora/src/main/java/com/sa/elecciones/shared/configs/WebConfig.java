package com.sa.elecciones.shared.configs;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

@Configuration
public class WebConfig implements org.springframework.web.servlet.config.annotation.WebMvcConfigurer {
    private final HeaderAuthInterceptor interceptor;
    private final InternalAccessInterceptor internalAccessInterceptor;

    public WebConfig(HeaderAuthInterceptor interceptor,
            InternalAccessInterceptor internalAccessInterceptor) {
        this.interceptor = interceptor;
        this.internalAccessInterceptor = internalAccessInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor)
                .addPathPatterns("/api/v1/**", "/v1/**", "/internal/**");
        registry.addInterceptor(internalAccessInterceptor)
                .addPathPatterns("/internal/**");
    }
}
