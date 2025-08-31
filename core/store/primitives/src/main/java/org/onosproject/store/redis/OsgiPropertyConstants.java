package org.onosproject.store.redis;

/**
 * @author puhaiyang
 * Component properties
 */
public final class OsgiPropertyConstants {
    private OsgiPropertyConstants() {
    }

    public static final String MEMBER_TTL_SECONDS = "memberTtlSeconds";
    public static final int MEMBER_TTL_SECONDS_DEFAULT = 5;

    public static final String MEMBER_WATCHDOG_PERIOD_SECONDS = "memberWatchdogPeriodSeconds";
    public static final int MEMBER_WATCHDOG_PERIOD_SECONDS_DEFAULT = 2;

    public static final String REDISSON_MAX_CLEANUP_DELAY_SECONDS = "redissonMaxCleanupDelaySeconds";
    public static final int REDISSON_MAX_CLEANUP_DELAY_SECONDS_DEFAULT = 5;
}
