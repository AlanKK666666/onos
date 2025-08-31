package nnnmc.seanet.controller.hca.event;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import nnnmc.seanet.controller.hca.protocol.Login;
import org.jboss.netty.channel.Channel;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClusterEvent implements Event{
	Logger log = LoggerFactory.getLogger(ClusterEvent.class);
	private List<Listener> listeners = new ArrayList<Listener>();
	private Set<Channel> channels = new HashSet<Channel>();
	
	@Override
	public void addListener(Listener listener) {
		listeners.add(listener);
		if(channels.size()>0) {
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
			listener.updateCluster(this.channels); 
		}
	}
	
	public void addChannel(Channel channel) {
		this.channels.add(channel);
		notifyListener();

	}
	
	public void delChannel(Channel channel) {
		log.info("del channel = "+channel);
		if(this.channels.contains(channel)) {
			this.channels.remove(channel);
		}
		notifyListener();
	}
}
