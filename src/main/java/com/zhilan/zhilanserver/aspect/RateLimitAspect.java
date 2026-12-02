package com.zhilan.zhilanserver.aspect;

import com.zhilan.zhilanserver.annotation.RateLimit;
import com.zhilan.zhilanserver.common.BusinessException;
import com.zhilan.zhilanserver.constant.RedisKeyConstants;
import com.zhilan.zhilanserver.enums.RateLimitDimension;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

/**
 * 限流切面：拦截标注了 @RateLimti 的方法
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private static final String UNKNOWN = "unknown";

    private final StringRedisTemplate stringRedisTemplate;
    private final DefaultRedisScript<Long> rateLimitScript;

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        // 组装限流 Key
        String key = buildKey(joinPoint, rateLimit);

        // 准备脚本参数
        long now = System.currentTimeMillis();
        long windowMillis = rateLimit.window() * 1000L;
        // member 必须唯一，否则ZSet 会覆盖，限流失效
        String member = now + ":" + UUID.randomUUID();

        // 执行 Lua （原子）
        Long allowed = stringRedisTemplate.execute(
                rateLimitScript,
                List.of(key),
                String.valueOf(now),
                String.valueOf(windowMillis),
                String.valueOf(rateLimit.count()),
                member);

        // 判断结果
        if (allowed == null || allowed == 0L) {
            log.warn("[限流] 触发限流 key={} count={} window={}s",
                    key, rateLimit.count(), rateLimit.window());
           throw new BusinessException(429, rateLimit.message());
        }

        // 放行 -> 执行目标方法
        return joinPoint.proceed();
    }

    /**
     * 组装限流 key
     * 格式：limit:{业务标识}:{维度值}
     */

    private String buildKey(ProceedingJoinPoint joinPoint, RateLimit rateLimit) {
        // 业务标识：注解里没写就用“类名.方法名”
        String bizKey = rateLimit.key();
        if (bizKey == null || bizKey.isBlank()) {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            bizKey = method.getDeclaringClass().getSimpleName() + "." + method.getName();
        }

        String prefix = RedisKeyConstants.RATE_LIMIT_KEY + bizKey;

        return switch (rateLimit.dimension()) {
            case GLOBAL -> prefix;
            case IP -> prefix + ":" + getClientIp();
            case USER -> prefix + ":" + getUserId();
        };
    }

    /**
     * 取当前用户 id
     * 本项目用请求头 X-User-Id 模拟登录态；拿不到时退化为 unknown
     * （真实项目应从 ThreadLocal / JWT 取）
     */
    private String getUserId() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return UNKNOWN;
        }
        String userId = request.getHeader("X-User-Id");
        return (userId == null || userId.isBlank()) ? UNKNOWN : userId;
    }

    /**
     * 取客户端真实 IP
     * 注意：经过 Nginx 等代理后，remoteAddr 是代理 IP，真实 IP 在 X-Forwarded-For 里
     */
    private String getClientIp() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return UNKNOWN;
        }

        // X-Forwarded-For 格式：客户端IP, 代理1, 代理2
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank() && !UNKNOWN.equalsIgnoreCase(forwarded)) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }

        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }

        String remoteAddr = request.getRemoteAddr();
        return (remoteAddr == null || remoteAddr.isBlank()) ? UNKNOWN : remoteAddr;
    }

    private HttpServletRequest getRequest() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getRequest();
    }
}
