package com.twithu.code0platform.ratelimiter.annotation;

import com.twithu.code0platform.ratelimiter.enums.RateLimitType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    // 限流key前缀
    String key() default "";
    // 限流阈值 (时间窗口内允许的最大数量)
    int rate() default 10;
    // 限流时间窗口（秒）
    int rateInterval() default 1;
    // 限流类型
    RateLimitType limitType() default RateLimitType.USER;
    // 限流提示词
    String message() default "请求过于频繁，清稍后再试";
}
