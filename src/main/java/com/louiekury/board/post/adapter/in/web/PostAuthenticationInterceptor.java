package com.louiekury.board.post.adapter.in.web;

import com.louiekury.board.post.application.port.out.GetAuthorPort;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
class PostAuthenticationInterceptor implements HandlerInterceptor {

    static final String AUTHOR_ATTRIBUTE = "board.authenticatedPostAuthor";
    private final GetAuthorPort getAuthorPort;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("POST".equals(request.getMethod()) || request.getHeader(HttpHeaders.AUTHORIZATION) != null) {
            request.setAttribute(AUTHOR_ATTRIBUTE, getAuthorPort.getAuthor(request.getHeader(HttpHeaders.AUTHORIZATION)));
        }
        return true;
    }
}
