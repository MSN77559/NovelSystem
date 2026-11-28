package org.example.ainovelplatform.config;


import io.jsonwebtoken.Claims;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.Constant;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.common.Jwt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Autowired
    private Jwt jwt;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }

        String token = request.getHeader("Authorization");

        if (token == null || !token.startsWith("Bearer ")) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        token = token.substring(7);

        try {
            Claims claims = jwt.parseToken(token);

            String jti = claims.getId();
            try {
                if (jti != null && Boolean.TRUE.equals(redisTemplate.hasKey(Constant.JWT_BLACKLIST_PREFIX + jti))) {
                    throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
                }
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                log.warn("Redis黑名单检查失败: {}", e.getMessage());
            }

            request.setAttribute("userId", claims.get("userId", Long.class));
            request.setAttribute("username", claims.get("username", String.class));
            @SuppressWarnings("unchecked")
            List<String> roles = claims.get("roles", List.class);
            request.setAttribute("roles", roles != null ? roles : List.of());
            return true;

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {//jwt解析失败
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }
    }
}