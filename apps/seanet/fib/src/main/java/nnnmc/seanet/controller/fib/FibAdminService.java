package nnnmc.seanet.controller.fib;

import java.util.Set;

import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;

public interface FibAdminService {
	Set<FibEntry> adminList(int priority);
    void adminAdd(ConnectPoint inport, IpPrefix prefix, Interface egressInterface, MacAddress nexthop);
    void adminDeleteByDeviceId(DeviceId deviceId);
    void adminDeleteByIpPrefix(DeviceId deviceId,IpPrefix prefix);
    
	//支持存在于store中的任意表项(FlowRuleType.FLOW_MOD)删除，不限于fibApp下发的
	boolean adminDeleteByCookie(DeviceId deviceId,long cookie);	
}
