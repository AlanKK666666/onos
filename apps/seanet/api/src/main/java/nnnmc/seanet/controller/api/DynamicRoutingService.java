package nnnmc.seanet.controller.api;

import java.util.Optional;
import java.util.Set;

import org.onosproject.net.DeviceId;

import com.fasterxml.jackson.databind.JsonNode;

public interface DynamicRoutingService{
	public DeviceId getDeviceIdByVmIp(String vmIp);
	
	void addListener(DynamicRoutingListener dynamicRoutingListener);
	void removeListener(DynamicRoutingListener dynamicRoutingListener);
	
	JsonNode ribUpdate(Optional<JsonNode> params, String remoteIp);
	
	public void adminAdd(DynamicRoutingEntry dynamicRoutingEntry);
	public void adminDel(DynamicRoutingEntry dynamicRoutingEntry);
	public Set<DynamicRoutingEntry> adminList();
	public void executeDynamicRoutingConfig(String deviceId);
	public void clearDynamicRoutingConfig(String deviceId);
}
