package nnnmc.seanet.controller.hca.event;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

public class DeviceEvent implements Event{
	private List<Listener> listeners = new ArrayList<Listener>();
	private ObjectNode deviceInfo = new ObjectMapper().createObjectNode();
	private ObjectNode currentDevice = new ObjectMapper().createObjectNode();
	
	@Override
	public void addListener(Listener listener) {
		listeners.add(listener);
		if(!deviceInfo.isEmpty()) {
			notifyListener();
		}		
	}
	
	@Override
	public void deleteListener(Listener listener) {
		if(listeners.contains(listener)) {
			listeners.remove(listener);
			
		}	
	}
	
	@Override
	public void notifyListener() {
		int size = listeners.size(); 
//		System.out.print("\n listenerSize = "+size);
		for(int i = 0; i < size; i++){  
			Listener listener = (Listener)listeners.get(i);  
			listener.updateDevice(deviceInfo); 
		}
	}
	
	public void setDevice(ObjectNode device) {
		this.deviceInfo = device;
//		System.out.print("/setdevice = "+device.toString());
		if(!this.currentDevice.equals(this.deviceInfo)) {
			notifyListener();
		}
		this.currentDevice = deviceInfo;
	}
}
