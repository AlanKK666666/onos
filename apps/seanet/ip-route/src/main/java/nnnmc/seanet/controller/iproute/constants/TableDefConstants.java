package nnnmc.seanet.controller.iproute.constants;

/**
 * @author puhaiyang
 * @since 2023/1/3 8:58
 * table definition<br>
 * tableId取值范围:0~63
 */
public final class TableDefConstants {
    /**
     * 主机路由表-ipv6
     */
    public static final int IPV6_FIB_HOST_TABLE_ID_VALUE = 53;
    /**
     * 主机路由表-ipv4
     */
    public static final int IPV4_FIB_HOST_TABLE_ID_VALUE = 55;
    /**
     * 子网路由表-ipv6
     */
    public static final int IPV6_FIB_SUBNET_TABLE_ID_VALUE = 54;
    /**
     * 子网路由表-ipv4
     */
    public static final int IPV4_FIB_SUBNET_TABLE_ID_VALUE = 56;
    /**
     * ARP路由表-ipv6
     */
    public static final int IPV6_FIB_ARP_TABLE_ID_VALUE = 57;
    /**
     * ARP路由表-ipv4
     */
    public static final int IPV4_FIB_ARP_TABLE_ID_VALUE = 59;
}
