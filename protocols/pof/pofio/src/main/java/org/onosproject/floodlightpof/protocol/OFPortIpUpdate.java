package org.onosproject.floodlightpof.protocol;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactory;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactoryAware;
import org.onosproject.floodlightpof.protocol.table.OFTableMod;
import org.onlab.packet.IpAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OFPortIpUpdate extends OFMessage     {

    private static final Logger LOGGER = LoggerFactory.getLogger(OFPortIpUpdate.class);

    public static final int MIN_LENGTH = MINIMUM_LENGTH + 8;

    protected short slotId;
    protected short portId;
    protected IpAddress ipAddress;

    public OFPortIpUpdate () {
        super();
        this.type = OFType.PORT_IP_UPDATE;
    }

    public short getSlotId() {
        return slotId;
    }

    public void setSlotId(short slotId) {
        this.slotId = slotId;
    }

    public short getPortId() {
        return portId;
    }

    public void setPortId(short portId) {
        this.portId = portId;
    }

    public IpAddress getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(IpAddress ipAddress) {
        this.ipAddress = ipAddress;
    }

    @Override
    public void readFrom(ChannelBuffer data) {
        int start = data.readerIndex();
        if (data.readableBytes() >= MIN_LENGTH) {
            super.readFrom(data);
            this.slotId = data.readShort();
            this.portId = data.readShort();
            data.skipBytes(4);
            byte[] ip = new byte[16];
            data.readBytes(ip);
            this.ipAddress = IpAddress.valueOf(IpAddress.Version.INET6,ip);
        }
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        int start = data.writerIndex();
        super.writeTo(data);
        data.writeShort(this.slotId);
        data.writeShort(this.portId);
        data.writeZero(4);
        data.writeBytes(ipAddress.toOctets());
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }
}
