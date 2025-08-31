package nnnmc.seanet.controller.iproute.bean.cfg;

/**
 * @author puhaiyang
 * @since 2024/2/1 17:33
 * DeviceInfoCfg
 */
public class DeviceInfoCfg {
    /**
     * "deviceId": "pof:0000000000000001",
     */
    private String deviceId;
    /**
     * "downBandwidth": 50000,
     */
    private Integer downBandwidth;
    /**
     * "province",
     */
    private String province;
    /**
     * "nodeType": 1,
     */
    private Integer nodeType;
    /**
     * "upBandwidth": 50000
     */
    private Integer upBandwidth;


    public DeviceInfoCfg() {
    }

    public DeviceInfoCfg(String deviceId, Integer downBandwidth, String province, Integer nodeType, Integer upBandwidth) {
        this.deviceId = deviceId;
        this.downBandwidth = downBandwidth;
        this.province = province;
        this.nodeType = nodeType;
        this.upBandwidth = upBandwidth;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public Integer getDownBandwidth() {
        return downBandwidth;
    }

    public void setDownBandwidth(Integer downBandwidth) {
        this.downBandwidth = downBandwidth;
    }

    public String getProvince() {
        return province;
    }

    public void setProvince(String province) {
        this.province = province;
    }

    public Integer getNodeType() {
        return nodeType;
    }

    public void setNodeType(Integer nodeType) {
        this.nodeType = nodeType;
    }

    public Integer getUpBandwidth() {
        return upBandwidth;
    }

    public void setUpBandwidth(Integer upBandwidth) {
        this.upBandwidth = upBandwidth;
    }

    @Override
    public String toString() {
        return "DeviceInfoCfg{" +
                "deviceId='" + deviceId + '\'' +
                ", downBandwidth=" + downBandwidth +
                ", ispType=" + province +
                ", nodeType=" + nodeType +
                ", upBandwidth=" + upBandwidth +
                '}';
    }
}
