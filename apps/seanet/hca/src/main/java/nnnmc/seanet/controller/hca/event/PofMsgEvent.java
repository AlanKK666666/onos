package nnnmc.seanet.controller.hca.event;

import java.util.ArrayList;
import java.util.List;

import nnnmc.seanet.controller.hca.protocol.CtlMessage;

public class PofMsgEvent implements Event{
	private List<Listener> listeners = new ArrayList<Listener>();
	private CtlMessage msg;
	
	@Override
	public void addListener(Listener listener) {
		listeners.add(listener);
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
		for(int i = 0; i < size; i++){  
			Listener listener = (Listener)listeners.get(i);  
			listener.sendToCtlMsg(this.msg);
		}
	}
	
	public void sendMsg(CtlMessage ofMsg) {
		this.msg = ofMsg;
		notifyListener();
	}
}
