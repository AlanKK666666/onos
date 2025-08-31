package nnnmc.seanet.controller.hca;

import java.util.Collections;
import java.util.List;

import nnnmc.seanet.controller.hca.util.DateUtil;
import org.jboss.netty.channel.ChannelHandlerContext;
import org.jboss.netty.channel.ChannelStateEvent;
import org.jboss.netty.channel.ExceptionEvent;
import org.jboss.netty.channel.MessageEvent;
import org.jboss.netty.handler.timeout.IdleStateAwareChannelHandler;
import org.jboss.netty.handler.timeout.IdleStateEvent;
import nnnmc.seanet.controller.hca.event.CtlEvent;
import nnnmc.seanet.controller.hca.event.CtlMsgEvent;
import nnnmc.seanet.controller.hca.protocol.*;

import org.jboss.netty.channel.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class CtlChannelHandler extends IdleStateAwareChannelHandler{
	Logger log = LoggerFactory.getLogger(CtlChannelHandler.class);
	private Channel channel; 
	private int state = ControllerState.INIT;
	private CtlEvent ctlEvent;
	private CtlMsgEvent ctlMsgEvent;
	private int count = 0;
	
	public class ControllerState {
		public static final int INIT=0;
		public static final int WAIT_LOGIN=1;
		public static final int ACTIVE=2;
		public static final int ERROR=3;
	}
	
	public CtlEvent getCtlEvent() {
		return ctlEvent;
	}



	public CtlChannelHandler setCtlEvent(CtlEvent ctlEvent) {
		this.ctlEvent = ctlEvent;
		return this;
	}



	public CtlMsgEvent getCtlMsgEvent() {
		return ctlMsgEvent;
	}


	public CtlChannelHandler setCtlMsgEvent(CtlMsgEvent ctlMsgEvent) {
		this.ctlMsgEvent = ctlMsgEvent;
		return this;
	}



	public int getState() {
		return this.state;
	}
	
	public Channel getChannel() {
		return channel;
	}



	public void setChannel(Channel channel) {
		this.channel = channel;
	}



	@Override
	public void channelDisconnected(ChannelHandlerContext ctx, ChannelStateEvent e) throws Exception {   
		    log.info("  ctl channel Disconnected ");
			state = ControllerState.INIT;
			ctlEvent.delChannel();
	}

	@Override
	public void exceptionCaught(ChannelHandlerContext ctx, ExceptionEvent e) throws Exception {
		e.getCause().printStackTrace();
	}
	
    @Override
    public void channelIdle(ChannelHandlerContext ctx, IdleStateEvent e)
            throws Exception {
    	Echo msg = new Echo();
    	e.getChannel().write(Collections.singletonList(msg));	
    }
	
    @Override
    public void channelConnected(ChannelHandlerContext ctx,
            ChannelStateEvent e) throws Exception {
    	channel = e.getChannel();
    	Login m = new Login("apps-hca","abxdefghijklmn");
		channel.write(Collections.singletonList(m));	
		state = ControllerState.WAIT_LOGIN;
		log.info(" ctl channel connect, del channel = "+channel);
		ctlEvent.addChannel(channel);
    }

	@Override
	public void messageReceived(ChannelHandlerContext ctx, MessageEvent e) throws Exception {
//		System.out.println("\nmessageReceived = "+e.getMessage());    
		if (e.getMessage() instanceof List) {
	            @SuppressWarnings("unchecked")
	            List<CtlHeader> msglist = (List<CtlHeader>) e.getMessage();
	            for (CtlHeader ofm : msglist) {               
	            	processOFMessage(ofm);
	            }
			} else {
				CtlHeader eMessage = (CtlHeader) e.getMessage();    
		    	 processOFMessage(eMessage);	     
		    }
	}
	
	public void processOFMessage(CtlHeader msg) {
		
		switch(state) {
		case ControllerState.WAIT_LOGIN:
			if (msg instanceof Login) {
				state = ControllerState.ACTIVE;
			}
			break;
		case ControllerState.ACTIVE:{
			if(msg instanceof CtlMessage) {								
			CtlMessage message = (CtlMessage)msg;			
			ctlMsgEvent.sendMsg(message.getMessage());
			}
		}

			break;
		default:
			state = ControllerState.ERROR;
			break;
			
		}
	}
}
