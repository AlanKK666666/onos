package nnnmc.seanet.overlay.service;

/**
 * overlay mongoDB表
 *
 * @author luliangwei
 * @date 2023年03月23日
 */
public final class OverlayMongoTable {

    /**
     * overlay_node表
     */
    public static final String OVERLAY_NODE = "overlay_node";

    /**
     * overlay_link表
     */
    public static final String OVERLAY_LINK = "overlay_link";

    /**
     * overlay_route表
     */
    public static final String OVERLAY_ROUTE = "overlay_route";
    /**
     * overlay_flow_index表
     */
    public static final String OVERLAY_FLOW_INDEX = "overlay_flow_index";

    /**
     * overlay_table_index表
     */
    public static final String OVERLAY_TABLE_INDEX = "overlay_table_index";


    /**
     * overlay_node表字段
     */
    public static final class OverlayNodeField {
        public static final String DEVICE_ID = "deviceId";
        public static final String TOPO_ID = "topoId";
    }

    /**
     * overlayLink字段
     */
    public static final class OverlayLinkField {
        public static final String DEVICE_ID1 = "overlayId1";
        public static final String DEVICE_NA1 = "overlayNa1";
        public static final String DEVICE_ID2 = "overlayId2";
        public static final String DEVICE_NA2 = "overlayNa2";
        public static final String TOPO_ID = "topoId";
        public static final String COST = "cost";
        public static final String TIME_STAMP = "timeStamp";
    }

    /**
     * overlay_route表字段
     */
    public static final class OverlayRouteField {
        public static final String TOPO_ID = "topoId";
        public static final String DEVICE_ID = "deviceId";
        public static final String DST_NA = "dstNa";
        public static final String NEXT_HOP_NA = "nextHopNa";
    }
    /**
     * overlay_flow_index表字段
     */
    public static final class OverlayFlowIndexField {

        public static final String DEVICE_ID = "deviceId";
        public static final String TABLE_ID = "tableId";
        public static final String UNDERLAY_IP = "underlayIp";
        public static final String INDEX = "index";
        public static final String USE_TIMES = "useTimes";

    }

    /**
     * overlay_table_index表字段
     */
    public static final class OverlayTableIndexField {
        public static final String DEVICE_ID = "deviceId";
        public static final String TABLE_ID = "tableId";

        public static final String TABLE_FIELD_BITMAP = "bitmap";
    }
}
