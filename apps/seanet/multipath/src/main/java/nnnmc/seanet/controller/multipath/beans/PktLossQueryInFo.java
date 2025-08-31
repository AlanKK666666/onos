package nnnmc.seanet.controller.multipath.beans;

import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/6/29
 * @since SeaCentralCtl 1.4.0
 **/
public class PktLossQueryInFo {
    private DeviceId srcDevice;//pktout设备
    private Map<Ip6Address,Integer> queryIpSet = new HashMap<>();
    public PktLossQueryInFo(){};
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());

    public PktLossQueryInFo(DeviceId deviceId, Ip6Address dstIp){
        this.srcDevice = deviceId;
        this.queryIpSet.put(dstIp,1);
    }

    public void addQueryIp(Ip6Address dstIp){
        queryIpSet.putIfAbsent(dstIp,0);
        int usedTime = queryIpSet.get(dstIp);
        if(usedTime < 0){
            LOGGER.error("queryInfo usedTime err!! ip {}", dstIp);
        }
        queryIpSet.replace(dstIp, usedTime+1);
    }
    public void delQueryIp(Ip6Address dstIp){
        if(!queryIpSet.containsKey(dstIp)){
            LOGGER.warn("already delete! ip {}", dstIp);
        }
        int usedTime = queryIpSet.get(dstIp);
        if(usedTime < 1){
            LOGGER.warn("queryInfo usedTime warning!! ip {}, usedTime {}", dstIp,usedTime);
            queryIpSet.remove(dstIp);
            return;
        }
        queryIpSet.replace(dstIp, usedTime-1);
        if(usedTime == 0){
            queryIpSet.remove(dstIp);
        }
    }

    public boolean isEmpty(){
        return queryIpSet.isEmpty();
    }

    public DeviceId getSrcDevice(){
        return srcDevice;
    }

    public Set<Ip6Address> getQueryIps(){
        return queryIpSet.keySet();
    }
}
