package nnnmc.seanet.multicast;


public interface OsgiPropertyConstants {

    public static final int UDP_TABLE_ID_DEFAULT = 11;
    public static final int BASE_PRIORITY = 3500;

    public static final String COMMA = ",";

    public static final String littleProviderName = "littleProviderName";
    public static final String LITTLE_NODE_PROVIDER_NAME = "little-provider-service";

    public static final String sourcePE = "sourcePe";
    public static final String SOURCE_PE_DEFAULT = "pof:0000000000000001";

    public static final String routingPolicy = "routingPolicy";
    public static final int ROUTING_POLICY_DEFAULT = 1;

    public static final String indirectLoadRange = "indirectLoadRange";
    public static final String INDIRECT_LOAD_RANGE_DEFAULT = "0.5,0.7";

    public static final String scmpResendTimes = "scmpResendTimes";
    public static final int SCMP_RESEND_TIMES_DEFAULT = 2;

    public static final int INDIRECT_RESEND_TIMES_DEFAULT = 1;

    public static final int DIRECT_RESEND_TIMES_DEFAULT = 1;

    public static final String scmpResendInterval = "scmpResendInterval";
    public static final int SCMP_RESEND_INTERVAL_DEFAULT = 200;
    public static final String reselectNodeInterval = "reselectNodeInterval";
    public static final int RESELECT_NODE_INTERVAL_DEFAULT = 2000;

    public static final String seaepFailedMsgRetryInterval = "seaepFailedMsgRetryInterval";
    public static final int SEAEP_FAILEDMSG_RETRY_INTERVAL_DEFAULT = 60000;

    public static final String checkSeaepTimeoutInterval = "checkSeaepTimeoutInterval";
    public static final int CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT = 180000;

    public static final String seaepTimeout = "seaepTimeout";
    public static final int SEAEP_TIMEOUT_DEFAULT = 200;

    public static final String seaepRetryTimes = "seaepRetryTimes";
    public static final int SEAEP_RETRY_TIMES_DEFAULT = 2;

    public static final String queryLittleNodeInterval = "queryLittleNodeInterval";
    public static final int QUERY_LITTLE_NODE_INTERVAL = 60000;

    public static final String calculateLittleNodeBandwidthInterval = "calculateLittleNodeBandwidthInterval";
    public static final int CALCULATE_LITTLE_NODE_BANDWIDTH_INTERVAL = 1200;

    public static final String heartbeatInterval = "heartbeatInterval";
    public static final int HEARTBEAT_INTERVAL = 10000;

    public static final String heartbeatTimeout = "heartbeatTimeout";
    public static final int HEARTBEAT_TIMEOUT = 33000;

    public static final String srcManagerPort = "srcManagerPort";
    public static final int SRC_MANAGER_PORT = 500;

    public static final String cltManagerPort = "cltManagerPort";
    public static final int CLT_MANAGER_PORT = 500;

    public static final String littleNodePort = "littleNodePort";
    public static final int LITTLE_NODE_PORT = 500;

    public static final String mongodbBulkSubmitSize = "mongodbBulkSubmitSize";
    public static final int MONGODB_BULK_SUBMIT_SIZE = 5000;

    public static final String mongodbBulkSubmitInterval = "mongodbBulkSubmitInterval";
    public static final int MONGODB_BULK_SUBMIT_INTERVAL = 3000;

    public static final String bitrateKbps = "bitrateKbps";
    public static final int BITRATE_KBPS_DEFAULT = 2000;

    public static final String selectNodeStrategy = "selectNodeStrategy";
    public static final String SELECTNODES_STRATEGY_DEFAULT = "1:2,2:2,3:2,4:0";

    public static final String littleNodeReselectNum = "littleNodeReselectNum";

    public static final int LITTLE_NODE_RESELECT_NUM_DEFAULT = 2;

    public static final String littleNodeRequestRate = "littleNodeRequestRate";
    public static final float LITTLE_NODE_REQUEST_RATE_DEFAULT = 0.5f;

    public static final int MIN_SELECTNODES_STRATEGY_TRYNUM = 0;

    public static final String maxTreeLevel = "maxTreeLevel";
    public static final int MAX_TREE_LEVEL = 4;
    public static final String maxIndirectDownstreamNum = "maxIndirectDownstreamNum";
    public static final int MAX_INDIRECT_DOWNSTREAM_NUM = 3;

    public static final String maxPacketLossRate = "maxPacketLossRate";
    public static final float MAX_PACKET_LOSS_RATE = 0.05f;

    public static final String checkSeqNum = "checkSeqNum";
    public static final boolean CHECK_SEQNUM_DEFAULT = false;
}
