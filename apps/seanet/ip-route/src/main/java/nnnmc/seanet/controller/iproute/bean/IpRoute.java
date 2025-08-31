package nnnmc.seanet.controller.iproute.bean;

import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.common.util.CommonUtil;
import nnnmc.seanet.common.util.IpNetUtil;
import nnnmc.seanet.controller.iproute.util.ConfigUtil;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.HostId;
import org.onosproject.net.intf.Interface;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.OFMatchXSelector;

import java.util.HashMap;
import java.util.Map;

/**
 * @author puhaiyang
 * @since 2023/11/14 15:17
 * IpRoute
 */
public class IpRoute {
    /**
     * 对应的路由设备ID
     */
    private DeviceId deviceId;
    /**
     * ip前缀
     */
    private IpPrefix dstPrefix;

    /**
     * 出口接口id,egressPortId <br>
     * portNumber mac vlan
     */
    private InterfaceId egressPortId;

    /**
     * 优先级
     */
    private int priority = CommonConstants.BASE_PRIORITY;

    /**
     * neighborIndex
     */
    private Integer neighborIndex;

    /**
     * 主机地址/下一跳主机地址<br>
     * 需思考下此字段的作用
     */
    private IpAddress hostIpAddr;

    /**
     * 下一跳HostId
     */
    private HostId nextHopHostId;

    public static IpRoute valueOf(Map<String, Object> map) {
        if (map == null) {
            return null;
        }
        String deviceIdStr = CommonUtil.getStringValue(map.get("deviceId"));
        String dstPrefixStr = CommonUtil.getStringValue(map.get("dstPrefix"));
        Integer neighborIndex = CommonUtil.getIntegerValue(map.get("neighborIndex"));
        String hostIpAddrStr = CommonUtil.getStringValue(map.get("hostIpAddr"));
        String nextHopHostIdStr = CommonUtil.getStringValue(map.get("nextHopHostId"));
        String egressPortStr = CommonUtil.getStringValue(map.get("egressPortId"));

        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        IpPrefix dstPrefix = IpPrefix.valueOf(dstPrefixStr);
        IpAddress hostIpAddr = null;
        if (StringUtils.isNotBlank(hostIpAddrStr)) {
            hostIpAddr = IpAddress.valueOf(hostIpAddrStr);
        }
        HostId hostId = HostId.NONE;
        if (StringUtils.isNotBlank(nextHopHostIdStr)) {
            hostId = HostId.hostId(nextHopHostIdStr);
        }

        IpRoute ipRoute = new IpRoute();
        ipRoute.setDeviceId(deviceId);
        ipRoute.setDstPrefix(dstPrefix);
        ipRoute.setNeighborIndex(neighborIndex);
        ipRoute.setHostIpAddr(hostIpAddr);
        ipRoute.setNextHopHostId(hostId);
        // egress port
        if (StringUtils.isNotBlank(egressPortStr)) {
            ipRoute.setEgressPortId(InterfaceId.interfaceId(egressPortStr));
        }
        return ipRoute;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("dstPrefix", dstPrefix.toString());
        map.put("neighborIndex", neighborIndex);
        if (hostIpAddr != null) {
            map.put("hostIpAddr", hostIpAddr.toString());
        }
        map.put("egressPortId", egressPortId.toString());
        map.put("nextHopHostId", nextHopHostId.toString());
        return map;
    }

