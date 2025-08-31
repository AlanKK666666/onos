package nnnmc.seanet.controller.pofperf;
import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;
import org.jboss.netty.channel.Channel;
import org.jboss.netty.channel.ChannelHandlerContext;
import org.jboss.netty.handler.codec.oneone.OneToOneEncoder;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;


public class PofMessageEncoder extends OneToOneEncoder {
	protected static Logger log = LoggerFactory.getLogger(PofMessageEncoder.class);
	
    @Override
    protected Object encode(ChannelHandlerContext ctx, Channel channel,
                            Object msg) throws Exception {
        if (!(msg instanceof List || msg instanceof OFMessage)) {
            return msg;
        }
        ChannelBuffer buf = ChannelBuffers.dynamicBuffer();

        if (msg instanceof OFMessage) {
            ((OFMessage)msg).writeTo(buf);
            return buf;
        }

        @SuppressWarnings("unchecked")
        List<OFMessage> msglist = (List<OFMessage>) msg;
        /* XXX S can't get length of OFMessage in loxigen's openflowj??
        int size = 0;
        for (OFMessage ofm : msglist) {
            size += ofm.getLengthU();
        }*/

        for (OFMessage ofm : msglist) {
            if (ofm != null) {
                ofm.writeTo(buf);
            }
        }
        return buf;
    }

}
