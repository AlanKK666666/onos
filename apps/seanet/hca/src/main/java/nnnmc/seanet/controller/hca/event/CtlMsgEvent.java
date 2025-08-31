package nnnmc.seanet.controller.hca.event;

import java.util.ArrayList;
import java.util.List;

import org.onosproject.floodlightpof.protocol.OFMessage;


public class CtlMsgEvent implements Event{
	private List<Listener> listeners = new ArrayList<Listener>();
	private OFMessage msg;
	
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
//		System.out.print("\n listenerSize = "+size);
		for(int i = 0; i < size; i++){  
			Listener listener = (Listener)listeners.get(i);  
			listener.sendToPoflMsg(this.msg);
		}
	}
	
	public void sendMsg(OFMessage ofMsg) {
		this.msg = ofMsg;
		notifyListener();
	}
}
