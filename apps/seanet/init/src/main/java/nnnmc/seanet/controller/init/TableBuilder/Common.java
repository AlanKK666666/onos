package nnnmc.seanet.controller.init.TableBuilder;



public final class Common {
    private Common() {

    }

    /**
     * 表项优先级定义
     */
    static final int DEFAULT_PRIORITY = 1000;
    static final int BASE_PRIORITY = 3500;
    static final int CDNStreaming_PRIORITY = 3000;
    static final int MOBILITY_PRIORITY = 5000;
    static final int ISIS_OSPF_PRIORITY=5500;
    static final int INT_BASE_PRIORITY = 4000;

    /**
     * 特定协议固定mac地址
     */
    static final String ISIS_DSTMAC_14 = "01:80:c2:00:00:14";
    static final String ISIS_DSTMAC_15 = "01:80:c2:00:00:15";
    static final String ISIS_DSTMAC_P2P = "09:00:2b:00:00:05";

    static final String OSPFv3_DSTMAC_05 = "33:33:00:00:00:05";
    static final String OSPFv3_DSTMAC_06 = "33:33:00:00:00:06";
    static final String OSPFv2_DSTMAC_05 = "01:00:5e:00:00:05";
    static final String OSPFv2_DSTMAC_06 = "01:00:5e:00:00:06";
    static final String RS_DSTMAC = "33:33:00:00:00:02";

    /**
     *保留的ip地址
     */
    static final String OSPFv3_1 = "ff02:0:0:0:0:0:0:5/128";
    static final String OSPFv3_2 = "ff02:0:0:0:0:0:0:6/128";

    static final String OSPFv2_1 = "224.0.0.5/32";
    static final String OSPFv2_2 = "224.0.0.6/32";
    static final String IPv4Broadcast = "255.255.255.255/32";


    static final String Ipv6mcast_mac = "33:33:00:01:00:02";
    static final String Ipv6mcast_ip = "ff02:0:0:0:0:0:1:2/128";
    static final String ICMPv6_MCAST_ROUTER = "ff02::2/128";

    /**
     * 各协议标识字段
     */
    static final int IPV4 = 0x0800;
    static final int IPV6 = 0x86dd;
    static final int ARP = 0x0806;
    static final int VLAN = 0x8100;
    static final int UDP = 0x11;
    static final int OSPFv2 = 0x59;
    static final int OSPFv3 = 0x59;
    static final int ICMPv6 = 0x3A;
    static final int ICMPv4 = 0x01;
    static final int SEADP = 0x99;
    static final int LLDP = 0x88cc;

    static final int IDP = 0x92;
    static final int SCMP = 0x94;
    static final int SEAID_TYPE_MULTICAST = 0x2;
    static final int PKT_OUT_PORT = 65535;
    static final short eidnxthdr_seacast = 0x1;   //组播

    /**
     *特定表指令块类别预定义
     */
    static final int Table6InsBlockForLocallinkAndGlobalIP = 1;
    static final int Table6InsBlockForMcast = 2;
    static final int Table6InsBlockForOspfv3 = 3;
    static final int Table6InsBlockForDhcpv6Request = 4;

    static final int Table4InsBlockForLocal = 1;
    static final int Table4InsBlockForBroadcast = 2;
    static final int Table4InsBlockForOspfv2 = 3;

    /**
     * 流表id、表大小及flowmetadata定义
     */

    static final int DISPATCH_TABLE_ID = 0;
    static final int DISPATCH_TABLE_SIZE = 32;
    static final int DISPATCH_TABLE_FLOWMETADATA_LEN = 4;

    static final int IPV4_TABLE_ID = 4;
    static final int IPV4_TABLE_SIZE = 64;

    static final int IPV6_HOST_TABLE_ID = 53;
    static final int IPV4_HOST_TABLE_ID = 55;
    static final int IPV6_HOST_TABLE_SIZE = 1024;
    static final int IPV4_HOST_TABLE_SIZE = 1024;
    static final int IPV6_HOST_TABLE_FLOWMETADATA_LEN = 3;
    static final int IPV4_HOST_TABLE_FLOWMETADATA_LEN = 3;

    static final int IPV6_LPM_TABLE_ID = 54;
    static final int IPV4_LPM_TABLE_ID = 56;
    static final int IPV6_LPM_TABLE_SIZE = 64;
    static final int IPV4_LPM_TABLE_SIZE = 64;
    static final int IPV6_LPM_TABLE_FLOWMETADATA_LEN = 3;
    static final int IPV4_LPM_TABLE_FLOWMETADATA_LEN = 3;

