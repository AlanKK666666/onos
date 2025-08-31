package nnnmc.seanet.controller.multipath.cache;

import nnnmc.seanet.controller.multipath.Packet.NetStatDetectionMessage;
import nnnmc.seanet.controller.multipath.beans.PathRtt;
import nnnmc.seanet.controller.multipath.beans.PktLossStats;
import nnnmc.seanet.controller.multipath.beans.RelayNextHop;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.service.MultipathNetStatsCollectingService;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * <pre>
 * 存储和管理收集到的网络状态
 * <pre/>
 *
 * @author xiewei
 * @date 2024/6/28
 * @since SeaCentralCtl 1.4.0
 **/
public class MultipathNetStatsCache {
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    MultipathNetStatsCollectingService netStatsCollectingService;
    private HashMap<DeviceId, HashMap<RelayNextHop,List<PathRtt>>> pathRttMap = new HashMap<>();
    private HashMap<Ip6Address, HashMap<Ip6Address, PktLossStats>> pktLossRateMap = new HashMap<>();

    public MultipathNetStatsCache(){};
    public MultipathNetStatsCache(MultipathNetStatsCollectingService netStatsCollectingService){
        this.netStatsCollectingService = netStatsCollectingService;
    };


    /**
     * 更新丢包率，获取不到丢包率信息时报错
     * @param srcIp
     * @param dstIp
     * @param samplePktLoss
     * @return
     */
    public boolean updatePktLoss(Ip6Address srcIp, Ip6Address dstIp, long samplePktTotal, long samplePktLoss, long timeStamp){
        LOGGER.info("updatePktLoss ");
        PktLossStats stats = pktLossRateMap.getOrDefault(srcIp,new HashMap<>()).get(dstIp);
        if(stats == null){
            LOGGER.error("no lossRate cache for srcIP {} and dstIP {}", srcIp,dstIp);
            return false;
        }
        int expireTime = 2* AppConfig.getDetectionInterval();
        if(stats.noStats() || timeStamp - stats.getTimeStamp() > expireTime){
            stats.updateLossPkt(samplePktTotal,samplePktLoss, timeStamp, true);
        }else {
            stats.updateLossPkt(samplePktTotal,samplePktLoss, timeStamp, false);
        }
        return true;
    }

//    public boolean updateRtt(DeviceId deviceId, RelayNextHop relayNextHop, List<Ip6Address> path, long rtt, long timeStamp){
//        HashMap<RelayNextHop, List<PathRtt>> pathSets = pathRttMap.get(deviceId);
//        if(pathSets == null){
//            LOGGER.error("no rtt cache for device {},", deviceId);
//            return false;
//        }
//        List<PathRtt> pathsRtt = pathSets.get(relayNextHop);
//        if(pathsRtt == null){
//            LOGGER.error("no rtt cache for device {}, relay {} ", deviceId, relayNextHop);
//            return false;
//        }
//        int index = relayNextHop.getNextHop().indexOf(path);
//        if(index < 0){
//            LOGGER.error("no rtt cache for path {},device {}, relay {}",path.toString(), deviceId, relayNextHop);
//            return false;
//        }
//        pathsRtt.set(index,new PathRtt(rtt,timeStamp));
//        return true;
//    }
    public boolean updateRtt(DeviceId deviceId, Ip6Address extAddr, SeaId auxSeaId, int mIra, int emi, List<Ip6Address> path, long rtt, long timeStamp){
        HashMap<RelayNextHop, List<PathRtt>> pathSets = pathRttMap.get(deviceId);
        if(pathSets == null){
            LOGGER.error("no rtt cache for device {},", deviceId);
            return false;
        }
        if(path.isEmpty()){
            updateRtt4UnderlayPath(pathSets,deviceId,extAddr,auxSeaId,path,rtt,timeStamp);
        }else{
            updateRtt4RelayPath(pathSets,deviceId,extAddr,auxSeaId,mIra,emi,path,rtt,timeStamp);
        }
        return true;
    }

