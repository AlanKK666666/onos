package nnnmc.seanet.controller.iproute.util;

import org.onlab.util.Tools;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetField;
import org.onosproject.pof.FieldId;

import java.util.Dictionary;

import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.*;


/**
 * @author puhaiyang
 * @since 2022/12/19 16:39
 * ConfigUtil
 */
public class ConfigUtil {
    /**
     * debugEnable-调试开关
     */
    public static boolean enableDebug = DEFAULT_ENABLE_DEBUG;
    /**
     * ipv6-主机路由表-tableId
     */
    public static int ipv6FibHostTableId = IPV6_FIB_HOST_TABLE_ID_DEFAULT;
    /**
     * ipv4-主机路由表-tableId
     */
    public static int ipv4FibHostTableId = IPV4_FIB_HOST_TABLE_ID_DEFAULT;
    /**
     * ipv6-子网路由表-tableId
     */
    public static int ipv6FibSubnetTableId = IPV6_FIB_SUBNET_TABLE_ID_DEFAULT;
    /**
     * ipv4-子网路由表-tableId
     */
    public static int ipv4FibSubnetTableId = IPV4_FIB_SUBNET_TABLE_ID_DEFAULT;
    /**
     * ipv6-ARP表-tableId
     */
    public static int ipv6FibArpTableId = IPV6_FIB_ARP_TABLE_ID_DEFAULT;
    /**
     * ipv4-ARP表-tableId
     */
    public static int ipv4FibArpTableId = IPV4_FIB_ARP_TABLE_ID_DEFAULT;
    /**
     * table size
     */
    public static final int TABLE_SIZE_DEFAULT = 1024 * 64;
    public static int tableSize = TABLE_SIZE_DEFAULT;

    //USP-ig的local-eth表
    public static int localEthTableId = 64;
    //local-ip表
    public static int localIpTableId = 65;
    //分流表
    public static int dispatchTableId = 0;
    /**
     * gatewayBatchQueryLimit-网关地址批量查询
     */
    public static int gatewayBatchLimit = GATEWAY_BATCH_LIMIT_DEFAULT;
    /**
     * iraTableId
     */
    public static int iraTableId = 15;
    /**
     * srcTableId
     */
    public static int srcTableId = 48;
    /**
     * intTableId
     */
    public static int intTableId = 51;
    /**
     * seaNatTableId
     */
    public static int seaNatTableId = 52;
    /**
     * ipv4TableId
     */
    public static int ipv4TableId = 4;
    /**
     * ipv6TableId
     */
    public static int ipv6TableId = 6;
    /**
     * ipv6NeighborTableId
     */
    public static int ipv6NeighborTableId = 57;
    /**
     * ipv4NeighborTableId
     */
    public static int ipv4NeighborTableId = 59;
    /**
     * 网关告警阈值，不可达3次触发告警
     */
    public static Integer gatewayAlarmThreshold = 3;

    /**
     * 邻接表表项软超时时间,单位秒,默认2小时
     */
    public static Integer neighbourTemporarySeconds = DEFAULT_TEMPORARY;
    /**
     * 网关探测-邻接表软超时续期间隔,默认1小时
     * <br>需要比软超时时间短
     */
    public static Integer neighbourRenewalSeconds = 60 * 60;

    /**
     * gwProbeRate,网关探测周期默认
     */
    public static Long gwProbeRate = GW_PROBE_RATE_DEFAULT;
    /**
     * hostProbeRatio,主机探测时间的比例，相对于网关探测周期的倍数
     */
    public static Integer hostProbeRatio = HOST_PROBE_RATIO_DEFAULT;
    //-------------------------------------- packet_metadata -----------------------------------
    public static OFMatch20 local = new OFMatch20(FieldId.PACKET_METADATA,33,1);
    public static OFMatch20 rFlag = new OFMatch20(FieldId.PACKET_METADATA,43,1);
    public static OFMatch20 ipOffset = new OFMatch20(FieldId.PACKET_METADATA,32*2+16+8,1*8);
    public static OFMatch20 localIp = new OFMatch20(FieldId.PACKET_METADATA, 32*5 + 32 + 32, (16 * 8));
    public static OFMatch20 idpOffset = new OFMatch20(FieldId.PACKET_METADATA,64,8);
    public static OFMatch20 seatlOffset = new OFMatch20(FieldId.PACKET_METADATA,72,1*8);
    public static OFMatch20 rFlagOffset = new OFMatch20(FieldId.PACKET_METADATA,96,1*8);
    public static OFMatch20 gatewayFlag = new OFMatch20(FieldId.PACKET_METADATA, 41, 1);



    public static void update(Dictionary<?, ?> properties) {
        ipv6FibHostTableId = Tools.getIntegerProperty(properties, "ipv6FibHostTableId", IPV6_FIB_HOST_TABLE_ID_DEFAULT);
        ipv4FibHostTableId = Tools.getIntegerProperty(properties, "ipv4FibHostTableId", IPV4_FIB_HOST_TABLE_ID_DEFAULT);
        ipv6FibSubnetTableId = Tools.getIntegerProperty(properties, "ipv6FibSubnetTableId", IPV6_FIB_SUBNET_TABLE_ID_DEFAULT);
        ipv4FibSubnetTableId = Tools.getIntegerProperty(properties, "ipv4FibSubnetTableId", IPV4_FIB_SUBNET_TABLE_ID_DEFAULT);
        ipv6FibArpTableId = Tools.getIntegerProperty(properties, "ipv6FibArpTableId", IPV6_FIB_ARP_TABLE_ID_DEFAULT);
        ipv4FibArpTableId = Tools.getIntegerProperty(properties, "ipv4FibArpTableId", IPV4_FIB_ARP_TABLE_ID_DEFAULT);
        tableSize = Tools.getIntegerProperty(properties, "tableSize", TABLE_SIZE_DEFAULT);
        //default is false
        enableDebug = Boolean.parseBoolean(Tools.get(properties, "enableDebug"));
        neighbourTemporarySeconds = Tools.getIntegerProperty(properties, "neighbourTemporarySeconds", DEFAULT_TEMPORARY);
        gatewayBatchLimit = Tools.getIntegerProperty(properties, "gatewayBatchLimit", GATEWAY_BATCH_LIMIT_DEFAULT);
        gwProbeRate = Tools.getLongProperty(properties, GW_PROBE_RATE);
        gwProbeRate = gwProbeRate == null ? GW_PROBE_RATE_DEFAULT : gwProbeRate;
        hostProbeRatio = Tools.getIntegerProperty(properties, HOST_PROBE_RATIO, HOST_PROBE_RATIO_DEFAULT);
    }
}
