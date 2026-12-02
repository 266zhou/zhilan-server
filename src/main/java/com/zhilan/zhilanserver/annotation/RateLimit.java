package com.zhilan.zhilanserver.annotation;

import com.zhilan.zhilanserver.enums.RateLimitDimension;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口限流注解
 * 用法示例：
 * @RateLimit(key = "seckill", count = 5, window = 1, dimension = USER)
 * public Result<Void> seckill(...) { ... }
 *  同一用户每 1 秒最多 5 次
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /** 业务标识，用来区分不同接口的限流 key。不填则用"类名.方法名" */
    String key() default "";

    /** 窗口内允许的最大请求数 */
    int count() default 10;

    /** 窗口大小（秒） */
    int window() default 1;

    /** 限流维度 */
    RateLimitDimension dimension() default RateLimitDimension.GLOBAL;

    /** 被限流时的提示信息 */
    String message() default "操作太频繁了，请稍后再试";
}
