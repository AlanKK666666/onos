package nnnmc.seanet.highrel;

/**
 * @author fany
 * @since 2023/11/21
 */
public final class OsgiPropertyConstants {
    private OsgiPropertyConstants() {
    }

    public static final int BASE_PRIORITY = 3500;

    public static final String HIGH_REL_IDLE_TIME = "highRelIdleTime";
    public static final int HIGH_REL_IDLE_TIME_DEFAULT = 3600; // 1h，单位：秒

}
