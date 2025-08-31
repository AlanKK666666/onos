package org.onosproject.pof.controller.impl.proxy;

import java.util.List;

import org.onosproject.floodlightpof.protocol.OFMessage;

public class ChannelCommand {
	private PofClient client=null;

	public ChannelCommand(PofClient client) {
		super();
		this.client = client;
	}

	public PofClient getClient() {
		return client;
	}

	public void setClient(PofClient client) {
		this.client = client;
	}
	
	
}

class ChannelClose extends ChannelCommand{
	public ChannelClose(PofClient client) {
		super(client);
	}
}
class ChannelWrite extends ChannelCommand{
	private List<OFMessage> msgs=null;

	public ChannelWrite(PofClient client,List<OFMessage> msgs) {
		super(client);
		this.msgs=msgs;
	}
	
	public List<OFMessage> getMsgs() {
		return msgs;
	}

	public void setMsgs(List<OFMessage> msgs) {
		this.msgs = msgs;
	}	
}
