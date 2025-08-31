package nnnmc.seanet.controller.iproute.processor;

/**
 * @author puhaiyang
 * @since 2023/11/9 17:33
 * BasePacketProcessor
 */
public interface IAppPacketProcessor {
    /**
     * 处理packet
     *
     * @param pktInPacketContext packetIn packetContext
     */
    default void process(PktInPacketContext pktInPacketContext) {
        if (canProcess(pktInPacketContext)) {
            //对可以处理的包进行处理
            doProcess(pktInPacketContext);
        }
    }

    /**
     * 是否可以处理此packet
     *
     * @param context pktInPacketContext
     * @return true/false
     */
    boolean canProcess(PktInPacketContext context);

    /**
     * 进行包处理
     *
     * @param context PktInPacketContext
     */
    void doProcess(PktInPacketContext context);
}
