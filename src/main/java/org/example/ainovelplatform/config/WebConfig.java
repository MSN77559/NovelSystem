package org.example.ainovelplatform.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.security.PrivateKey;

/*注册检票员*/
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;

    @Autowired
    private LoginInterceptor loginInterceptor;

    @Autowired
    private AdminInterceptor adminInterceptor;

    @Autowired
    private AuthorInterceptor authorInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        //限流防刷
        registry.addInterceptor(rateLimitInterceptor)
                        .addPathPatterns("/**")
                        .excludePathPatterns("/swagger-ui/**", "/swagger-resourse","/doc.html","/webjar/**")
                        .order(0);

        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/",
                        "/auth/login",
                        "/auth/register",
                        "/categories/**",
                        "/novels/**",
                        "/rankings/**",
                        "/authors/{authorId}",
                        "/authors/{authorId}/novels",
                        "/home",
                        "/error",
                        "/favicon.ico",
                        "/static/**",
                        "/*.html",
                        "/js/**",
                        "/css/**",
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/v3/api-docs/**"
                )
                .order(1);

        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/admin/**")
                .order(2);

        registry.addInterceptor(authorInterceptor)
                .addPathPatterns("/author/**")
                .excludePathPatterns("/author/register")
                .order(3);
    }

    // 跨域配置合并过来
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
