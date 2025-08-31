package nnnmc.seanet.multicast.service;

import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;

public interface MulticastFlowService {
    int TABLE_0 = 0;
    int TABLE_6 = 6;
    // multicast table
    int SEA_ID_TABLE_ID = 25;
    int IP_CHANGE_TABLE_ID = 30;
    int IP_CHANGE_TABLE_INDEX_MIN = 0;
    int IP_CHANGE_TABLE_INDEX_MAX = 2047;
    int MULTICASTDATA_1_TABLE_ID = 31;
    int MULTICASTDATA_2_TABLE_ID = 32;
    // OFIB STEP1 table
    int OFIB_STEP1_TABLE_ID = 45;
    int TABLE_53 = 53;
    // inport
    short INPORT_OFFSET = 0;
    short INPORT_LEN = 16;
    // ipv6 src
    short IPV6_SRC_OFFSET = 64;// 8 * 8; short IPV6_SRC_LEN = 128;// 16 * 8;
    // dst seaid
    short DST_SEAID_OFFSET = 0; // table25 matchField offset;
    short DST_SEAID_LEN = 160;
    // priority
    int PRIORITY_DEFAULT_MULTICASTDATA = 3001;// multicast data int PRIORITY_DEFAULT_APPSERV = 4300;// seaep
    // MASK
    String SEAID_FULL_MASK = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
    String SEAID_EMPTY_MASK = "0000000000000000000000000000000000000000";
    String IPV6_FULL_MASK = "FFFFFFFFFFFFFFFF";
    String IPV6_EMPTY_MASK = "0000000000000000";
    // packetmetadata
    // local
    short PACKETMETADATA_LOCAL_OFFSET = 0;
    short PACKETMETADATA_LOCAL_LEN = 1;
    // direct_underlay_for_OFIB1
    short PACKETMETADATA_DIRECT_UNDER_OFFSET = 9;
    short PACKETMETADATA_DIRECT_UNDER_LEN = 1;
    // src index
    short PACKETMETADATA_SRCINDEX_OFFSET = 20; // 2*8+4;
    short PACKETMETADATA_SRCINDEX_LEN = 4;
    // ext_dst_flag
    short PACKETMETADATA_EXT_DST_FLAG_OFFSET = 9;
    short PACKETMETADATA_EXT_DST_FLAG_LEN = 1;
    // IrA_Type
    short PACKETMETADATA_IRA_TYPE_OFFSET = 24;
    short PACKETMETADATA_IRA_TYPE_LEN = 4;
    // next ip
    short PACKETMETADATA_NXT_IP = 352; // 7*32+128;
    short PACKETMETADATA_NXT_IP_LEN = 128;
    // EXT_NA
    short PACKETMETADATA_EXTNA_OFFSET = 352; // 3*32+128+128;
    short PACKETMETADATA_EXTNA_LEN = 128;
    // flowmetadata in multicast data 2
    // flowMetadata for table 25
    int FLOWMETADATA_TABLE25_LEN = 18;
    int FLOWMETADATA_TABLE30_LEN = 17;
    int TABLE25_ACTION_OFFSET_MULTICAST = 1;
    int FLOWMETADATA_ACTION_OFFSET = 0;
    int FLOWMETADATA_ACTION_OFFSET_BYTES = 1;
    int FLOWMETADATA_NUM_OFFSET = FLOWMETADATA_ACTION_OFFSET_BYTES;
    int FLOWMETADATA_NUM_BYTES = 1;
    int FLOWMETADATA_INDEX_OFFSET = FLOWMETADATA_NUM_OFFSET + FLOWMETADATA_NUM_BYTES;
    int FLOWMETADATA_INDEX_BYTES = 2;
    // ip
    short FLOWMETADATA_LOCAL_OFFSET = 0;
    short FLOWMETADATA_LOCAL_LEN_BYTES = 16;// bytes
    // src index
    short FLOWMETADATA_SRCINDEX_OFFSET = 16;
    short FLOWMETADATA_SRCINDEX_LEN_BYTES = 2;

    enum Command {
        INIT,
        ADD,
        REMOVE,
        UPDATE
    }

    /**
     * 删除指定设备上的由当前应用下发的所有表项
     *
     * @param deviceId 指定设备
     */
    void removeAllEntries(DeviceId deviceId);

    /**
     * 下发或删除组播数据表1的表项
     *
     * @param command      {@link Command} 操作命令
     * @param deviceId     设备ID
     * @param isLittleNode deviceId设备是不是小节点
     * @param seaIdInfo    当前组播树信息
     * @return 生成的flowRule
     */
    FlowRule addOrRemoveData1Entry(Command command, DeviceId deviceId, boolean isLittleNode, MulticastSeaIdInfo seaIdInfo);

    /**
     * 下发或删除组播数据表2的表项
     *
     * @param command  {@link Command} 操作命令
     * @param deviceId 设备ID
     * @param index    数据表2的index
     * @param isp      运营商类型的 {@code org.onosproject.net.Device.ISPType.type}
     * @param ip       IP地址
     * @return 生成的flowRule
     */
    FlowRule addOrRemoveData2Entry(Command command, DeviceId deviceId, Long index, int isp, Ip6Address ip);

    /**
     * 更新组播数据表2的IP，IP改变，index保持不变
     *
     * @param deviceId 设备ID
     * @param oldIp    旧IP（被替换的IP）
     * @param newIp    新IP
     * @return 数据表2的index
     */
    long updateTable2Ip(DeviceId deviceId, Ip6Address oldIp, Ip6Address newIp);

    // 设备下线，删除IP和表项

    /**
     * 删除组播数据表2
     *
     * @param deviceId 设备ID
     * @param ip       要删除的IP
     * @return 删除的index
     */
    long removeTable2Ip(DeviceId deviceId, Ip6Address ip);

    /**
     * 删除指定设备上的组播数据表2的所有表项
     *
     * @param deviceId 设备ID
     * @return 是否删除成功
     */
    boolean removeTable2ByDevice(DeviceId deviceId);
}
