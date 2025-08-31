package nnnmc.seanet.controller;

import java.util.List;

import org.jboss.netty.channel.Channel;
import org.jboss.netty.channel.ChannelHandlerContext;
import org.jboss.netty.channel.ChannelStateEvent;
import org.jboss.netty.channel.MessageEvent;
import org.jboss.netty.handler.timeout.IdleStateAwareChannelHandler;
import org.onosproject.floodlightpof.protocol.OFMessage;

public class ChannelHandler extends IdleStateAwareChannelHandler {
    private Channel channel;
    
    @Override
    public void channelConnected(ChannelHandlerContext ctx,
            ChannelStateEvent e) throws Exception {
        System.out.println("channelConnected "+e);
        channel = e.getChannel();
    }
    
    @Override
    public void messageReceived(ChannelHandlerContext ctx, MessageEvent e) throws Exception {
        if (e.getMessage() instanceof List) {
            @SuppressWarnings("unchecked")
            List<OFMessage> msglist = (List<OFMessage>) e.getMessage();

            for (OFMessage ofm : msglist) {
                //System.out.println(ofm);
            }
            channel.write(msglist);
            
        }
    }
    
}