    private void updateRtt4UnderlayPath(HashMap<RelayNextHop, List<PathRtt>> pathSets, DeviceId deviceId, Ip6Address extAddr, SeaId auxSeaId, List<Ip6Address> path, long rtt, long timeStamp){
        pathSets.keySet().stream()
                .filter(rnh -> rnh.getExtAddr().equals(extAddr) && rnh.getAuxSeaId().equals(auxSeaId))
                .forEach(relayNextHop -> {
                    List<PathRtt> pathsRtt = pathSets.get(relayNextHop);
                    if(pathsRtt == null){
                        LOGGER.error("no rtt cache for device {}, relay {} ", deviceId, relayNextHop);
                        return ;
                    }
                    int index = relayNextHop.getNextHop().size();

                    if(index < 0){
                        LOGGER.error("no rtt cache for path {},device {}, relay {}",path.toString(), deviceId, relayNextHop);
                        return ;
                    }
                    if(index >= pathsRtt.size()){
                        //可能relay中路径变化,取当前路径数和index中的最大值作为新rtt列表最大索引
                        int newRttListSize = Math.max(index,relayNextHop.getNextHop().size())+1;
                        int newElementNum = Math.abs(newRttListSize - pathsRtt.size());
                        for(int i = 0 ; i< newElementNum; i++){
                            pathsRtt.add(null);
                        }
                    }
                    pathsRtt.set(index,new PathRtt(rtt,timeStamp));
                    LOGGER.info("device {} path {} rtt set to {} relay {}",deviceId,index,rtt,relayNextHop);
                });
    }

    private void updateRtt4RelayPath(HashMap<RelayNextHop, List<PathRtt>> pathSets, DeviceId deviceId, Ip6Address extAddr, SeaId auxSeaId, int mIra, int emi, List<Ip6Address> path, long rtt, long timeStamp){
        Optional<RelayNextHop> relayNextHopOptional = pathSets.keySet().stream()
                .filter(rnh -> rnh.getExtAddr().equals(extAddr) && rnh.getAuxSeaId().equals(auxSeaId) && rnh.getmIra() == mIra && rnh.getEmi() == emi)
                .findFirst();
        if(!relayNextHopOptional.isPresent()){
            LOGGER.error("no rtt cache for device {}, extAddr {}, AuxSeaId{}, MIrA {}, Emi{}", deviceId, extAddr,auxSeaId,mIra, emi);
            return ;
        }
        RelayNextHop relayNextHop = relayNextHopOptional.get();

        List<PathRtt> pathsRtt = pathSets.get(relayNextHop);
        if(pathsRtt == null){
            LOGGER.error("no rtt cache for device {}, relay {} ", deviceId, relayNextHop);
            return ;
        }
        int index = relayNextHop.getNextHop().indexOf(path);

        if(index < 0){
            LOGGER.error("no rtt cache for path {},device {}, relay {}",path.toString(), deviceId, relayNextHop);
            return ;
        }
        if(index >= pathsRtt.size()){
            //可能relay中路径变化,取当前路径数和index中的最大值作为新rtt列表最大索引
            int newRttListSize = Math.max(index,relayNextHop.getNextHop().size())+1;
            int newElementNum = Math.abs(newRttListSize - pathsRtt.size());
            for(int i = 0 ; i< newElementNum; i++){
                pathsRtt.add(null);
            }
        }
        pathsRtt.set(index,new PathRtt(rtt,timeStamp));
        LOGGER.info("device {} path {} rtt set to {} relay {}",deviceId,index,rtt,relayNextHop);
    }

    public synchronized boolean addNetStatsTarget(DeviceId deviceId, Ip6Address srcPeIp, RelayNextHop relayNextHop){
        if(addPathRttMap(deviceId,relayNextHop) && addPktLossRateMap(srcPeIp,relayNextHop)){
            return true;
        }
        return false;
    }

