package nnnmc.seanet.controller.hca;


import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.channel.Channel;
import org.jboss.netty.channel.ChannelHandlerContext;
import org.jboss.netty.handler.codec.frame.FrameDecoder;
import org.onosproject.floodlightpof.protocol.factory.BasicFactory;
import org.onosproject.floodlightpof.protocol.factory.MessageParseException;
import org.onosproject.floodlightpof.protocol.factory.OFMessageFactory;
import org.onosproject.floodlightpof.protocol.factory.OFMessageFactoryAware;

import nnnmc.seanet.controller.hca.protocol.CtlHeader;
import nnnmc.seanet.controller.hca.protocol.CtlType;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

//import org.onosproject.floodlightpof.protocol.OFFactories;
//import org.onosproject.floodlightpof.protocol.OFMessageReader;


public class CtlMessageDecoder extends FrameDecoder {
    Logger log = LoggerFactory.getLogger(CtlMessageDecoder.class);

    OFMessageFactory factory = new BasicFactory();
    
    public CtlHeader getPofMessage(CtlType t) {
        return t.newInstance();
    }
    
    @Override
    protected Object decode(ChannelHandlerContext ctx, Channel channel,
            ChannelBuffer buffer) throws Exception {
        if (!channel.isConnected()) {
            return null;
        }        
        

        List<CtlHeader> message = parseControllerHeader(buffer);

        return message;
    }
    
    public List<CtlHeader> parseControllerHeader(ChannelBuffer data) throws MessageParseException {
        List<CtlHeader> msglist = new ArrayList<CtlHeader>();
        CtlHeader msg = null;

        while (data.readableBytes() >= CtlHeader.MINIMUM_LENGTH) {
            data.markReaderIndex();
            msg = parseMessageOne(data);
            if (msg == null) {
                data.resetReaderIndex();
                break;
            } else {
                msglist.add(msg);
            }
        }

        if (msglist.size() == 0) {
            return null;
        }
        return msglist;

    }
    
    public CtlHeader parseMessageOne(ChannelBuffer data) throws MessageParseException {
        try {     
        	CtlHeader demux = new CtlHeader();
        	CtlHeader ofm = null;

            if (data.readableBytes() < CtlHeader.MINIMUM_LENGTH) {
                return ofm;
            }

            data.markReaderIndex();
            demux.readFrom(data);
            data.resetReaderIndex();

            if (demux.getLength() > data.readableBytes()) {
                return ofm;
            }

            ofm = getPofMessage(demux.getType());

            if (ofm == null) {
                return null;
            }

            if (ofm instanceof OFMessageFactoryAware) {
                ((OFMessageFactoryAware) ofm).setMessageFactory(factory);
            }

            ofm.readFrom(data);

            if (CtlHeader.class.equals(ofm.getClass())) {
                // advance the position for un-implemented messages
                data.readerIndex(data.readerIndex() + (ofm.getLength() -
                		CtlHeader.MINIMUM_LENGTH));
            }

            return ofm;
        } catch (Exception e) {
            /* Write the offending data along with the error message */
            data.resetReaderIndex();

            int len = data.readableBytes();
            StringBuffer sb = new StringBuffer();
                for (int i = 0; i < len; i++) {
                    sb.append(String.format(" %02x", data.getUnsignedByte(i)));
                    if (i % 16 == 15)  {
                        sb.append("\n");
                    }
                }
                ByteArrayOutputStream baos = new ByteArrayOutputStream();		
            	e.printStackTrace(new PrintStream(baos));
            	String exception = baos.toString();
                String msg = "Ctl Message Parse Error for packet: " +  sb.toString() + "\nException: " + e.toString()+ "\nexception:"+exception;
//                String msg = "Message Parse Error for packet: ";
                data.clear();
                log.error(msg,e);

                throw new MessageParseException(msg, e);
        }
    }
}
