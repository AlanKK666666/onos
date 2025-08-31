package nnnmc.seanet.controller.iproute.bean.cfg;

/**
 * @author puhaiyang
 * @since 2024/2/1 17:33
 * IntfCfg
 */
public class IntfCfg {
    /**
     * "downBandwidth": 50000,
     */
    private Integer downBandwidth;
    /**
     * "ip": "2001:a002:200:beef::2/64",
     */
    private String ip;

    /**
     * "ispType": 2,
     */
    private Integer ispType;

    /**
     * "mac": "A4:23:05:00:22:01",
     */
    private String mac;

    /**
     * "name": "veth-0",
     */
    private String name;

    /**
     * "port": "pof:000000000000000a/1",
     */
    private String port;

    /**
     * "upBandwidth": 50000,
     */
    private Integer upBandwidth;

    /**
     * "vlan": 201
     */
    private Integer vlan;

    public IntfCfg() {
    }

    public IntfCfg(Integer downBandwidth, String ip, Integer ispType, String mac, String name, String port, Integer upBandwidth, Integer vlan) {
        this.downBandwidth = downBandwidth;
        this.ip = ip;
        this.ispType = ispType;
        this.mac = mac;
        this.name = name;
        this.port = port;
        this.upBandwidth = upBandwidth;
        this.vlan = vlan;
    }

    public Integer getDownBandwidth() {
        return downBandwidth;
    }

    public void setDownBandwidth(Integer downBandwidth) {
        this.downBandwidth = downBandwidth;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public Integer getIspType() {
        return ispType;
    }

    public void setIspType(Integer ispType) {
        this.ispType = ispType;
    }

    public String getMac() {
        return mac;
    }

    public void setMac(String mac) {
        this.mac = mac;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPort() {
        return port;
    }

    public void setPort(String port) {
        this.port = port;
    }

    public Integer getUpBandwidth() {
        return upBandwidth;
    }

    public void setUpBandwidth(Integer upBandwidth) {
        this.upBandwidth = upBandwidth;
    }

    public Integer getVlan() {
        return vlan;
    }

    public void setVlan(Integer vlan) {
        this.vlan = vlan;
    }

    @Override
    public String toString() {
        return "IntfCfg{" +
                "downBandwidth=" + downBandwidth +
                ", ip='" + ip + '\'' +
                ", ispType=" + ispType +
                ", mac='" + mac + '\'' +
                ", name='" + name + '\'' +
                ", port='" + port + '\'' +
                ", upBandwidth=" + upBandwidth +
                ", vlan=" + vlan +
                '}';
    }
}
