package nnnmc.seanet.multicast.constant;

public interface MulticastTable {
    String COMMON_CONFIG = "common_config";
    String COMMON_CONFIG_NAME = "name";
    String COMMON_CONFIG_VALUE = "value";
    String MULTICAST_SEAID_INFO = "multicast_seaid";
    String MULTICAST_REDIS_GROUP = "app:multicast:";
    String MULTICAST_FLOW_INDEX_KEY = MULTICAST_REDIS_GROUP + "flow-index";
    String MULTICAST_SEAID_INFO_KEY = MULTICAST_REDIS_GROUP + "seaId-info";
    String MULTICAST_CONFIG_KEY = MULTICAST_REDIS_GROUP + "config";

    interface SeaIdInfoField {
        String DEVICE_ID = "deviceId";
        String SEA_ID = "seaId";
        String MULTICAST_STATE = "multicastState";
        String SOURCE_PE_IP = "sourcePeIp";
        String URL = "url";
        String ISP = "isp";
        String PRIMARY = "primary";
        String TREE_LEVEL = "treeLevel";
        String UP_STREAM_TYPE = "upStreamType";
        String UP_STREAM_VALUE = "upStreamValue";

        String DOWN_STREAM_INFOS = "downStreamInfos";
        String LOCAL_IP = "localIp";
        String DOWN_STREAM_TYPE = "downStreamType";
        String DOWN_STREAM_VALUE = "downStreamValue";
        String DOWN_STREAM_STATE = "downStreamState";
        String DOWN_STREAM_DIRECT_TYPE = "type";
    }
}
