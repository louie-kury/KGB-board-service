package com.louiekury.board.post.adapter.in.web;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
class PostWebConfiguration implements WebMvcConfigurer {

    private final PostAuthenticationInterceptor interceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor).addPathPatterns("/api/posts", "/api/posts/*", "/api/posts/*/comments", "/api/comments/*", "/api/comments/*/replies", "/api/posts/*/like", "/api/comments/*/like");
    }
}
