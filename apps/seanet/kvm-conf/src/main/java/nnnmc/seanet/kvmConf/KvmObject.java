package nnnmc.seanet.kvmConf;

import java.util.List;

public class KvmObject {
	private String name;
	private String managementPortMacAddress;
	private String managementIp;
	private List<KvmExchangePort> exchangePorts;
	private String imgName;
	
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getManagementPortMacAddress() {
		return managementPortMacAddress;
	}
	public void setManagementPortMacAddress(String managementPortMacAddress) {
		this.managementPortMacAddress = managementPortMacAddress;
	}
	public List<KvmExchangePort> getExchangePorts() {
		return exchangePorts;
	}
	public void setExchangePorts(List<KvmExchangePort> exchangePorts) {
		this.exchangePorts = exchangePorts;
	}
	public String getManagementIp() {
		return managementIp;
	}
	public void setManagementIp(String managementIp) {
		this.managementIp = managementIp;
	}
	public String getImgName() {
		return imgName;
	}
	public void setImgName(String imgName) {
		this.imgName = imgName;
	}
	
}
