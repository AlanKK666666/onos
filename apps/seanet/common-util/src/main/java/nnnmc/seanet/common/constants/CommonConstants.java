package nnnmc.seanet.common.constants;

/**
 * @author puhaiyang
 * @since 2023/11/11 16:25
 * CommonConstants
 */
public final class CommonConstants {
    public static final String DEFAULT_ROUTE_IPV4 = "0.0.0.0/0";
    public static final String DEFAULT_ROUTE_IPV6 = "::/0";
    /**
     * BASE_PRIORITY
     */
    public static final int BASE_PRIORITY = 3500;

    /**
     * json config key
     */
    public static final String CONFIG_KEY_COMMON = "common";
    public static final String CONFIG_KEY_SEAEP_GLOBAL_NA = "seaepGlobalNa";
    public static final String CONFIG_KEY_SEAEP_GLOBAL_PORT = "seaepGlobalPort";
    public static final String CONFIG_KEY_SEAEP_LEVEL1_NA = "seaepLevel1Na";
    public static final String CONFIG_KEY_SEAEP_LEVEL1_PORT = "seaepLevel1Port";
    public static final String CONFIG_KEY_SEAEP_LEVEL2_NA = "seaepLevel2Na";
    public static final String CONFIG_KEY_SEAEP_LEVEL2_PORT = "seaepLevel2Port";
    public static final String CONFIG_KEY_SEAEP_LEVEL3_NA = "seaepLevel3Na";
    public static final String CONFIG_KEY_SEAEP_LEVEL3_PORT = "seaepLevel3Port";


    /**
     * insblock cookies
     */

    public static final long LOCAL_ETH_INSBLOCK = 64;
    public static final long LOCAL_IP_INSBLOCK = 65;
    public static final long HIGH_REL_ING_INSBLOCK = 66;
    public static final long DISPATCH_INSBLOCK = 0;
    public static final long IPV4_INSBLOCK = 4;
    public static final long NATV4_INSBLOCK = 5;
    public static final long NATV6_INSBLOCK = 7;
    public static final long EXTADDR_INSBLOCK = 20;
    public static final long MLPSEAID_INSBLOCK = 21;
    public static final long MLPSEAID_ELSE_INSBLOCK = 212;
    public static final long SEAID_INSBLOCK = 25;
    public static final long ALG1_INSBLOCK = 26;
    public static final long ALG2_INSBLOCK = 27;
    public static final long IP_CHANGE_INSBLOCK = 30;
    public static final long OFIB1_INSBLOCK = 45;
    public static final long OFIB2_INSBLOCK = 46;
    public static final long OFIB3_INSBLOCK = 47;
    public static final long INT_INSBLOCK = 51;
    public static final long IPV6_HOST_INSBLOCK = 53;
    public static final long IPV6_LPM_INSBLOCK = 54;
    public static final long IPV6_NEIGH_INSBLOCK = 57;
    public static final long IPV4_HOST_INSBLOCK = 55;
    public static final long IPV4_LPM_INSBLOCK = 56;
    public static final long IPV4_NEIGH_INSBLOCK = 59;
    public static final long SRCV6_INSBLOCK = 48;
    public static final long HIGH_REL_ENG_INSBLOCK = 96;

    /**
     * ira insblock cookies info
     */

    public static final int EXTADDR_TABLE_MULTIPATH_INS_LEN = 0;
    public static final int EXTADDR_TABLE_STEALTH_INS_LEN = 25;
    public static final int SEAID_TABLE_MULTICAST_INS_LEN = 10;
    public static final int SEAID_TABLE_STEALTH_INS_LEN = 3;

    public static final int EXTADDR_TABLE_STEALTH_INS_OFFSET = 0 + EXTADDR_TABLE_MULTIPATH_INS_LEN + 1;
    public static final int SEAID_TABLE_MULTICAST_INS_OFFSET = 0 + 1;
    public static final int SEAID_TABLE_STEALTH_INS_OFFSET = 0 + SEAID_TABLE_MULTICAST_INS_LEN + 1;


    public static final int OFIB1_LOCAL_IP_INS_OFFSET = 23;
    public static final int OFIB1_NONLOCAL_IP_INS_OFFSET = 1;


}
