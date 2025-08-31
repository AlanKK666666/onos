package nnnmc.seanet.controller.hca.event;

import java.util.ArrayList;
import java.util.List;

import org.jboss.netty.channel.Channel;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

public class MasterEvent implements Event{
	private List<Listener> listeners = new ArrayList<Listener>();
	private Channel master;
	
	@Override
	public void addListener(Listener listener) {
		listeners.add(listener);
		if(master != null && master.isConnected()) {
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
		for(int i = 0; i < size; i++){  
			Listener listener = (Listener)listeners.get(i);  
			listener.updateMaster(master); 
		}
	}
	
	public void setMaster(Channel channel) {
		this.master = channel;
		notifyListener();
	}
}