    @Deprecated
    public Map<String, Object> devicePrefixMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("dstPrefix", dstPrefix.toString());
        return map;
    }

    public Map<String, Object> deviceNextHopAddrMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("hostIpAddr", hostIpAddr.toString());
        return map;
    }

    public Map<String, Object> deviceMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        return map;
    }

    public Map<String, Object> deviceNextHopHostIdMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("nextHopHostId", nextHopHostId.toString());
        return map;
    }

    public Map<String, Object> deviceNeighborIndexMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("neighborIndex", neighborIndex);
        return map;
    }

    public IpRoute(DeviceId deviceId, IpPrefix dstPrefix, Interface egressInterface, HostId nextHopHostId, IpAddress hostIpAddr) {
        this.deviceId = deviceId;
        this.dstPrefix = dstPrefix;
        this.egressPortId = new InterfaceId(egressInterface.mac(), egressInterface.vlan(), egressInterface.connectPoint().port());
        this.hostIpAddr = hostIpAddr;
        this.nextHopHostId = nextHopHostId;
    }

    public IpRoute() {
    }

    public IpRoute(DeviceId deviceId, IpPrefix dstPrefix) {
        this.deviceId = deviceId;
        this.dstPrefix = dstPrefix;
    }

    public static IpRoute valueOf(RibEntry ribEntry) {
        IpRoute ipRoute = new IpRoute();
        ipRoute.setDeviceId(ribEntry.deviceId());
        ipRoute.setDstPrefix(ribEntry.prefix());
        return ipRoute;
    }

    public static IpRoute valueOf(DeviceId deviceId, IpPrefix prefix) {
        IpRoute ipRoute = new IpRoute();
        ipRoute.setDeviceId(deviceId);
        ipRoute.setDstPrefix(prefix);
        return ipRoute;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(DeviceId deviceId) {
        this.deviceId = deviceId;
    }

    /**
     * 获取对应的getSelector
     */
    public OFMatchXSelector getSelector() {
        OFMatchXSelector selector = new OFMatchXSelector();
        if (isIpv4()) {
            selector.addOFMatchX("IPV4_DST", FieldId.PACKET, (16 * 8), (4 * 8), CommonUtil.intToHex(dstPrefix.getIp4Prefix().address().toInt()), IpNetUtil.getIpv4Netmask(dstPrefix.prefixLength()));
        } else {
            selector.addOFMatchX("IPV6_DST", FieldId.PACKET, (24 * 8), (16 * 8), CommonUtil.bytesToHex(dstPrefix.getIp6Prefix().address().toOctets()), IpNetUtil.getIpv6Netmask(dstPrefix.prefixLength()));
        }
        return selector;
    }

    /**
     * 是否为主机路由
     */
    public boolean isHostRouting() {
        return isIpv4() ? dstPrefix.prefixLength() == IpPrefix.MAX_INET_MASK_LENGTH : dstPrefix.prefixLength() == IpPrefix.MAX_INET6_MASK_LENGTH;
    }

    /**
     * 跳转到邻接表的tableId,host或lpm表
     */
    public int gotoNeighbourSourceTableId() {
        return isIpv4() ? (isHostRouting() ? ConfigUtil.ipv4FibHostTableId : ConfigUtil.ipv4FibSubnetTableId) : (isHostRouting() ? ConfigUtil.ipv6FibHostTableId : ConfigUtil.ipv6FibSubnetTableId);
    }

    /**
     * 邻接表的tableId
     */
    public int gotoNeighbourTableId() {
        return isIpv4() ? ConfigUtil.ipv4NeighborTableId : ConfigUtil.ipv6NeighborTableId;
    }

    /**
     * 是否为默认路由
     */
    public boolean isDefaultRouting() {
        return StringUtils.equalsAny(dstPrefix.toString(), CommonConstants.DEFAULT_ROUTE_IPV4, CommonConstants.DEFAULT_ROUTE_IPV6);
    }

    /**
     * 跳转到邻接表的tableId<br><br><p>
     * 同gotoArpSourceTableId<p>
     */
    public int tableId() {
        return gotoNeighbourSourceTableId();
    }

    /**
     * hostTableId<br>
     * 根据ip类型自动区分
     */
    public int hostTableId() {
        return isIpv4() ? ConfigUtil.ipv4FibHostTableId : ConfigUtil.ipv6FibHostTableId;
    }

    public boolean isIpv4() {
        if (dstPrefix != null) {
            return dstPrefix.isIp4();
        } else {
            return hostIpAddr.isIp4();
        }
    }

    public boolean isIpv6() {
        return dstPrefix.isIp6();
    }

    public IpPrefix getDstPrefix() {
        return dstPrefix;
    }

    public void setDstPrefix(IpPrefix dstPrefix) {
        this.dstPrefix = dstPrefix;
    }

    public int getPriority() {
        return priority;
    }

    public static int flowRulePriority() {
        return CommonConstants.BASE_PRIORITY;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    @Override
    public String toString() {
        return "IpRoute{" +
                "deviceId=" + deviceId +
                ", dstPrefix=" + dstPrefix +
                ", egressPortId=" + egressPortId +
                ", priority=" + priority +
                ", neighborIndex=" + neighborIndex +
                ", hostIpAddr=" + hostIpAddr +
                ", nextHopHostId=" + nextHopHostId +
                '}';
    }

    /**
     * lpmTable id,ipv4/ipv6 lpm table
     *
     * @return lpm tableId
     */
    public int lpmTableId() {
        return isIpv4() ? ConfigUtil.ipv4FibSubnetTableId : ConfigUtil.ipv6FibSubnetTableId;
    }

    /**
     * 下一跳的IP
     *
     * @return IpAddress
     */
    public IpAddress nextHopIp() {
        return hostIpAddr;
    }

    public long neighbourIndex() {
        return neighborIndex;
    }

    public int neighbourTableId() {
        return isIpv4() ? ConfigUtil.ipv4NeighborTableId : ConfigUtil.ipv6NeighborTableId;
    }

    public Integer getNeighborIndex() {
        return neighborIndex;
    }

    public void setNeighborIndex(Integer neighborIndex) {
        this.neighborIndex = neighborIndex;
    }

    public IpAddress getHostIpAddr() {
        return hostIpAddr;
    }

    public void setHostIpAddr(IpAddress hostIpAddr) {
        this.hostIpAddr = hostIpAddr;
    }

    public HostId getNextHopHostId() {
        return nextHopHostId;
    }

    public void setNextHopHostId(HostId nextHopHostId) {
        this.nextHopHostId = nextHopHostId;
    }

    public InterfaceId getEgressPortId() {
        return egressPortId;
    }

    public void setEgressPortId(InterfaceId egressPortId) {
        this.egressPortId = egressPortId;
    }
}