    public boolean delNetStatsTarget(DeviceId deviceId, Ip6Address srcPeIp, RelayNextHop relayNextHop){
        if(delPathRttMap(deviceId,relayNextHop) && delPktLossRateMap(srcPeIp,relayNextHop)){
            return true;
        }
        return false;
    }

    public boolean addPathRttMap(DeviceId deviceId, RelayNextHop relayNextHop){
        if(!pathRttMap.containsKey(deviceId)){
            pathRttMap.put(deviceId,new HashMap<>());
        }
        HashMap<RelayNextHop, List<PathRtt>> devicePaths = pathRttMap.get(deviceId);
        if(devicePaths.isEmpty() || !devicePaths.containsKey(relayNextHop)){
            List<PathRtt> pathsRtt = new ArrayList<>();
            //初始化各路径rtt，防止用set方法时报错
            for(int i =0; i<relayNextHop.getNextHop().size()+1; i++){
                pathsRtt.add(null);
            }
            devicePaths.put(relayNextHop,pathsRtt);
            return true;
        }else{
            LOGGER.error("device have dupilicate pathSet! device: {} ; relayNextHop: {}",deviceId,relayNextHop);
            return false;
        }
    }

    public boolean addPktLossRateMap(Ip6Address srcPeIp, RelayNextHop relayNextHop){
        List<List<Ip6Address>> paths = relayNextHop.getNextHop();
        if(paths == null){
            LOGGER.error("nextHop is null! relayNextHop: {}",relayNextHop);
            return false;
        }
        for(List<Ip6Address> path : paths){
            if(path == null){
                continue;
            }
            Ip6Address srcIp = srcPeIp;
            for (Ip6Address ip : path){
                pktLossRateMap.putIfAbsent(srcIp,new HashMap<>());
                HashMap<Ip6Address, PktLossStats> stats4SrcIp = pktLossRateMap.get(srcIp);
                PktLossStats pktLossStats = stats4SrcIp.get(ip);
                if(pktLossStats == null){
                    stats4SrcIp.put(ip,new PktLossStats(relayNextHop,srcIp,ip));
                }else{
                    pktLossStats.addRelayNextHop(relayNextHop);
                }
                srcIp = ip;
            }
            pktLossRateMap.putIfAbsent(srcIp,new HashMap<>());
            HashMap<Ip6Address, PktLossStats> stats4SrcIp = pktLossRateMap.get(srcIp);
            PktLossStats pktLossStats = stats4SrcIp.get(relayNextHop.getExtAddr());
            if(pktLossStats == null){
                stats4SrcIp.put(relayNextHop.getExtAddr(),new PktLossStats(relayNextHop,srcIp,relayNextHop.getExtAddr()));
            }else{
                pktLossStats.addRelayNextHop(relayNextHop);
            }
        }
        return true;
    }

    public boolean delPathRttMap(DeviceId deviceId, RelayNextHop relayNextHop){
        if(!pathRttMap.containsKey(deviceId)){
            return true;
        }
        HashMap<RelayNextHop, List<PathRtt>> devicePaths = pathRttMap.get(deviceId);
        if(devicePaths.isEmpty() || !devicePaths.containsKey(relayNextHop)){
            return true;
        }else{
            devicePaths.remove(relayNextHop);
            return true;
        }
    }
    public boolean delPktLossRateMap(Ip6Address srcPeIp,  RelayNextHop relayNextHop){
        List<List<Ip6Address>> paths = relayNextHop.getNextHop();
        if(paths == null){
            LOGGER.error("nextHop is null! relayNextHop: {}",relayNextHop);
            return false;
        }
        for(List<Ip6Address> path : paths){
            if(path == null){
                continue;
            }
            Ip6Address srcIp = srcPeIp;
            for (Ip6Address ip : path){
                HashMap<Ip6Address, PktLossStats> pktLossInfos = pktLossRateMap.get(srcIp);
                if(pktLossInfos == null || pktLossInfos.isEmpty()){
                    pktLossRateMap.remove(srcIp);
                    srcIp = ip;
                    continue;
                }
                pktLossInfos.remove(ip);
                if(pktLossInfos.isEmpty()){
                    pktLossRateMap.remove(srcIp);
                    srcIp = ip;
                }
            }
            HashMap<Ip6Address, PktLossStats> pktLossInfos = pktLossRateMap.get(srcIp);
            if(pktLossInfos == null || pktLossInfos.isEmpty()){
                pktLossRateMap.remove(srcIp);
                return true;
            }
            pktLossInfos.remove(relayNextHop.getExtAddr());
            if(pktLossInfos.isEmpty()){
                pktLossRateMap.remove(srcIp);
            }
        }
        return true;
    }

