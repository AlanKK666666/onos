package nnnmc.seanet.controller.iproute.processor;

import nnnmc.seanet.common.bean.PPPoES;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.packet.DefaultPacketContext;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketContext;

/**
 * <pre>
 *     packetIn packet context
 * </pre>
 *
 * @author puhaiyang
 * @date 2023/12/18 11:24
 * @since SeaCentralCtl 1.4.0
 */
public class PktInPacketContext extends DefaultPacketContext {
    /**
     * pppoe-session packet
     */
    private PPPoES pppoes;
    /**
     * tableId
     */
    private Integer tableId;

    public Integer getTableId() {
        return tableId;
    }

    public void setTableId(Integer tableId) {
        this.tableId = tableId;
    }

    public PPPoES getPppoes() {
        return pppoes;
    }

    public void setPppoes(PPPoES pppoes) {
        this.pppoes = pppoes;
    }

    private Interface ingressInterface;

    protected PktInPacketContext(long time, InboundPacket inPkt, OutboundPacket outPkt, boolean block) {
        super(time, inPkt, outPkt, block);
    }

    public static PktInPacketContext from(PacketContext context) {
        return new PktInPacketContext(context.time(), context.inPacket(), context.outPacket(), context.block());
    }

    public Interface getIngressInterface() {
        return ingressInterface;
    }

    public void setIngressInterface(Interface ingressInterface) {
        this.ingressInterface = ingressInterface;
    }

    @Override
    public void send() {
    }
}
