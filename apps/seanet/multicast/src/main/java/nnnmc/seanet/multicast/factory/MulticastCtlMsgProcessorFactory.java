package nnnmc.seanet.multicast.factory;

import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.processor.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class MulticastCtlMsgProcessorFactory {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private static final Map<MulticastCtlMsgType, MulticastCtlMsgProcessor> CTL_MSG_PROCESSOR = new ConcurrentHashMap<>();

    static {
        registerMulticastCtlMsg(MulticastCtlMsgType.REQUEST, new RequestMsgProcessor());
        registerMulticastCtlMsg(MulticastCtlMsgType.JOIN_DIRECT, new JoinMsgProcessor());
        registerMulticastCtlMsg(MulticastCtlMsgType.JOIN_INDIRECT, new JoinMsgProcessor());

        registerMulticastCtlMsg(MulticastCtlMsgType.GRAFT_OK, new GraftOKMsgProcessor());
        registerMulticastCtlMsg(MulticastCtlMsgType.GRAFT_FAILED, new GraftFailedMsgProcessor());

        registerMulticastCtlMsg(MulticastCtlMsgType.PRUNE, new LeaveMsgProcessor());

        registerMulticastCtlMsg(MulticastCtlMsgType.UPDATE_IP, new UpdateMsgProcessor());

        registerMulticastCtlMsg(MulticastCtlMsgType.HEARTBEAT, new HeartBeatMsgProcessor());

        registerMulticastCtlMsg(MulticastCtlMsgType.JOIN_ACK, new AckMsgProcessor());
        registerMulticastCtlMsg(MulticastCtlMsgType.GRAFT_ACK, new AckMsgProcessor());
        registerMulticastCtlMsg(MulticastCtlMsgType.PRUNE_ACK, new AckMsgProcessor());
        registerMulticastCtlMsg(MulticastCtlMsgType.UPDATE_IP_ACK, new AckMsgProcessor());

        registerMulticastCtlMsg(MulticastCtlMsgType.BANDWIDTH_QUERY, new BandWidthQueryMsgProcessor());
        registerMulticastCtlMsg(MulticastCtlMsgType.BANDWIDTH_QUERY_ACK, new BandWidthQueryAckMsgProcessor());
    }

    public static void registerMulticastCtlMsg(MulticastCtlMsgType msgType, MulticastCtlMsgProcessor msgProcessor) {
        CTL_MSG_PROCESSOR.put(msgType, msgProcessor);
    }

    public static Optional<MulticastCtlMsgProcessor> getMsgProcessor(MulticastCtlMsgType msgType) {
        return Optional.ofNullable(CTL_MSG_PROCESSOR.getOrDefault(msgType, null));
    }

    public static Set<MulticastCtlMsgProcessor> getAllProcessor() {
        return new HashSet<>(CTL_MSG_PROCESSOR.values());
    }
}
