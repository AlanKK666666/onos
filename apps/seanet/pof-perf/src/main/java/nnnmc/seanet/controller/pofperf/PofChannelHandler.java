package nnnmc.seanet.controller.pofperf;

import java.util.List;

import org.jboss.netty.channel.ChannelHandlerContext;
import org.jboss.netty.channel.ChannelStateEvent;
import org.jboss.netty.channel.ExceptionEvent;
import org.jboss.netty.channel.MessageEvent;
import org.jboss.netty.handler.timeout.IdleStateAwareChannelHandler;
import org.onosproject.floodlightpof.protocol.OFMessage;

public class PofChannelHandler extends IdleStateAwareChannelHandler {

	@Override
	public void channelDisconnected(ChannelHandlerContext ctx, ChannelStateEvent e) throws Exception {
		Object attachmentObj = ctx.getChannel().getAttachment();
		if ((attachmentObj != null) && (attachmentObj instanceof PofChannel)) {
			((PofChannel) attachmentObj).notifyDisconnected();
		}
	}

	@Override
	public void exceptionCaught(ChannelHandlerContext ctx, ExceptionEvent e) throws Exception {
		Object attachmentObj = ctx.getChannel().getAttachment();
		if ((attachmentObj != null) && (attachmentObj instanceof PofChannel)) {
			((PofChannel) attachmentObj).notifyExceptionCaught(e.getCause());
		}
		e.getCause().printStackTrace();
	}

	@Override
	public void messageReceived(ChannelHandlerContext ctx, MessageEvent e) throws Exception {
		Object attachmentObj = ctx.getChannel().getAttachment();
		if (attachmentObj != null) {
			if (attachmentObj instanceof PofChannel) {
				Object obj = e.getMessage();
				if (obj instanceof List<?>) {
					((PofChannel) attachmentObj).messageReceived((List<OFMessage>) obj);
				}
			} else if (attachmentObj instanceof PofSwitch) {
				Object obj = e.getMessage();
				if (obj instanceof List<?>) {
					((PofSwitch) attachmentObj).messageReceived((List<OFMessage>) obj);
				}
			}
		}
	}

}
