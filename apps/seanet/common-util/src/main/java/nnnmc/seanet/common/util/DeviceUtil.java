package nnnmc.seanet.common.util;

import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;

/**
 * @author puhaiyang
 * @since 2023/11/11 16:23
 * CheckDevice
 */
public class DeviceUtil {
    public static boolean isPof(DeviceId deviceId) {
        return deviceId.toString().startsWith("pof");
    }

    public static boolean isP4(DeviceId deviceId) {
        return deviceId.toString().startsWith("device");
    }

    public static boolean isPofStr(String deviceId) {
        return deviceId.startsWith("pof");
    }

    public static boolean isP4Str(String deviceId) {
        return deviceId.startsWith("device");
    }

    public static boolean isNetconf(DeviceId deviceId) {
        return deviceId.toString().startsWith("netconf");
    }


    /**
     * isLittleNode
     *
     * @param device device
     * @return true/false
     */
    public static boolean isLittleNode(Device device) {
        if (device == null) {
            return false;
        }
        return device.nodeType() == Device.NodeType.LITTLE_NODE;
    }

    /**
     * isBigNode
     *
     * @param device device
     * @return true/false
     */
    public static boolean isBigNode(Device device) {
        if (device == null) {
            return false;
        }
        return device.nodeType() == Device.NodeType.BIG_NODE;
    }

    /**
     * isTableReady
     *
     * @param device device
     * @return true/false
     */
    public static boolean isTableReady(Device device) {
        if (device == null) {
            return false;
        }
        return device.isTableReady();
    }

    /**
     *
     * @param deviceId
     * @return true/false
     */
    public static boolean isDeviceIdValid(String deviceId) {
        if (deviceId == null) {
            return false;
        }
        String[] deviceIdInfo = deviceId.split(":");
        if(deviceIdInfo.length != 2){
            return false;
        }
        if((!deviceIdInfo[0].equals("device"))&&(!deviceIdInfo[0].equals("pof"))){
            return false;
        }
        if(deviceIdInfo[1].length() != 16){
            return false;
        }
        if(!deviceIdInfo[1].matches("[0-9A-Fa-f]*")){
            return false;
        }
        return true;
    }
}

