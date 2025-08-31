package nnnmc.seanet.highrel.util;

/**
 * @author fany
 * @since 2023/11/24
 **/
public class HighRelCommon {
    private HighRelCommon() {}

    public static final String APP_NAME_SIMPLE = "highRel";

    public static final int ETHERN_TABLE_ID = 0;
    public static final int IRA_TABLE_ID = 15;
    public static final int HRL_SEND_TABLE_ID = 96; // hrl_table_1
    public static final int HRL_RECEIVE_TABLE_ID = 66; // hrl_table_2
    public static final int HE_SHM = 0xffe9;

    public static final int HRL_RPN_LEN = 32;

    public static final int HRL_AFTER_IDP_RST_OFFSET = 3 * 8 + 32 + 8;
    public static final int HRL_PACKET_RST_LEN = 1;

    public static final int HRL_AFTER_IDP_RPN_OFFSET = 3 * 8 + 32 + 32 + 16 * 8;
    public static final int HRL_FLOW_METADATA_RPN_OFFSET = 0;
    public static final int HRL_PACKET_METADATA_ETH_OFFSET = 32;
    public static final int HRL_PACKET_METADATA_ETH_OFFSET_LEN = 8;
    public static final int HRL_AFTER_IDP_RPARA_OFFSET = 3 * 8 + 32 + 8;
    public static final int HRL_AFTER_IDP_RPARA_LEN = 4;

    public static final int HRL_PACKET_METADATA_IDP_OFFSET = 32 + 32 + 16;
    public static final int HRL_PACKET_METADATA_IDP_OFFSET_LEN = 8;

    public static final int HRL_PACKET_METADATA_R_FLAG_TABLE_FLAG_OFFSET = 8;
    public static final int HRL_PACKET_METADATA_R_FLAG_TABLE_FLAG_LEN = 1;

    public static final int HRL_PACKET_METADATA_OUT_PORT_OFFSET = 32 + 16;
    public static final int HRL_PACKET_METADATA_OUT_PORT_LEN = 8;

    public static final int HRL_PACKET_METADATA_RPN_OFFSET = 32 + 32 + 32 + 128 + 128 + 128;

    public static final int HRL_FLOW_METADATA_SUM_OFFSET = 4 * 8;

    public static final int HRL_RECEIVE_FLOW_META_DATA_LEN = 8;
    public static final int HRL_SEND_FLOW_META_DATA_LEN = 8;

    public static final short PPPOE_TYPE = (short) 0x8864;

    public static final short V6_HEADER_LEN = 40;
    public static final short V6_DST_IP_OFFSET = 4 + 4 + 16;
    public static final short HRL_IPV6_LEN = 16;
    public static final int HRL_PACKET_METADATA_LOCAL_IP = 32*5 + 32 + 32;
    public static final int HRL_IPV6_BIT_LEN = 16 * 8;
    public static final int HRL_DST_IP_OFFSET = 24 * 8;
    public static final int HRL_PACKET_METADATA_NEXT_IP= 32*5 + 32 + 32 + 128;

    public static final String V6_FULL_MASK = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";

    public static final int BRANCH_NUMBER = 0X7FFFFFFF;

}
