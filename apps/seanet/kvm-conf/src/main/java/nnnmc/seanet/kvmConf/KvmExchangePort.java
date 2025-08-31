package nnnmc.seanet.kvmConf;

public class KvmExchangePort {
	private String macAddress;
	private String bridgeName;
	private String vxlanTunnelName;
	private String managementIp;
	private int tunnelKey;
	private int portNum;
	private boolean enable = false;
	
	public String getMacAddress() {
		return macAddress;
	}
	public void setMacAddress(String macAddress) {
		this.macAddress = macAddress;
	}
	public String getBridgeName() {
		return bridgeName;
	}
	public void setBridgeName(String bridgeName) {
		this.bridgeName = bridgeName;
	}
	public String getVxlanTunnelName() {
		return vxlanTunnelName;
	}
	public void setVxlanTunnelName(String vxlanTunnelName) {
		this.vxlanTunnelName = vxlanTunnelName;
	}
	public int getTunnelKey() {
		return tunnelKey;
	}
	public void setTunnelKey(int tunnelKey) {
		this.tunnelKey = tunnelKey;
	}
	public int getPortNum() {
		return portNum;
	}
	public void setPortNum(int portNum) {
		this.portNum = portNum;
	}
	public String getManagementIp() {
		return managementIp;
	}
	public void setManagementIp(String managementIp) {
		this.managementIp = managementIp;
	}
	public boolean isEnable() {
		return enable;
	}
	public void setEnable(boolean enable) {
		this.enable = enable;
	}
	@Override
	public String toString() {
		return "KvmExchangePort [macAddress=" + macAddress + ", bridgeName=" + bridgeName + ", vxlanTunnelName="
				+ vxlanTunnelName + ", managementIp=" + managementIp + ", tunnelKey=" + tunnelKey + ", portNum="
				+ portNum + ", enable=" + enable + "]";
	}
}
