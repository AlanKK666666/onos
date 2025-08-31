package nnnmc.seanet.tempflowrule.util;

import org.apache.commons.lang.math.RandomUtils;

/**
 * @author puhaiyang
 * @since 2022/12/5 16:26
 * RequestUtil
 */
public final class RequestUtil {
    /**
     * 生成一个questId
     *
     * @return random int
     */
    public static int genRequestId() {
        return RandomUtils.nextInt();
    }

    /**
     * 时间戳-秒
     */
    public static int timestampSecods() {
        return Long.valueOf(System.currentTimeMillis() / 1000).intValue();
    }
}
