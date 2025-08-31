package nnnmc.seanet.controller.iproute.processor.icmp;

import nnnmc.seanet.controller.iproute.processor.PktInPacketContext;

/**
 * @author puhaiyang
 * @since 2023/11/19 20:24
 * 处理icmp包,icmp request,response;rs;ns;
 */
public interface IcmpHandler {
    /**
     * 处理packet
     *
     * @param context context
     */
    void handlePacket(PktInPacketContext context);
}
