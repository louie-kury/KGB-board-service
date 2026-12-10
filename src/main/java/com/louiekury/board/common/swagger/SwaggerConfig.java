package com.louiekury.board.common.swagger;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.models.PathItem;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(
        info = @Info(title = "Board Service API", version = "v1",
                description = "게시판 목록과 게시글 목록·상세는 로그인 없이 조회할 수 있습니다. 다른 API는 Authorize에 액세스 토큰을 입력하세요."),
        servers = @Server(url = "/"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class SwaggerConfig {

    @Bean
    OpenApiCustomizer optionalPostReadAuthentication() {
        return openApi -> {
            for (String path : List.of("/api/posts", "/api/posts/{postUuid}")) {
                PathItem pathItem = openApi.getPaths().get(path);
                if (pathItem != null && pathItem.getGet() != null) {
                    pathItem.getGet().setSecurity(List.of(
                            new io.swagger.v3.oas.models.security.SecurityRequirement().addList("bearerAuth"),
                            new io.swagger.v3.oas.models.security.SecurityRequirement()));
                }
            }
        };
    }

}