    static final int IPV6_NEIGH_TABLE_ID = 57;
    static final int IPV4_NEIGH_TABLE_ID = 59;
    static final int IPV6_NEIGH_TABLE_SIZE = 1024;
    static final int IPV4_NEIGH_TABLE_SIZE = 1024;
    static final int IPV6_NEIGH_TABLE_FLOWMETADATA_LEN = 23;
    static final int IPV4_NEIGH_TABLE_FLOWMETADATA_LEN = 23;

    static final int SRCV6_TABLE_ID = 48;
    static final int SRCV6_TABLE_SIZE = 64;
    static final int SRCV6_TABLE_FLOWMETADATA_LEN = 16;
    static final int DEFAULT_SRCV6_INDEX = 0;

    static final int LOCALETH_TABLE_ID = 64;
    static final int LOCALETH_TABLE_SIZE = 128;
    static final int LOCALETH_TABLE_FLOWMETADATA_LEN = 3;

    static final int LOCALIP_TABLE_ID = 65;
    static final int LOCALIP_TABLE_SIZE = 128;

    static final int OFIB1_TABLE_ID = 45;
    static final int OFIB1_TABLE_SIZE = 4*1024;
    static final int OFIB1_FLOWMETADATA_LEN =5;
    static final int OFIB2_TABLE_ID = 46;
    static final int OFIB2_TABLE_SIZE = 256*1024;
    static final int OFIB2_FLOWMETADATA_LEN =5;
    static final int OFIB3_TABLE_ID = 47;
    static final int OFIB3_TABLE_SIZE = 4*1024;
    static final int OFIB3_FLOWMETADATA_LEN =16;

    static final int INT_TABLE_ID = 51;
    static final int INT_TABLE_SIZE = 1;

    static final int SEAID_TABLE_ID = 25;
    static final int SEAID_TABLE_SIZE = 64*1024;
    static final int SEAID_TABLE_FLOWMETADATA_LEN = 18;

    static final int MLPSEAID_TABLE_ID = 21;
    static final int MLPSEAID_TABLE_SIZE = 1024;
    static final int MLPSEAID_TABLE_FLOWMETADATA_LEN = 33;

    static final int ALG1_TABLE_ID = 26;
    static final int ALG1_TABLE_SIZE = 1024;
    static final int ALG1_TABLE_FLOWMETADATA_LEN = 12;

    static final int ALG2_TABLE_ID = 27;
    static final int ALG2_TABLE_SIZE = 1024;
    static final int ALG2_TABLE_FLOWMETADATA_LEN = 1;


    static final int IP_CHANGE_TABLE_ID = 30;
    static final int IP_CHANGE_TABLE_SIZE = 4*1024;
    static final int IP_CHANGE_TABLE_FLOWMETADATA_LEN = 17;

    static final int HIGH_REL_ING_TABLE_ID = 66;
    static final int HIGH_REL_ING_TABLE_SIZE = 1024;
    static final int HIGH_REL_ING_TABLE_FLOWMETADATA_LEN = 8;

    static final int HIGH_REL_EG_TABLE_ID = 96;
    public static final int HIGH_REL_EG_TABLE_SIZE = 1024;
    public static final int HIGH_REL_EG_TABLE_FLOWMETADATA_LEN = 8;

    static final int NATV6_TABLE_ID = 7;
    static final int NATV6_TABLE_SIZE = 1024;
    static final int NATV6_TABLE_FLOWMETADATA_LEN = 16;

    static final int NATV4_TABLE_ID = 5;
    static final int NATV4_TABLE_SIZE = 1024;
    static final int NATV4_TABLE_FLOWMETADATA_LEN = 4;

    static final int SEA_NAT_TABLE_ID = 52;
    static final int SEA_NAT_TABLE_SIZE = 64*1024;
    static final int SEA_NAT_TABLE_FLOWMETADATA_LEN = 16;

    static final int EXT_ADDR_TABLE_ID = 20;
    static final int EXT_ADDR_TABLE_SIZE = 4*1024;
    static final int EXT_ADDR_TABLE_FLOWMETADATA_LEN = 38;

