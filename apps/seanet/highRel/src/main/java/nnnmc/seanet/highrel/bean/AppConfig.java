package nnnmc.seanet.highrel.bean;


import static nnnmc.seanet.highrel.OsgiPropertyConstants.HIGH_REL_IDLE_TIME_DEFAULT;

/**
 * 配置信息
 *
 * @author fany
 * @since 2023/12/13
 **/
public class AppConfig {
    private static int highRelIdleTime = HIGH_REL_IDLE_TIME_DEFAULT;

    public static int getHighRelIdleTime() {
        return highRelIdleTime;
    }

    public static void setHighRelIdleTime(int highRelIdleTime) {
        AppConfig.highRelIdleTime = highRelIdleTime;
    }

}
