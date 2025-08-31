package nnnmc.seanet.stealth.consts;

import org.onosproject.net.packet.PacketProcessor;

/**
 * @author liqiang
 */
public final class StealthPropertyConst {
  /**
   * covertTrans 组件名字
   */
  public static  final  String STEALTH_COMPONENT_NAME = "org.onosproject.stealth";
  /**
   * covertTrans app对应的表ID
   */
  public static final int EXT_ADDR_TABLE_ID = 20;
  public static final int SEA_ID_TABLE_ID = 25;
  public static final int IP_CHANGE_TABLE_ID = 30;

  public static final int STEALTH_IP_CHANGE_TABLE_INDEX_OFFSET = 2048;

  public static final int IDP_TABLE_ID = 35;
  public static final int SRC_TABLE_ID = 48;

  /**
   * 优先级
   */
  public static final int PRIORITY = 3600;

  /**
   * 包处理器优先级
   */
  public static final int PROCESSOR_PRIORITY = PacketProcessor.director(100);


  /**
   *  Component property
   */
  // 解析等级，0表示全局解析
  public  static  final  String STEALTH_SEA_EP_LEVEL = "seaepLevel";
  public  static  final  int STEALTH_SEA_EP_LEVEL_DEFAULT = 0;
  /**
   * 解析服务地址
    */

  public  static  final  String STEALTH_SEA_EP_NA = "seaepNA";
  public  static  final  String STEALTH_SEA_EP_NA_DEFAULT = "2001:2000:200:beef::5";

  /**
   * 解析服务端口
   */
  public  static  final  String STEALTH_SEA_EP_PORT = "seaepPort";
  public  static  final  int STEALTH_SEA_EP_PORT_DEFAULT = 10090;
  /**
   *   注册报文超时时间单位天
   */

  public  static  final  String STEALTH_SEA_EP_TTL= "seaepTTL";
  public  static  final  int STEALTH_SEA_EP_TTL_DEFAULT= 30;
  /**
   * 解析最大尝试次数
   */
  public  static  final  String STEALTH_SEA_EP_TRY_MAX= "seaepTryMax";
  public  static  final  int STEALTH_SEA_EP_TRY_MAX_DEFAULT= 3;
  /**
   * 解析失败后再次尝试间隔单位毫秒
   */

  public  static  final  String STEALTH_SEA_EP_INTV= "seaepTryIntv";
  public  static  final  int STEALTH_SEA_EP_INTV_DEFAULT= 5000;

  /**
   * cid
   */
  public  static  final  String STEALTH_SEA_CID = "stealthCID";
  public  static  final  String STEALTH_SEA_CID_DEFAULT = "";
  /**
   * 随机游走分母
   */
  public static final String  STEALTH_PROB_DENOMINATOR = "probDenominator";
  public static final int  STEALTH_PROB_DENOMINATOR_DEFAULT = 100;
  /**
   * 随机游走分子
   */

  public static final String  STEALTH_PROB_NUMERATOR = "probNumerator";
  public static final int  STEALTH_PROB_NUMERATOR_DEFAULT = 40;
  /**
   * 下一跳节点数
   */
  public static final String STEALTH_NEXT_NODE_NUM = "nextNodeNum";
  public static final int  STEALTH_NEXT_NODE_NUM_DEFAULT = 8;
  /**
   * 吓一跳节点更新间隔单位毫秒
   */
  public static final String STEALTH_NEXT_NODE_UPDATE_INTV = "nextNodeUpdateIntv";
  public static final int STEALTH_NEXT_NODE_UPDATE_INTV_DEFAULT = 60000;



  /**
   * src表index配置
   */
  public static final String SRC_INDEX =  "srcIndex";
  public static final int SRC_INDEX_DEFAULT =  0;

  public static  final  int SOCKET_PORT=60023;

  public static final String APP_NAME = "StealthApp";


  /**
   * 保存各个设备的注册时的ip，以方便在应用重启以后同步信息
   */
  public static final String STEALTH_SEAID_IP_INFO = "stealth_seaid_ip_info";


  /**
   * 配置文件key
   */
  public static final String STEALTH_CONFIG_KEY = "stealth";
  public static final String STEALTH_CONFIG_STEALTH_IDS_KEY = "stealthIds";
  public static final String STEALTH_CONFIG_DEVICE_ID_KEY = "deviceIds";
  public static final String STEALTH_CONFIG_STEALTH_ID_KEY = "stealthId";
  public static final String STEALTH_CONFIG_STEALTH_PROB_NUMERATOR_KEY = "probNumerator";
  public static final String STEALTH_CONFIG_STEALTH_PROB_DENOMINATOR_KEY = "probDenominator";
  public static final String STEALTH_CONFIG_STEALTH_NEXT_NODE_NUM_KEY = "nextNodeNum";



  public static final String STEALTH_CONFIG_COMMON_KEY = "common";
  public static final String STEALTH_CONFIG_REDIS_KEY = "app:stealth:config";


  public static final String STEALTH_CONFIG_SEAEP_LEVEL1_NA_KEY = "seaepLevel1Na";
  public static final String STEALTH_CONFIG_SEAEP_LEVEL1_NA_DEFAULT = "2001:2000:200:beef::5";
  public static final String STEALTH_CONFIG_SEAEP_LEVEL1_PORT_KEY = "seaepLevel1Port";
  public static final int STEALTH_CONFIG_SEAEP_LEVEL1_PORT_DEFAULT = 10061;


  public static final int STEALTH_MAX_NEXT_NUM = 256;
  public static final int STEALTH_PROB_MAX_VALUE = 0xff;


  public static final int SERVER_PORT_MAX = 0xffff;
  public static final int STEALTH_ID_MAX_LENGTH = 40;
}
