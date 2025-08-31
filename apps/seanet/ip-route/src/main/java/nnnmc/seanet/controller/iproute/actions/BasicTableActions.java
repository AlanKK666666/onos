package nnnmc.seanet.controller.iproute.actions;

import org.onlab.packet.*;
import org.onosproject.net.DeviceId;

/**
 * @author puhaiyang
 * @since 2023/11/20 17:57
 * 基础表actions
 */
public interface BasicTableActions {
    /**
     * addRemoveEthTableEntry
     */
    void addRemoveEthTableEntry(DeviceId deviceId, int priority, int inPort, MacAddress ethDst,
                                int vlanId, int gotoTableId, boolean add);
    /**
     * addRemoveIpv4TableEntry
     *
     * @param deviceId  deviceId
     * @param priority  priority
     * @param ip4Prefix ip4Prefix
     * @param flag      flag
     * @param add       add
     */
    void addRemoveIpv4TableEntry(DeviceId deviceId, int priority, Ip4Prefix ip4Prefix, int flag, boolean add);

    /**
     * addRemoveIpv6TableEntry
     *
     * @param deviceId  deviceId
     * @param priority  priority
     * @param ip6Prefix ip6Prefix
     * @param add       add
     */
    void addRemoveLocalIpvTableEntry(DeviceId deviceId, int priority, Ip6Prefix ip6Prefix, long  blockCookie, boolean add);


    /**
     * addSrcTableEntry
     */
    void addSrcTableEntry(DeviceId deviceId, Integer ispType, IpAddress srcIpv6);

    /**
     * removeSrcTableEntry
     */
    void removeSrcTableEntry(DeviceId deviceId, Integer ispType, IpAddress srcIpv6);
}
