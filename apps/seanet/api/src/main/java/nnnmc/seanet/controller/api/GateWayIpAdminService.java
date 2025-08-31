package nnnmc.seanet.controller.api;

import java.util.Set;

import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;

public interface GateWayIpAdminService {
    public String test();
    String addGateWay(Interface gatewayIntf, String type);
    String delGateWay(ConnectPoint connectPoint, String name, String type);
    String showGateWay(DeviceId deviceId);
    public Set<Interface> getGateWay(DeviceId deviceId);
    public DeviceId getDeviceByIp(IpAddress ip);
}
