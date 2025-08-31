package nnnmc.seanet.controller.hca.event;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.jboss.netty.channel.Channel;

import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Set;

public class CtlEvent implements Event{
	private List<Listener> listeners = new ArrayList<Listener>();
	private Channel channel ;
	private Channel currentChannels;
	
	@Override
	public void addListener(Listener listener) {
		listeners.add(listener);
		if(this.channel != null) {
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
			listener.updateCtl(this.channel); 
		}
	}

	public void addChannel(Channel channel) {
		this.channel = channel;
		notifyListener();
	}
	
	public void delChannel() {
		this.channel = null;
		notifyListener();
	}
}
