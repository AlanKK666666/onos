package nnnmc.seanet.controller.hca;


import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.channel.Channel;
import org.jboss.netty.channel.ChannelHandlerContext;
import org.jboss.netty.handler.codec.frame.FrameDecoder;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.factory.BasicFactory;
import org.onosproject.floodlightpof.protocol.factory.OFMessageFactory;

import java.util.List;

//import org.onosproject.floodlightpof.protocol.OFFactories;
//import org.onosproject.floodlightpof.protocol.OFMessageReader;


public class PofMessageDecoder extends FrameDecoder {
	
    OFMessageFactory factory = new BasicFactory();
    

    @Override
    protected Object decode(ChannelHandlerContext ctx, Channel channel,
            ChannelBuffer buffer) throws Exception {
        if (!channel.isConnected()) {
            // In testing, I see decode being called AFTER decode last.
            // This check avoids that from reading corrupted frames
            return null;
        }        


        List<OFMessage> message = factory.parseOFMessage(buffer);
           
        return message;
    }

}
