package nnnmc.seanet.controller.multipath.beans;

import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/7/1
 * @since SeaCentralCtl 1.4.0
 **/
public class RttProbInfo {
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());
    private DeviceId deviceId;
    private HashMap<RelayNextHop,Ip6Address> relayMap = new HashMap<>();

    public RttProbInfo(){};
    public RttProbInfo(RelayNextHop relayNextHop, Ip6Address srcPeIp, DeviceId deviceId){
        this.relayMap.put(relayNextHop,srcPeIp);
        this.deviceId = deviceId;
    }
    public void addRelayNextHop(RelayNextHop relayNextHop, Ip6Address srcPeIp){
        if(relayMap.containsKey(relayNextHop)){
            Ip6Address srcIp = relayMap.get(relayNextHop);
            if(srcIp != null){
                LOGGER.warn("srcIp exist!!Update srcIp! old src: {}; new src : {} ; relay : {}",srcIp,srcPeIp,relayNextHop);
                relayMap.replace(relayNextHop,srcPeIp);
            }else{
                LOGGER.warn("srcIp null!!Update srcIp! old src: {}; new src : {} ; relay : {}",srcIp,srcPeIp,relayNextHop);
                relayMap.replace(relayNextHop,srcPeIp);
            }
        }else {
            LOGGER.info("add to rtt prob info. device{} ; new src : {}  relay: {} ",deviceId,srcPeIp,relayNextHop);
            relayMap.put(relayNextHop,srcPeIp);
        }

    }

    public void delRelayNextHop(RelayNextHop relayNextHop, Ip6Address srcPeIp){
        if(relayMap.containsKey(relayNextHop)){
            Ip6Address srcIp = relayMap.get(relayNextHop);
            if(srcIp == null){
                LOGGER.warn("srcIp dont exist!!Update srcIp! src: {}; ; relay : {}",srcPeIp,relayNextHop);
                relayMap.remove(relayNextHop);
                return;
            }
            if(Objects.equals(srcIp,srcPeIp)){
                relayMap.remove(relayNextHop,srcPeIp);
            }else{
                LOGGER.warn(" a different srcIp in cache!! not operating! device : {} ; cached src: {}; target src : {} ; relay : {}",deviceId,srcIp,srcPeIp,relayNextHop);
            }
        }
    }

    public Set<RelayNextHop> getRelayNetHopSet(){
        return relayMap.keySet();
    }

    public boolean isEmpty(){
        return relayMap.isEmpty();
    }

    public Ip6Address getRelaySrc(RelayNextHop relayNextHop){
        return relayMap.get(relayNextHop);
    }
}
