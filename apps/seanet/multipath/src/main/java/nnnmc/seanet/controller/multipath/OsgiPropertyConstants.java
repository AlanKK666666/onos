package nnnmc.seanet.controller.multipath;


public class OsgiPropertyConstants {
    public static final String COMMA = ",";

    public static final String CHECK_SEAEP_TIMEOUT_INTERVAL = "checkSeaepTimeoutInterval";
    public static final int CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT = 180000; // ms

    public static final String SEAEP_TIMEOUT = "seaepTimeout";
    public static final int SEAEP_TIMEOUT_DEFAULT = 200; // ms

    public static final String SEAEP_RETRY_TIMES = "seaepRetryTimes";
    public static final int SEAEP_RETRY_TIMES_DEFAULT = 2;

    public static final String SEAEP_FAILED_MSG_RETRY_INTERVAL = "seaepFailedMsgRetryInterval";
    public static final int SEAEP_FAILEDMSG_RETRY_INTERVAL_DEFAULT = 30000;

    public static final String QUERY_RELAY_NODE_INTERVAL = "queryRelayNodeInterval";
    public static final int QUERY_RELAY_NODE_INTERVAL_DEFAULT = 60000; // ms

    public static final String DYNAMIC_SELECT_INTERVAL = "dynamicSelectInterval";
    public static final int DYNAMIC_SELECT_INTERVAL_DEFAULT = 15000;

    public static final int RTT_STANDARD_DEFAULT = 5;
    public static final int LOSS_RATE_STANDARD_DEFAULT = 3;


    public static final String DETECTION_INTERVAL = "detectionInterval";
    public static final int DETECTION_INTERVAL_DEFAULT = 30000;
    public static final int DETECTION_INTERVAL_MIN = 15000;

}
