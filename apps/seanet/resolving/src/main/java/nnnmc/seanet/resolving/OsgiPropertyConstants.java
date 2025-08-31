package nnnmc.seanet.resolving;

/**
 * @author puhaiyang
 * @since 2022/12/6 13:56
 * OsgiPropertyConstants
 */
public final class OsgiPropertyConstants {
    private OsgiPropertyConstants() {
    }

    public static final int UDP_TABLE_ID_DEFAULT = 11;
    public static final int BASE_PRIORITY = 3500;

    public static final String eidName = "eidName";

    public static final String EID_NAME_DEFAULT_VALUE = "SEANET-COVERT";

    public static final String cidName = "cidName";
    public static final int CID_NAME_DEFAULT_VALUE = 0;

    public static final String resolvingServerPort = "resolvingServerPort";

    public static final int RESOLVING_SERVER_PORT_DEFAULT_VALUE = 10090;

    public static final String resolvingClientPort = "resolvingClientPort";

    public static final int RESOLVING_CLIENT_PORT_DEFAULT_VALUE = 10089;

    public static final String resolvingServerIp = "resolvingServerIp";

    public static final String RESOLVING_SERVER_IP_DEFAULT_VALUE = "2400:dd01:1037:2022:1:102::2";

    public static final String resolvingQueryInterval = "resolvingQueryInterval";

    public static final int RESOLVING_QUERY_INTERVAL_DEFAULT = 10;
}