    /**
     * 获取rtt
     * @param deviceId
     * @param relayNextHop
     * @return 没有收集到数据返回空列表；没有收集任务时返回null
     */
    public List<PathRtt> getPathRtt(DeviceId deviceId,RelayNextHop relayNextHop){
        HashMap<RelayNextHop, List<PathRtt>> deviceRtts = pathRttMap.get(deviceId);
        if(deviceRtts == null){
            LOGGER.error("isn't collecting stats for device {}",deviceId);
            return null;
        }
        List<PathRtt> result = deviceRtts.get(relayNextHop);
        if(result == null){
            LOGGER.error("isn't collecting stats for device {}, relay {}",deviceId, relayNextHop);
        }
        return result;
    }

    public PktLossStats getPktLossStat(Ip6Address srcIp, Ip6Address dstIp){
        HashMap<Ip6Address, PktLossStats> pktlossInfo = pktLossRateMap.get(srcIp);
        if(pktlossInfo == null){
            return null;
        }
        return pktlossInfo.get(dstIp);
    }

    /**
     * 获取每条路径的周期内最大丢包率
     * @param srcPeIp
     * @param relayNextHop
     * @return 丢包数list，下标与relaynexthop中的路径一一对应，当没有在收集数据时为null，没收集到数据时丢包率记为0
     */
    public List<Double> getPathsMaxPktLossRate(Ip6Address srcPeIp, RelayNextHop relayNextHop){
        List<Double> result = new ArrayList<>();
        List<List<Ip6Address>> paths = relayNextHop.getNextHop();
        for(List<Ip6Address> path : paths){
            if(path == null){
                result.add(null);
                continue;
            }
            Double maxPktLoss = Double.valueOf(0);
            Ip6Address srcIp = srcPeIp;
            for(Ip6Address ip : path){
                HashMap<Ip6Address, PktLossStats> stats4Srcip = pktLossRateMap.get(srcIp);
                if(stats4Srcip == null){
                    LOGGER.error("isn't collecting pktloss stats for srcip {}, dstIp {}, relay {}", srcIp, ip, relayNextHop);
                    maxPktLoss = null;
                    break;
                }
                PktLossStats pktLossStats = stats4Srcip.get(ip);
                if(pktLossStats == null){
                    LOGGER.error("isn't collecting pktloss stats for srcip {}, dstIp {}, relay {}", srcIp, ip, relayNextHop);
                    maxPktLoss = null;
                    break;
                }
                Double lostPkt = pktLossStats.getPktLossRate();
                //未收集到丢包率作为0
                if(lostPkt == null){
                    lostPkt = 0D;
                }
                maxPktLoss = Math.max(maxPktLoss,lostPkt);
                srcIp = ip;
            }
            result.add(maxPktLoss);
        }
        return result;
    }

    public Map<DeviceId,Set<RelayNextHop>> getRttCollectiongPaths(){
        Map<DeviceId,Set<RelayNextHop>> result = new HashMap<>();
        for(DeviceId deviceId : pathRttMap.keySet()){
            result.put(deviceId, getRttCollectingPaths4Device(deviceId));
        }
        return result;
    }
    public Set<RelayNextHop> getRttCollectingPaths4Device(DeviceId deviceId){
        HashMap<RelayNextHop, List<PathRtt>> pathSets = pathRttMap.get(deviceId);
        if(pathSets != null){
            return pathSets.keySet();
        }
        return new HashSet<>();
    }

}
