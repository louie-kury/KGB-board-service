package com.louiekury.board.global.web.auth;

import com.louiekury.board.post.application.getauthor.GetAuthorUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class BoardAuthenticationInterceptor implements HandlerInterceptor {

    public static final String AUTHOR_ATTRIBUTE = "board.authenticatedPostAuthor";
    private final GetAuthorUseCase authors;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Object route = request.getAttribute(org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        boolean replies = "/api/comments/{id}/replies".equals(String.valueOf(route));
        if (java.util.Set.of("POST", "PUT", "PATCH", "DELETE").contains(request.getMethod())
                || replies || request.getHeader(HttpHeaders.AUTHORIZATION) != null) {
            request.setAttribute(AUTHOR_ATTRIBUTE, authors.getAuthor(request.getHeader(HttpHeaders.AUTHORIZATION)));
        }
        return true;
    }
}
