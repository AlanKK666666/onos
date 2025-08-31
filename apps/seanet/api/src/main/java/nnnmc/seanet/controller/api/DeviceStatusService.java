package nnnmc.seanet.controller.api;

public interface DeviceStatusService{
	
	void addListener(DeviceStatusListener listener);
	void removeListener(DeviceStatusListener listener);
}
