package nnnmc.seanet.controller.multipath.beans;

import org.onlab.packet.Ip6Address;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/6/28
 * @since SeaCentralCtl 1.4.0
 **/
public class PktLossStats {
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());
    private Long lastSampleLostPkt = null;
    private Long lastSampleTotalPkt = null;
    private Long pktLoss = null;
    private Long pktTotal = null;
    private Double pktLossRate = null;
    private Long timeStamp = null;
    private Set<RelayNextHop> relaySets = new HashSet<>();
    private Ip6Address srcIp = null;
    private Ip6Address dstIp = null;
    private static final long UINT_32_MAX = (long) Math.pow(2,32);

    public PktLossStats(){};
    public PktLossStats(RelayNextHop relayNextHop, Ip6Address srcIp, Ip6Address dstIp){
        this.relaySets.add(relayNextHop);
        this.srcIp = srcIp;
        this.dstIp = dstIp;
    };

    public void updateLossPkt(long totalPkt, long samplelostPkt, long timeStamp, boolean reset){
        if(reset || lastSampleLostPkt == null || lastSampleTotalPkt == null){
            lastSampleTotalPkt = totalPkt;
            lastSampleLostPkt = samplelostPkt;
            this.timeStamp = timeStamp;
            return;//首次更新，不计算丢包率
        }
        if(samplelostPkt < lastSampleLostPkt){
            pktLoss = samplelostPkt+UINT_32_MAX-lastSampleLostPkt;
        }else{
            pktLoss = samplelostPkt - lastSampleLostPkt;
        }
        if(totalPkt < lastSampleTotalPkt){
            pktTotal = totalPkt+UINT_32_MAX-lastSampleTotalPkt;
        }else{
            pktTotal = totalPkt - lastSampleTotalPkt;
        }
        this.timeStamp = timeStamp;
        if(pktTotal<pktLoss){
            LOGGER.error("pktLossStats wrong! reset stats! srcIp{}, dstIP{}, relay {}", srcIp, dstIp, relaySets);
            lastSampleLostPkt = null;
            lastSampleTotalPkt = null;
            pktLoss = null;
            pktTotal = null;
            this.timeStamp = null;
            pktLossRate = null;
            return;
        }
        pktLossRate = pktLoss.doubleValue()/pktTotal;
        lastSampleTotalPkt = totalPkt;
        lastSampleLostPkt = samplelostPkt;
    }

    /**
     * 删除路径集
     * @param relayNextHop
     * @return 0 成功删除； 1 删除后路径集集合为空； -1 不存在该路径集或路径集为null
     */
    public int delRelayNextHop(RelayNextHop relayNextHop){
        if(relayNextHop == null){
            return -1;
        }
        if(!relaySets.remove(relayNextHop)){
            return -1;
        }
        if(relaySets.isEmpty()){
            return 1;
        }
        return 0;
    }

    /**
     * 添加路径集
     * @param relayNextHop
     * @return 0成功 ； -1路径集已存在或为null
     */
    public int addRelayNextHop(RelayNextHop relayNextHop){
        if(relayNextHop == null){
            return -1;
        }
        if(!relaySets.add(relayNextHop)){
            return -1;
        }
        return 0;
    }

    public Long getLostPkt(){
        return pktLoss;
    }

    public Long getPktTotal(){return pktTotal;}

    public Double getPktLossRate(){return (pktLossRate == null || pktLossRate.isNaN())? 0:pktLossRate;}

    public Long getTimeStamp(){
        return timeStamp;
    }

    public boolean noStats(){return timeStamp == null;};
}
