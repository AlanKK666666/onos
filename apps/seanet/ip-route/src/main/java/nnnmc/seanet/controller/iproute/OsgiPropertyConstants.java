package nnnmc.seanet.controller.iproute;

import static nnnmc.seanet.controller.iproute.constants.TableDefConstants.IPV4_FIB_ARP_TABLE_ID_VALUE;
import static nnnmc.seanet.controller.iproute.constants.TableDefConstants.IPV4_FIB_HOST_TABLE_ID_VALUE;
import static nnnmc.seanet.controller.iproute.constants.TableDefConstants.IPV4_FIB_SUBNET_TABLE_ID_VALUE;
import static nnnmc.seanet.controller.iproute.constants.TableDefConstants.IPV6_FIB_ARP_TABLE_ID_VALUE;
import static nnnmc.seanet.controller.iproute.constants.TableDefConstants.IPV6_FIB_HOST_TABLE_ID_VALUE;
import static nnnmc.seanet.controller.iproute.constants.TableDefConstants.IPV6_FIB_SUBNET_TABLE_ID_VALUE;

/**
 * @author puhaiyang
 * @since 2022/12/6 13:56
 * OsgiPropertyConstants
 */
public final class OsgiPropertyConstants {
    private OsgiPropertyConstants() {
    }

    /**
     * 主机路由表-ipv6
     */
    public static final String IPV6_FIB_HOST_TABLE_ID = "ipv6FibHostTableId";
    public static final int IPV6_FIB_HOST_TABLE_ID_DEFAULT = IPV6_FIB_HOST_TABLE_ID_VALUE;

    /**
     * 主机路由表-ipv4
     */
    public static final String IPV4_FIB_HOST_TABLE_ID = "ipv4FibHostTableId";
    public static final int IPV4_FIB_HOST_TABLE_ID_DEFAULT = IPV4_FIB_HOST_TABLE_ID_VALUE;
    /**
     * 子网路由表-ipv6
     */
    public static final String IPV6_FIB_SUBNET_TABLE_ID = "ipv6FibSubnetTableId";
    public static final int IPV6_FIB_SUBNET_TABLE_ID_DEFAULT = IPV6_FIB_SUBNET_TABLE_ID_VALUE;

    /**
     * 子网路由表-ipv4
     */
    public static final String IPV4_FIB_SUBNET_TABLE_ID = "ipv4FibSubnetTableId";
    public static final int IPV4_FIB_SUBNET_TABLE_ID_DEFAULT = IPV4_FIB_SUBNET_TABLE_ID_VALUE;
    /**
     * ARP路由表-ipv6
     */
    public static final String IPV6_FIB_ARP_TABLE_ID = "ipv6FibArpTableId";
    public static final int IPV6_FIB_ARP_TABLE_ID_DEFAULT = IPV6_FIB_ARP_TABLE_ID_VALUE;

    /**
     * ARP路由表-ipv4
     */
    public static final String IPV4_FIB_ARP_TABLE_ID = "ipv4FibArpTableId";
    public static final int IPV4_FIB_ARP_TABLE_ID_DEFAULT = IPV4_FIB_ARP_TABLE_ID_VALUE;

    public static final String ENABLE_PING = "enablePing";
    public static final boolean DEFAULT_ENABLE_PING = false;
    /**
     * DEFAULT_ENABLE_DEBUG
     */
    public static final boolean DEFAULT_ENABLE_DEBUG = false;
    public static final String enableDebug = "enableDebug";

    public static final int ETH_TABLE_ID_DEFAULT = 0;
    public static final String ipv4TableId = "ipv4TableId";
    public static final int IPV4_TABLE_ID_DEFAULT = 4;

    public static final String IPV6_TABLE_ID = "ipv6TableId";
    public static final int IPV6_TABLE_ID_DEFAULT = 6;

    /**
     * 邻接表超时时间
     */
    public static final String neighbourTemporarySeconds = "neighbourTemporarySeconds";
    public static final int DEFAULT_TEMPORARY = 2 * 60 * 60;

    /**
     * 批量查询网关大小
     */
    public static final String gatewayBatchLimit = "gatewayBatchLimit";
    public static final int GATEWAY_BATCH_LIMIT_DEFAULT = 2000;

    /**
     * gatewayProbeRate,网关探测周期
     */
    public static final String GW_PROBE_RATE = "gwProbeRate";
    /**
     * 网关探测周期默认:30秒
     */
    public static final long GW_PROBE_RATE_DEFAULT = 30000;
    /**
     * HOST_PROBE_RATIO
     */
    public static final String HOST_PROBE_RATIO = "hostProbeRatio";
    /**
     * 主机探测时间的比例，相对于网关探测周期的倍数
     */
    public static final int HOST_PROBE_RATIO_DEFAULT = 3;

}
