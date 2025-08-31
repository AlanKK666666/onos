package nnnmc.seanet.multicast.constant;


import nnnmc.seanet.multicast.service.impl.MulticastFlowServiceImpl;
import org.onlab.packet.IPv6;

import java.util.Arrays;
import java.util.Optional;

public interface MulticastConstant {
    String CONFIG_KEY_MULTICAST = "multicast";
    int MULTICAST_PORT = 60031;
    int MULTICAST_MAX_DOWNSTREAM_NUM = getMulticastMaxDownstreamNum();

    int IPV6_OFFSET = 14;
    int IDP_OFFSET = IPV6_OFFSET + IPv6.FIXED_HEADER_LENGTH;

    int MULTICAST_TOPO_DEFAULT = 17;

    static int getMulticastMaxDownstreamNum() {
        int indexLen = MulticastFlowServiceImpl.FLOWMETADATA_TABLE25_LEN - MulticastFlowServiceImpl.FLOWMETADATA_INDEX_OFFSET;
        return (indexLen) / MulticastFlowServiceImpl.FLOWMETADATA_INDEX_BYTES;
    }

    enum StreamType {
        BACKUP,
        PRIMARY;

        public static Optional<StreamType> valueOf(int value) {
            return Arrays.stream(StreamType.values())
                    .filter(streamType -> streamType.ordinal() == value)
                    .findFirst();
        }
    }

    enum TargetType {
        IP,
        PORT
    }
}
