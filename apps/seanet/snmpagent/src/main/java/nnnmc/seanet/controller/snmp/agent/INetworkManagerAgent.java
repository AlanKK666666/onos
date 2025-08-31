package nnnmc.seanet.controller.snmp.agent;



public interface INetworkManagerAgent {
	public void trap(String oid,String value);
}