    static final int DEFAULT_TABLE_SIZE = 1024*64;
    static final int DEFAULT_FLOWMETADATA_LEN = 0;
    static final int defaultTableId = 0xffffffff;
    static final int DEFAULT_LINEAR_INDEX = 0xffff;
    static final int HE_SHM = 0xffe9;
    static final int XE_PORT = 255;
    static final String XE_STR = "00FF";   //十六进制字符串，xe内部端口
    static final String XE_TO_XE_PORT = "2758";   //十六进制字符串，xe间通信本机使用端口号10072
    static final String XE_TO_NMRS_PORT = "2759";  ////十六进制字符串，xe-解析通信本机使用端口号10073
    /**
     * 其他预定义常量
     */
    static final short heShm = (short)0xffe9;
    static final int VLAN_OFFSET = 14*8+4;
    static final int SEAID_DEFAULT_LEN = 20*8;
    static final int IPV6_OFFSET=40;
    static final int DEFAULT_KNI0 = 1;
    static final int DEFAULT_KNI0_BIG_NODE = 0;
    private static final byte[] IPV6_MASK = {(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff
            ,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff
            ,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff
            ,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff};
    public static final int FLOWRULE_FAILED_TYPE_TABLE = 1;
    public static final int FLOW_TABLE_FAILED_CODE = 1;

    public static final int GATEWAY_PORT = 0x01f4;//500
    public static final String GATEWAY_PORT_STRING = "01f4";//为GATEWAY_PORT的HexString
    public static final int SERVICETYPE_LEN = 6;
    public static final int MULTICAST_TOPO_ID = 17;
    public static final int IRA_MULTICAST = 0x3;
    public static final int IRA_MULTIPATH = 0x1;
    public static final int IRA_STEALTH = 0x2;
    public static final int IRA_ZERO = 0;
    public static final int INPORT_INTF = 3;
    public static final int INPORT_KNI = 0;
    public static final int INPORT_HE = 2;
    public static final int INPORT_GATEWAY = 1;
    /**
     * pkt ofset
     */

    public static final int DSTID_OFFSET_IN_IDP = 8*8;
    public static final int HEADERLEN_OFFSET_IN_IDP = 2*8;
    public static final int HEADERLEN_LEN_IN_IDP = 8;
    public static final int SIDTYPE_OFFSET_IN_IDP = 4*8+4;
    public static final int IDLENGTH_OFFSET_IN_IDP = 5*8;
    public static final int SERVTYPE_OFFSET_IN_IDP = 6*8;
    public static final int SERVTYPE_LEN_IN_IDP = 6;
    public static final int ID_LEN_IN_IDP = 20;//byte

    public static final int CODE_OFFSET_IN_SCMPID = 8;
    public static final int CODE_LEN_IN_SCMPID = 8;
    public static final int MLP_CUSTOMINFO_TYPE_OFFSET_IN_SCMPID = 8*40;
    public static final int MLP_CUSTOMINFO_TYPE_LEN_IN_SCMPID = 8*2;
    public static final int UIrA_OFFSET_IN_IDP = 48*8+3;
    public static final int UIrA_LEN_IN_IDP = 3;
    public static final int MLP_EMITTIME_IN_SCMPID = MLP_CUSTOMINFO_TYPE_OFFSET_IN_SCMPID + 4*8;
    public static final int MLP_RECIEVETIME_IN_SCMPID =  MLP_CUSTOMINFO_TYPE_OFFSET_IN_SCMPID + 4*8+8*8;
    /**
     * packetmetadata
     */
    public static final int EXT_ADDR_OFFSET_IN_PACKETMETADATA = 60*8;
    // public static final int DST_IP_OFFSET_IN_PACKETMETADATA = 28*8;
    public static final int INT_FLAG_IN_PACKETMETADATA = 4*8+4;
    public static final int GATEWAY_FLAG_IN_PACKETMETADATA = 5*8+1;
    public static final int LOCAL_OFFSET_IN_PACKETMETADATA = 33;
    public static final int IP_OFFSET_IN_PACKETMETADATA = 11*8;
    public static final int IDP_OFFSET_IN_PACKETMETADATA = 12*8;
    public static final int SEATL_OFFSET_IN_PACKETMETADATA = 13*8;
    public static final int INT_OFFSET_IN_PACKETMETADATA = 14*8;
    public static final int AUXID_OFFSET_IN_PACKETMETADATA = 15*8;
    public static final int AUXNUM_OFFSET_IN_PACKETMETADATA = 5*8+6;
    public static final int AUXNUM_LEN_IN_PACKETMETADATA = 3;
    public static final int PKT_INFO_LENGTH_IN_PACKETMETADATA = 35;
    public static final int EA_OFFSET_IN_PACKETMETADATA = (5*8)+5;
    public static final int RFLAG_OFFSET_IN_PACKETMETADATA = 32 + 8 + 3;
    public static final int EXT_DST_FLAG_OFFSET_IN_PACKETMETADATA = (5*8)+1;
    public static final int OUTPORT = 32*4+16;
    public static final int SEATL_OFFSET = IDP_OFFSET_IN_PACKETMETADATA + 8;
    public static final int RFLAG_TABLE_FLAG_OFFSET = 32+10;
    public static final int SCMPID_FLAG_OFFSET = 32+2;

    public static final int RPN_OFFSET = 32*5;
    public static final int DIRECT_UNDERLAY_OFFSET_IN_PACKETMETADATA = 5*8;
    public static final int LOCAL_IP_OFFSET_IN_PACKETMETADATA = 7*32;
    public static final int RSIP_OFFSET_IN_PACKETMETADATA = 32*4;
    public static final int UIrA_OFFSET_IN_PACKETMETADATA = 9*8+3;
    public static final int UIrA_LEN_IN_PACKETMETADATA = 3;
    public static final int MIrA_OFFSET_IN_PACKETMETADATA = 9*8;
    public static final int MIrA_LEN_IN_PACKETMETADATA = 3;


    public static final int[] PKTINFO_SEC_LENGTH = {2*8, 8, 4, 2, 2, 1 ,1 ,1};

    public static final int IRA_TYPE_OFFSET_IN_PACKETMETADATA = 3*8;
    public static final int CTL_OFFSET_IN_PACKETMETADATA = 9*8-1;
    public static final int SRCFLAG_OFFSET_IN_PACKETMETADATA = 4*8+5;
    public static final int NEXTIP_OFFSET_IN_PACKETMETADATA = 44*8;
    public static final int IRA_TYPE_LENGTH_IN_PACKETMETADATA = 4;
    //public static final int IRA_PARA_OFFSET_IN_PACKETMETADATA = 11;
    public static final int OFIB_INDEX_OFFSET_IN_PACKETMETADATA = 24*8;
    public static final int OFIB_INDEX_LEN_IN_PACKETMETADATA = 4*8;
    public static final int INPORT_TYPE_OFFSET_IN_PACKETMETADATA = 3*8+4;
    public static final int INPORT_TYPE_LEN_IN_PACKETMETADATA = 2;
    public static final int SRCINDEX_OFFSET_IN_PACKETMETADATA = 7*8;
    public static final int SRCINDEX_LEN_IN_PACKETMETADATA = 4;
    public static final int HOPCOUNT_LEN_IN_PACKETMETADATA = 8;
    public static final int HOPCOUNT_OFFSET_IN_PACKETMETADATA = 17*8;
    public static final int SEQUENCENUMIP_LEN_IN_PACKETMETADATA = 8;
    public static final int SEQUENCENUMIP_OFFSET_IN_PACKETMETADATA = 19*8;
    public static final int VLANFLAG_OFFSET_IN_PACKETMETADATA = 35;
    public static final int RANDOM_OFFSET_IN_PACKETMETADATA = 44*8 + 16*8 + 16*8;
    public static final int RANDOM_LEN_IN_PACKETMETADATA = 8;

    public static final int IP_NUM_OFFSET_IN_PACKETMETADATA = 608 + 32;
    public static final int GLOBAL_INDEX_OFFSET_IN_PACKETMETADATA = 608 + 32 + 32;
    public static final int PKT_NUM_OFFSET_IN_PACKETMETADATA = 608 + 16;
    public static final int CWS_LIST_OFFSET_IN_PACKETMETADATA = 608 + 32 + 32 + 128;

    public static final int HASH_OFFSET_IN_PACKETMETADATA = 608 + 32 + 32 + 128 + 96;

    public static final int CALCUTEMP_OFFSET_IN_PACKETMETADATA = 132*8;

    // SEAID flowMeta for multipath
    public static final int SEAID_FLOW_META_PKT_NUM_OFFSET = 0;
    public static final int MULTIPATH_PKT_NUM_LEN = 2*8;
    public static final int SEAID_FLOW_META_IP_NUM_OFFSET = 2*8;
    public static final int MULTIPATH_IP_NUM_LEN = 1*8;
    public static final int SEAID_FLOW_META_IP_GLOBAL_INDEX_OFFSET = (2+1)*8;
    public static final int MULTIPATH_GLOBAL_INDEX_SINGLE_LEN = 2*8;
    public static final int SEAID_FLOW_META_WP_NUM_OFFSET = (2+1+2*8)*8;
    public static final int MULTIPATH_WP_NUM_LEN = 2*8;
    public static final int SEAID_FLOW_META_CWS_LIST_OFFSET = (2+1+2*8+2)*8;
    public static final int MULTIPATH_CWS_LIST_SINGLE_LEN = 1*8;
    public static final int MULTIPATH_PKT_SAMPLE_INTERVAL = 1000;


    // ALG1 flowMeta for multipath
    public static final int ALG1_FLOW_META_PATH_LIST_OFFSET = 0;
    public static final int ALG1_FLOW_META_PATH_LIST_SINGLE_LEN = 1*8;

    public static final int PACKET_AU_NUM_OFFSET = 24 + 2;
    public static final int PACKET_AU_NUM_LEN = 3;
    public static final int PACKET_MIRA_OFFSET = 48 * 8;
    public static final int PACKET_UIRA_OFFSET = 48 * 8 + 3;
    public static final int PACKET_IRA_LEN = 3;
    public static final int PACKET_AUXSEAID_OFFSET = 68 * 8;
    public static final int PACKET_DSTIP_OFFSET = 24 * 8;

}
