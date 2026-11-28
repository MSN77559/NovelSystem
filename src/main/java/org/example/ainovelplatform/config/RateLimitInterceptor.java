package org.example.ainovelplatform.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.ErrorCode;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateIntervalUnit;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RedissonClient redissonClient;

    // 速率：每 60 秒产生 10 个令牌（桶容量也是 10）
    private static final int RATE = 10;
    private static final int WINDOW_SECONDS = 60;
    private static final String KEY_PREFIX = "rate:limit:";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) {
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }

        String ip = getClientIp(request);
        String uri = request.getRequestURI();
        String key = KEY_PREFIX + uri + ":" + ip;

        // 拿到这个 IP 对应的令牌桶
        RRateLimiter rateLimiter = redissonClient.getRateLimiter(key);

        // 设置速率：每 60 秒 10 个令牌
        rateLimiter.trySetRate(RateType.OVERALL, RATE, WINDOW_SECONDS, RateIntervalUnit.SECONDS);

        // 尝试拿 1 个令牌，拿不到就拒绝
        if (!rateLimiter.tryAcquire(1)) {
            throw new BusinessException(ErrorCode.RATE_LIMITED);
        }

        return true;
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.split(",")[0].trim();
        }
        ip = request.getHeader("X-Real-IP");
        if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
            return ip;
        }
        return request.getRemoteAddr();
    }
}