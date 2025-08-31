package nnnmc.seanet.controller.multipartRequest.cache;

import org.onosproject.floodlightpof.protocol.OFMultipartReply;
import org.onosproject.floodlightpof.protocol.statistics.OFStatisticsType;

import java.util.concurrent.ConcurrentHashMap;

public class MultipartReplyCache {
    public static ConcurrentHashMap<Integer, OFMultipartReply> queueStatsReplyMap = new ConcurrentHashMap<>();

    private MultipartReplyCache() {
    }

    public static void pushReply(OFMultipartReply reply) {
        if (reply == null) {
            return;
        }
        switch (reply.getStatisticType()) {
            case QUEUE:
                queueStatsReplyMap.put(reply.getXid(), reply);
                break;
            default:
                break;
        }
    }

    public static OFMultipartReply queryReply(int xid, OFStatisticsType statisticsType) {
        switch (statisticsType) {
            case QUEUE:
                return queueStatsReplyMap.remove(xid);
            default:
                return null;
        }
    }

    public static void clearCache() {
        queueStatsReplyMap.clear();
    }
}
