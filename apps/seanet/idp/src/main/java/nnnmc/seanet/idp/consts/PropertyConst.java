package nnnmc.seanet.idp.consts;



import org.onosproject.net.packet.PacketProcessor;


/**
 *
 * 常量信息
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public final class PropertyConst {


    /**
     * 优先级
     */
    public static final int PRIORITY = 3600;

    /**
     * 包处理器优先级
     */
    public static final int IDP_PKT_PROCESSOR_PRIORITY = PacketProcessor.director(130);


    /**
     * 默认流表大小
     */
    public static final int DEFAULT_TABLE_SIZE = (1 << 16) - 1;


    /**
     * covertTrans 组件名字
     */
    public static  final  String IDP_COMPONENT_NAME = "org.onosproject.idp";


    public static final Integer SEA_ID_TABLE_ID = 25;
    public static final int TABLE30_IDP_INDEX_OFFSET = 2048 + 300;
    public static final int TABLE30_IDP_INDEX_OFFSET_MAX = 3071;
    public static final int IP_CHANGE_TABLE_ID = 30;
    public static final int HOST_TABLE_ID = 53;
    public static final int OFIB_STEP1_TABLE_ID = 45;


    /**
     *  Component property
     */
    public  static  final  String IDP_SEA_EP_NA = "seaepNA";
    public  static  final  String IDP_SEA_EP_NA_DEFAULT = "2001:2000:200:beef::5";
    public  static  final  String IDP_SEA_EP_LEVEL1_NA_DEFAULT = "2001:2000:200:beef::5";

    public  static  final  String IDP_SEA_EP_PORT = "seaepPort";
    public  static  final  int IDP_SEA_EP_PORT_DEFAULT = 10090;
    public  static  final  int IDP_SEA_EP_LEVEL1_PORT_DEFAULT = 10061;


    public  static  final  String IDP_SEA_EP_LEVEL = "seaepLevel";
    public  static  final  int IDP_SEA_EP_LEVEL_DEFAULT = 0;

    /**
     * 解析最大尝试次数
     */
    public  static  final  String IDP_SEA_EP_TRY_MAX= "seaepTryMax";
    public  static  final  int IDP_SEA_EP_TRY_MAX_DEFAULT= 3;

    /**
     * 解析失败后再次尝试间隔,单位毫秒
     */
    public  static  final  String IDP_SEA_EP_TRY_INTV= "seaepTryIntv";
    public  static  final  int IDP_SEA_EP_TRY_INTV_DEFAULT= 1000;


    /**
     * 缓存更新间隔时间单位毫秒
     */
    public static final String IDP_CACHE_UPDATE_INTV = "cacheUpdateIntv";
    public static final int IDP_CACHE_UPDATE_INTV_DEFAULT =  120000;


    /**
     * 流表软超时时间单位秒
     */
    public static final String IDP_FLOW_SOFT_TIMEOUT = "flowSoftTimeOut";
    public static final int IDP_FLOW_SOFT_TIMEOUT_DEFAULT = 3600;

    /**
     * 流表硬超时时间单位秒
     */
    public static final String IDP_FLOW_HARD_TIMEOUT = "flowHardTimeOut";
    public static final int IDP_FLOW_HARD_TIMEOUT_DEFAULT = 10800;

    /**
     * 缓存超时时间，直接清理缓存
     */
    public static final String IDP_CACHE_TIMEOUT = "cacheTimeOut";
    public static final int IDP_CACHE_TIMEOUT_DEFAULT = 3600000;

    /**
     * 缓存命中次数超过告警
     */
    public static final String IDP_CACHE_HIT_COUNT_ALERT = "cacheHitCountAlert";
    public static final int IDP_CACHE_HIT_COUNT_ALERT_DEFAULT = 1000;

    /**
     * 当前的规则是60000+表id
     */
    public static  final  int IDP_SOCKET_PORT=60035;
    public static  final  int SERVER_PORT_MAX=0xffff;

    public static final String APP_NAME = "IdpApp";

    /**
     * 当前idp不需要自己的配置，只需要全局的配置
     */
    public static final String COMMON_CONFIG_KEY = "common";

}


