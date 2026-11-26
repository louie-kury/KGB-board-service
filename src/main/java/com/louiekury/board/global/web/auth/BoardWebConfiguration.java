package com.louiekury.board.global.web.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
class BoardWebConfiguration implements WebMvcConfigurer {

    private final BoardAuthenticationInterceptor interceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor).addPathPatterns("/api/posts", "/api/posts/*", "/api/posts/*/comments", "/api/comments/*", "/api/comments/*/replies", "/api/posts/*/like", "/api/comments/*/like");
    }
}
