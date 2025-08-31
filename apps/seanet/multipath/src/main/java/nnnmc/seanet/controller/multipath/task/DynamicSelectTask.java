package nnnmc.seanet.controller.multipath.task;

import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.RelayNextHop;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import nnnmc.seanet.controller.multipath.service.MultipathFlowRuleService;
import nnnmc.seanet.controller.multipath.service.MultipathNetStatsCollectingService;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * @author fany
 * @since 2024/07/01
 **/
public class DynamicSelectTask implements Runnable {
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());

    private final MultipathFlowRuleService multipathFlowRuleService;
    private final MultipathNetStatsCollectingService multipathNetStatsCollectingService;
    private final MultipathDbService multipathDbService;

    public DynamicSelectTask(MultipathFlowRuleService multipathFlowRuleService,
                             MultipathNetStatsCollectingService netStatsCollectingService,
                             MultipathDbService multipathDbService) {
        this.multipathFlowRuleService = multipathFlowRuleService;
        this.multipathNetStatsCollectingService = netStatsCollectingService;
        this.multipathDbService = multipathDbService;
    }

    @Override
    public void run() {
        double rttStandard = multipathDbService.getRtt() < 0 ? AppConfig.getRttStandard() : multipathDbService.getRtt();
        double lossRateStandard = multipathDbService.getLossRate() < 0 ? (AppConfig.getLossRateStandard() / 100.0) : (multipathDbService.getLossRate() / 100.0);

        List<RelayNextHop> allNextHopList = multipathFlowRuleService.getAllNextHopList();
        Map<DeviceId, Set<RelayNextHop>> deviceRelayNextHop = multipathFlowRuleService.getDeviceRelayNextHop();

        deviceRelayNextHop.forEach((deviceId, relayNextHopList) -> {

            relayNextHopList.forEach(relayNextHop -> {
                long underlayRtt = multipathNetStatsCollectingService.getUnderlayRtt(deviceId, relayNextHop);
                if(underlayRtt < 0){
                    LOGGER.info("no underlay Rtt device {}, relay{}",deviceId,relayNextHop);
                    return;
                }
                double underlayRttLow = underlayRtt - underlayRtt * rttStandard / 100;
                double underlayRttHigh = underlayRtt + underlayRtt * rttStandard / 100;

                RelayNextHop discardRelayNextHop = null;
                List<Ip6Address> discardPath = new ArrayList<>();
                int discardPathIndex = -1;

                boolean pathToDiscard = false;
                boolean noPath = true;
                boolean pathFull = true;
                for(int i = 0 ; i < relayNextHop.getNextHop().size() ; i++){
                    List<Ip6Address> path = relayNextHop.getNextHop().get(i);
                    if(path != null){
                        noPath = false;
                    }else{
                        pathFull = false;
                        discardPathIndex = i;
                    }
                }

                if(!noPath){
                    // 时延
                    List<Long> allRelayRtt = multipathNetStatsCollectingService.getRelayRtt(deviceId, relayNextHop);
                    if(allRelayRtt != null){
                        for (int i = 0; i < allRelayRtt.size(); i++) {
                            Long relayRtt = allRelayRtt.get(i);
                            if (Objects.isNull(relayRtt)) {
                                continue;
                            }
                            if (relayRtt < underlayRttLow || relayRtt > underlayRttHigh) {
                                LOGGER.warn("the path rtt: {} (standard: {}) not up to standard: [{}, {}]",
                                        relayRtt, rttStandard, underlayRttLow, underlayRttHigh);
                                discardRelayNextHop = relayNextHop;
                                discardPath = relayNextHop.getNextHop().get(i);
                                discardPathIndex = i;
                                pathToDiscard = true;
                                break;
                            }
                        }
                    }


                    // 丢包率
                    if (Objects.isNull(discardRelayNextHop)) {
                        List<Double> allRelayPktLoss = multipathNetStatsCollectingService.getRelayPktLoss(deviceId, relayNextHop);
                        if(allRelayPktLoss != null){
                            for (int i = 0; i < allRelayPktLoss.size(); i++) {
                                Double relayPktLoss = allRelayPktLoss.get(i);
                                if (Objects.isNull(relayPktLoss)) {
                                    continue;
                                }
                                if (relayPktLoss < 0 || relayPktLoss > lossRateStandard) {
                                    LOGGER.info("the path loss rate: {} not up to standard: [{}, {}]", relayPktLoss, 0, lossRateStandard);
                                    discardRelayNextHop = relayNextHop;
                                    discardPath = relayNextHop.getNextHop().get(i);
                                    discardPathIndex = i;
                                    pathToDiscard = true;
                                    break;
                                }
                            }
                        }

                    }

                    if (Objects.isNull(discardRelayNextHop) && pathFull) {
                        LOGGER.info("all path up to standard");
                        return;
                    }
                }

                //multipathFlowRuleService.removeDeviceRelayNextHop(deviceId, relayNextHop);
                //删除relaynextHop的淘汰路径 根据修改后relay更新表项
                //TODO 简化数据结构调整
                discardRelayNextHop = relayNextHop;
                Ip6Address srcIp = multipathNetStatsCollectingService.getRelaySrcIp(deviceId,discardRelayNextHop);
                if(pathToDiscard){
                    multipathNetStatsCollectingService.delNetStatsTarget(deviceId,srcIp,discardRelayNextHop);
                    discardRelayNextHop.getNextHop().set(discardPathIndex,null);
                    multipathNetStatsCollectingService.addNetStatsTarget(deviceId,srcIp,discardRelayNextHop);
                    LOGGER.info("APPLY NEW RULL!!! PATH DISCARDED!!!!!!");
                    multipathFlowRuleService.applyFlowRuleForDevice(deviceId,discardRelayNextHop);
                }

                //查找新路径集
                for (RelayNextHop nextHop : allNextHopList) {
                    if (discardRelayNextHop.equals(nextHop) || nextHop.getNextHop().contains(discardPath)) {
                        continue;
                    }
                    if (!isRttUpToStandard(rttStandard, deviceId, nextHop) || !isLossRateUpToStandard(lossRateStandard, deviceId, nextHop)) {
                        continue;
                    }
                    if (discardRelayNextHop.getAuxSeaId().equals(nextHop.getAuxSeaId())
                            && discardRelayNextHop.getmIra() == nextHop.getmIra()
                            && discardRelayNextHop.getEmi() == nextHop.getEmi()
                            && discardRelayNextHop.getExtAddr().equals(nextHop.getExtAddr())) {
                        List<List<Ip6Address>> remainedPaths = discardRelayNextHop.getNextHop();
                        for(List<Ip6Address> path : nextHop.getNextHop()){
                            if(!remainedPaths.contains(path)){
                                //找到路径集后 改为用relaunextHop替换discardRelayNextHop，并根据relaynextHop更新表项
                                srcIp = multipathNetStatsCollectingService.getRelaySrcIp(deviceId,discardRelayNextHop);
                                multipathNetStatsCollectingService.delNetStatsTarget(deviceId,srcIp,discardRelayNextHop);
                                discardRelayNextHop.getNextHop().set(discardPathIndex,path);
                                LOGGER.info("APPLY NEW RULL!!! NEW PATH FOUND!!!!!!");
                                multipathFlowRuleService.applyFlowRuleForDevice(deviceId,discardRelayNextHop);
                                multipathNetStatsCollectingService.addNetStatsTarget(deviceId,srcIp,discardRelayNextHop);
                                break;
                            }
                        }
                    }
                }
            });

        });

    }

    private boolean isLossRateUpToStandard(double lossRateStandard, DeviceId deviceId, RelayNextHop nextHop) {
        List<Double> newRelayPktLoss = multipathNetStatsCollectingService.getRelayPktLoss(deviceId, nextHop);
        if(newRelayPktLoss == null){
            LOGGER.warn("no stats");
            return true;
        }
        for (Double relayPktLoss : newRelayPktLoss) {
            if (Objects.isNull(relayPktLoss)) {
                continue;
            }
            if (relayPktLoss < 0 || relayPktLoss > lossRateStandard) {
                LOGGER.info("the path loss rate: {} not up to standard: [{}, {}]", relayPktLoss, 0, lossRateStandard);
                return false;
            }
        }
        return true;
    }

    private boolean isRttUpToStandard(double rttStandard, DeviceId deviceId, RelayNextHop nextHop) {
        long underlayRtt = multipathNetStatsCollectingService.getUnderlayRtt(deviceId, nextHop);
        if(underlayRtt < 0){//获取不到underlayRtt时认为合格
            return true;
        }
        double underlayRttLow = underlayRtt - underlayRtt * rttStandard / 100;
        double underlayRttHigh = underlayRtt + underlayRtt * rttStandard / 100;
        List<Long> newAllRelayRtt = multipathNetStatsCollectingService.getRelayRtt(deviceId, nextHop);
        if(Objects.isNull(newAllRelayRtt)){
            LOGGER.warn("no stats");
            return true;
        }
        for (Long newRelayRtt : newAllRelayRtt) {
            if (Objects.isNull(newRelayRtt)) {
                continue;
            }
            if (newRelayRtt < underlayRttLow || newRelayRtt > underlayRttHigh) {
                LOGGER.info("the path rtt: {} (standard: {}) not up to standard: [{}, {}]",
                        newRelayRtt, rttStandard, underlayRttLow, underlayRttHigh);
                return false;
            }
        }
        return true;
    }

}
