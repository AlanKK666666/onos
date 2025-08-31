package org.onosproject.net.config.basics;

import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.onosproject.net.Device;
import org.onosproject.net.Province;

import java.util.Map;

/**
 * @author puhaiyang
 * @since 2023/12/11 13:12
 * DeviceInfoConfig
 */
public class DeviceInfoConfig {
    public static final String NODE_TYPE = "nodeType";
    public static final String UP_BANDWIDTH = "upBandwidth";
    public static final String DOWN_BANDWIDTH = "downBandwidth";

    public static final String PROVINCE = "province";
    public DeviceInfoConfig() {
    }

    public static DeviceInfoConfig valueOf(Map<String, String> map) {
        if (MapUtils.isEmpty(map)) {
            return null;
        }
        DeviceInfoConfig deviceInfoConfig = new DeviceInfoConfig();
        String nodeTypeObj = map.get(NODE_TYPE);
        String provinceObj = map.get(PROVINCE);
        String upBandwidthObj = map.get(UP_BANDWIDTH);
        String downBandwidthObj = map.get(DOWN_BANDWIDTH);

        if (StringUtils.isAnyBlank(nodeTypeObj, provinceObj, upBandwidthObj, downBandwidthObj)) {
            return null;
        }

        try {
            deviceInfoConfig.setNodeType(Device.NodeType.typeOf(Integer.parseInt(nodeTypeObj)));
            deviceInfoConfig.setProvince(Province.getProvinceByName(provinceObj));
            deviceInfoConfig.setUpBandwidth(Integer.parseInt(upBandwidthObj));
            deviceInfoConfig.setDownBandwidth(Integer.parseInt(downBandwidthObj));
            return deviceInfoConfig;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private Province province;
    private Device.NodeType nodeType;
    private int upBandwidth;
    private int downBandwidth;

    public Province getProvince() {
        return province;
    }

    public void setProvince(Province province) {
        this.province = province;
    }

    public Device.NodeType getNodeType() {
        return nodeType;
    }

    public void setNodeType(Device.NodeType nodeType) {
        this.nodeType = nodeType;
    }

    public int getUpBandwidth() {
        return upBandwidth;
    }

    public void setUpBandwidth(int upBandwidth) {
        this.upBandwidth = upBandwidth;
    }

    public int getDownBandwidth() {
        return downBandwidth;
    }

    public void setDownBandwidth(int downBandwidth) {
        this.downBandwidth = downBandwidth;
    }

    @Override
    public String toString() {
        return "DeviceInfoConfig{" +
                "province=" + province +
                ", nodeType=" + nodeType +
                ", upBandwidth=" + upBandwidth +
                ", downBandwidth=" + downBandwidth +
                '}';
    }
}
