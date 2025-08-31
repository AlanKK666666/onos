package nnnmc.seanet.deviceInfo;

import com.fasterxml.jackson.databind.node.ObjectNode;

public interface DeviceInfoService {
	ObjectNode getDevice();
	void setDevice(ObjectNode device);
}
