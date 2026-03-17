package com.learn.knowledgesystem.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration                 //跨域配置类
public class WebConfig implements WebMvcConfigurer{
    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        .allowedOrigins(allowedOrigins.split(","))
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(true)
                        .maxAge(3600);
            }
        };
    }

//    静态资源映射（让上传的图片可访问）
@Override
public void addResourceHandlers(ResourceHandlerRegistry registry) {
    // 映射 /uploads/** 到本地磁盘目录 D:/uploads/
    registry.addResourceHandler("/uploads/**")
            .addResourceLocations("file:D:/uploads/");
}

}
