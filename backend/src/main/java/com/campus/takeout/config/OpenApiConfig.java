package com.campus.takeout.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档基础信息（Knife4j / springdoc）。
 * 访问地址：http://localhost:8080/api/doc.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI campusOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("P10 校园外卖点餐系统 API")
                .version("0.1.0")
                .description("统一前缀 /api，统一响应结构 {code, message, data}"));
    }
}
