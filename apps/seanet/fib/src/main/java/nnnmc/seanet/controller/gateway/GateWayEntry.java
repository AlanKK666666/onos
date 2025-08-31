package nnnmc.seanet.controller.gateway;

import org.onlab.packet.VlanId;

public class GateWayEntry implements Comparable<GateWayEntry>{

	private final String name;
	private final String ips;
	private final String mac;
	private final String connectionPoint;
	private final String type;
	private final VlanId vlan;

	
	public GateWayEntry(VlanId vlan, String name, String mac, String connectionPoint, String type, String ips) {
		this.name = name;
		this.mac = mac;
		this.connectionPoint = connectionPoint;
		this.type = type;
		this.ips = ips;
		this.vlan = vlan;
	}
	


	public String getName() {
		return name;
	}

	public String getMac() {
		return mac;
	}

	public String getConnectionPoint() {
		return connectionPoint;
	}
	
	public String getType() {
		return type;
	}
	
	public String getIps() {
		return ips;
	}

	public VlanId getVlan() {
		return vlan;
	}
	
	@Override
	public String toString() {
		return "GateWayEntry [name=" + name + ", mac=" + mac + ", connectionPoint=" + connectionPoint
				+ ", vlan=" + vlan + ", type=" + type + ", ips=" + ips +  "]";
	}

	@Override
	public int compareTo(GateWayEntry arg0) {
		
		return 0;
	}
	
	
}
