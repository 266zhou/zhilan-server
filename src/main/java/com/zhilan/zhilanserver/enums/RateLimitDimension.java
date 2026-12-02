package com.zhilan.zhilanserver.enums;

/**
 * 限流维度
 */
public enum RateLimitDimension {

    /** 全局限流：所有调用方共用一个额度 */
    GLOBAL,

    /** 按 IP 限流：每个 IP 独立额度 （防单机刷接口） */
    IP,

    /** 按用户限流：每个登录用户独立额度 */
    USER
}
