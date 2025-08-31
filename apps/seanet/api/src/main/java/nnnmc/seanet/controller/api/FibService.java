package nnnmc.seanet.controller.api;

import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;



public interface FibService{
	//rib
	public static final int PRIORITY_OFFSET = 3000;
	//preactive
	public static final int BASE_PRIORITY = 3500;
	//reactive
	public static final int FIBTABLE_BASEENTRY_PRIORITY=4000;

	public static final int PRIORITY_MULTIPLIER = 1;

	public static final String  DEFAULT_ROUTE_IPV4 ="0.0.0.0/0";
	public static final String  DEFAULT_ROUTE_IPV6 ="::/0";

	public int getIpv6FibBaseTableId();
	public int getIpv4FibBaseTableId();
	public boolean getFibTablesStoredStateByDeviceId(DeviceId deviceId);
	public boolean getFibInstructionBlocksStoredStateByDeviceId(DeviceId deviceId);
	public void submit(ConnectPoint inport,IpPrefix dstPrefix,Interface egressInterface,MacAddress nexthopMacAddress,int priority,boolean isHost);

	public void withdrawByDeviceId(DeviceId deviceId);
	public void withdrawByIpPrefix(DeviceId deviceId,IpPrefix prefix,boolean isHost);

}
