package nnnmc.seanet.controller.multipath.beans;

import nnnmc.seanet.controller.multipath.seaep.SeaepLevel;

/**
 * <pre>
 *      多路径模块常量
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/21
 * @since SeaCentralCtl 1.4.0
 **/
public final class MultipathConsts {

    private MultipathConsts(){
    }

    public static final byte NLT_IDPV6 = 0x00;
    public static final int IPV6_NEXT_HEADER_IDP = 0x92;

    public static final String COMMA = ",";

    public static final int SEAID_LEN = 20;

    public static final int MULTIPATH_PORT = 60027;

    public static final int MAX_RELAY_NUM = 8;

    public static final int SEA_ID_TABLE_ID = 21;
    public static final int PKT_NUM_LEN_GLB_METADATA = 2;
    public static final int OFIB1_TABLE_ID = 45;

    public static final String MULTIPATH_CONFIG_KEY = "multipath";
    public static final String MULTIPATH_CONFIG = "multipath";
    public static final String COMMON_CONFIG_KEY = "common";

    public static final int MLP_DEFAULT_TOPO = 0;
    public static final int IPV6_LEN = 16;
    public static final int IDP_OFFSET_IN_PACKETMETADATA = 12*8;

    public static final int HEIG_REL_EG_TABLEID = 96;
    public static final int IRATC_LEN = 8;
    public static final int MIRA_LEN = 3;
    public static final int UIRA_LEN = 3;

    public static final int MLP_IRA_TYPE = 0x1;

    public static final SeaepLevel DEFAULT_SEAEP_LEVEL = SeaepLevel.ENHANCE_C1;
}
