package nnnmc.seanet.controller.snmp.agent.util;

/**
 * seanet OID定义
 *
 * @date 2023年3月16日
 * @author luliangwei
 *
 */
public final class SeanetOid {

    /**
     * 集群可用设备数量
     */
    public static final String AVALIABLE_DEV_COUNT = "1.3.6.1.4.1.2021.248.1.0";

    /**
     * packetIn数据包速率 pps
     */
    public static final String PACKET_IN_RATE = "1.3.6.1.4.1.2021.248.2.0";

    /**
     * packet out数据包速率 pps
     */
    public static final String PACKET_OUT_RATE = "1.3.6.1.4.1.2021.248.3.0";

    /**
     * FLOW MOD速率 pps
     */
    public static final String FLOW_MOD_RATE = "1.3.6.1.4.1.2021.248.4.0";

    /**
     * 单节点作为master连接的可用设备数量
     */

    public static final String MASTER_DEVICE_COUNT = "1.3.6.1.4.1.2021.248.5.0";

    /**
     * 集群连接的所有交换机流表总数（暂不支持）
     */
    public static final String CLUSTER_DEVICE_TABLE_COUNT = "1.3.6.1.4.1.2021.248.6.0";

    /**
     * 单节点作为master连接的所有可用交换机流表总数
     */
    public static final String MASTER_DEVICE_TABLE_COUNT = "1.3.6.1.4.1.2021.248.7.0";

    /**
     * 集群连接的所有交换机的流表项总数和(暂不支持)
     */
    public static final String CLUSTER_DEVICE_FLOW_RULE_COUNT = "1.3.6.1.4.1.2021.248.8.0";

    /**
     * 单节点作为master连接的所有交换机的流表项总数和
     */
    public static final String MASTER_DEVICE_FLOW_RULE_COUNT = "1.3.6.1.4.1.2021.248.9.0";

    /**
     * 设备变为不可用
     */
    public static final String DEVICE_CHANGE_UNAVALIABLE = "1.3.6.1.4.1.2021.249.2.0";

    /**
     * 端口添加成功
     */
    public static final String PORT_ADDED = "1.3.6.1.4.1.2021.249.3.0";

    /**
     * 端口删除成功
     */
    public static final String PORT_REMOVED = "1.3.6.1.4.1.2021.249.4.0";

    /**
     * pof角色切换
     */
    public static final String MASTER_CHANGED = "1.3.6.1.4.1.2021.249.1.0";




    //===============================================系统OID=============================================================
    /**
     * 系统内存大小
     */
    public static final String TOTAL_MEM = "1.3.6.1.4.1.2021.4.5.0";

    /**
     * 系统空闲内存
     */
    public static final String FREE_MEM = "1.3.6.1.4.1.2021.4.11.0";

    /**
     * 总磁盘大小
     */
    public static final String TOTAL_DISK = "1.3.6.1.4.1.2021.9.1.6.0";

    /**
     * 空闲磁盘大小
     */
    public static final String FREE_DISK = "1.3.6.1.4.1.2021.9.1.7.0";

    /**
     * CPU用户使用率
     */
    public static final String CPU_USER_INFO = "1.3.6.1.4.1.2021.11.9.0";

    /**
     * cpu系统使用率
     */
    public static final String CPU_SYSTEM_INFO = "1.3.6.1.4.1.2021.11.10.0";

    /**
     * cpu空闲率
     */
    public static final String CPU_IDLE = "1.3.6.1.4.1.2021.11.11.0";

}
