package nnnmc.seanet.controller.hca.event;

import java.util.Set;
import org.jboss.netty.channel.Channel;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.onosproject.floodlightpof.protocol.OFMessage;
import nnnmc.seanet.controller.hca.protocol.CtlMessage;

public interface Listener {
	public void updateDevice(ObjectNode deviceInfo);
	public void updateMaster(Channel channel);
	public void updateCluster(Set<Channel> channel);
	public void updateCtl(Channel channel);
	public void sendToCtlMsg(CtlMessage msg);
	public void sendToPoflMsg(OFMessage msg);
	
}
