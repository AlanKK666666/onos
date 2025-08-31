package nnnmc.seanet.overlay.entity;

import org.onlab.packet.Ip6Address;
import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.net.DeviceId;

/**
 * overlayIp
 *
 * OverlayLink和OverlayRoute中的地址标识，根据情况可以有多种类型，例如普通IPv6地址或小节点地址标识字符串
 *
 * @author xiewei
 * @date 2023/12/26
 * @since SeaCentralCtl 1.4.0
 **/
public final class OverlayIp {
    public static enum TYPE{
        IPV6,
        IPV6ID;
    }
    private OverlayIp.TYPE type;
    private String overlayIpString;

    /**
     * 构造函数
     * @param ipString
     */
    public OverlayIp(String ipString){
        try{
            Ip6Address.valueOf(ipString);
            this.type = TYPE.IPV6;
            this.overlayIpString = ipString;
        } catch (Exception e) {
            if(isIpv6Id(ipString)){
                this.type = TYPE.IPV6ID;
                this.overlayIpString = ipString;
            }else{
                String msg = "Invalid OverlayIP address string: " + ipString;
                throw new IllegalArgumentException(msg);
            }
        }
    }

    /**
     * 判断字符串是否是deviceId/ISP
     * @param string 字符串
     * @return true/false
     */
    private boolean isIpv6Id(String string){
        if(! DeviceUtil.isDeviceIdValid(string)){
            return false;
        }
        return true;
    }

    @Override
    public String toString(){
        return overlayIpString;
    }

    /**
     * 获取IP6Adress，若不是普通IPv6地址则返回null
     * @return Ip6Address/null
     */
    public Ip6Address toIpv6(){
        if(type.equals(TYPE.IPV6)){
            return Ip6Address.valueOf(overlayIpString);
        }
        return null;
    }
    @Override
    public int hashCode() {
        return overlayIpString.hashCode();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        OverlayIp that = (OverlayIp) o;

        if (type != that.type) {
            return false;
        }
        if (!overlayIpString.equals(that.overlayIpString)) {
            return false;
        }
        return true;
    }

    public boolean isIpv6Adress(){
        return type.equals(TYPE.IPV6);
    }
    public boolean isIpv6Id(){
        return type.equals(TYPE.IPV6ID);
    }

    /**
     * 将ipv6Id转为deviceId
     * @param overlayIp overlayIp
     * @return deviceId
     */
    public static DeviceId getDeviceIdFromIpv6Id(OverlayIp overlayIp){
        if(!overlayIp.isIpv6Id()){
            return null;
        }
        return DeviceId.deviceId(overlayIp.toString());
    }

    public static boolean isOverlayIp(String ipString){
        try{
            new OverlayIp(ipString);
        }catch (Exception e){
            return false;
        }
        return true;
    }
}
