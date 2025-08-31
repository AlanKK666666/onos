package nnnmc.seanet.controller.hca.event;

import java.util.Set;

import org.jboss.netty.channel.Channel;
import org.onosproject.floodlightpof.protocol.OFMessage;

import com.fasterxml.jackson.databind.node.ObjectNode;

import nnnmc.seanet.controller.hca.protocol.CtlMessage;

public class AbstractListener implements Listener{

	@Override
	public void updateDevice(ObjectNode deviceInfo) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void updateMaster(Channel channel) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void updateCluster(Set<Channel> channel) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void updateCtl(Channel channel) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void sendToCtlMsg(CtlMessage msg) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void sendToPoflMsg(OFMessage msg) {
		// TODO Auto-generated method stub
		
	}

	
}
