package nnnmc.seanet.tempflowrule.util;

import org.onlab.packet.IpAddress;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * @author puhaiyang
 * @since 2022/12/8 17:32
 * DeviceUtil
 */
public final class DeviceUtil {
    private static Logger log = LoggerFactory.getLogger(DeviceUtil.class);

    /**
     * 接口名称结尾后缀
     */
    public static final String INTRANET_SUFFIX = "-intranet";

    private DeviceUtil() {
    }

    public static IpAddress getIpv6Addr(Interface intf) {
        for (InterfaceIpAddress addr : intf.ipAddressesList()) {
            IpAddress ipAddress = addr.ipAddress();
            if (ipAddress.isIp6()) {
                return ipAddress;
            }
        }
        log.error("[getIpv6Addr] none ipv6 addr.intf:{}", intf.toString());
        return null;
    }

    /**
     * 判断接口是不是内网接口，根据约定，接口名称后缀带有"-intranet"标识的是内网地址
     *
     * @param intef     接口信息
     * @return  true-是内网地址；false-外网地址
     */
    public static boolean isIntranet(Interface intef) {
        return Objects.nonNull(intef) && intef.name().endsWith(INTRANET_SUFFIX);
    }
}
