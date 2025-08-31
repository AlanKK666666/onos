package nnnmc.seanet.controller.iproute.bean.cfg;

/**
 * @author puhaiyang
 * @since 2024/2/1 17:33
 * RibCfg
 */
public class RibCfg {
    /**
     * "deviceId": "pof:000000000000000a"
     */
    private String deviceId;
    /**
     * "nextHop": "2001:1001:200:beef::1"
     */
    private String nextHop;
    /**
     * "prefix": "2001:1001:200:beef::/64"
     */
    private String prefix;


    public RibCfg() {
    }

    public RibCfg(String deviceId, String nextHop, String prefix) {
        this.deviceId = deviceId;
        this.nextHop = nextHop;
        this.prefix = prefix;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getNextHop() {
        return nextHop;
    }

    public void setNextHop(String nextHop) {
        this.nextHop = nextHop;
    }

    public String getPrefix() {
        return prefix;
    }

    public void setPrefix(String prefix) {
        this.prefix = prefix;
    }

    @Override
    public String toString() {
        return "RibCfg{" +
                "deviceId='" + deviceId + '\'' +
                ", nextHop='" + nextHop + '\'' +
                ", prefix='" + prefix + '\'' +
                '}';
    }
}
