package nnnmc.seanet.controller.multipath.service;

import com.google.common.base.Strings;
import com.google.common.collect.Sets;
import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.beans.RelayNextHop;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.cache.MultipathCacheService;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import nnnmc.seanet.controller.multipath.seaep.SeaepInfo;
import nnnmc.seanet.controller.multipath.seaep.SeaepService;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.task.TaskPriority;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * <pre>
 *  POF设备多路径表项构造服务实现类
 *  功能：
 *      1、构造并下发pof表，表项，指令块等
 *      2、下发表项指令块等
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/5
 * @since SeaCentralCtl 1.4.0
 **/
public class MultipathFlowRuleService {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultipathFlowRuleService.class);

    private final List<RelayNextHop> allNextHopList = new CopyOnWriteArrayList<>();
    private final Map<DeviceId, Set<RelayNextHop>> deviceIdNextHopMap = new ConcurrentHashMap<>();

    private FlowRuleService flowRuleService;
    private MultipathDbService multipathDbService;
    private MastershipService mastershipService;
    private DeviceService deviceService;
    private MultipathCacheService cacheService;
    private MultipathFlowBuildService buildService;

    private ApplicationAlarmService alarmService;

    private MultipathRelayNodeService multipathRelayNodeService;
    private MultipathConfigService multipathConfigService;
    private SeaepService seaepService;
    private TaskExecuteService taskExecuteService;
    private MultipathMetadataService multipathMetadataService;
    private InterfaceService interfaceService;
    private MultipathNetStatsCollectingService netStatsCollectingService;

    private MultipathFlowRuleService() {
    }

    private static class SingletonHolder {
        private static final MultipathFlowRuleService INSTANCE = new MultipathFlowRuleService();
    }

    public static MultipathFlowRuleService getInstance() {
        return SingletonHolder.INSTANCE;
    }

    public static MultipathFlowRuleService init(FlowRuleService flowRuleService,
                                    MultipathDbService multipathDbService,
                                    MastershipService mastershipService,
                                    MultipathCacheService cacheService,
                                    DeviceService deviceService,
                                    ApplicationAlarmService alarmService,
                                    MultipathRelayNodeService multipathRelayNodeService,
                                    MultipathConfigService multipathConfigService,
                                    InterfaceService interfaceService,
                                    SeaepService seaepService,
                                    TaskExecuteService taskExecuteService,
                                    MultipathMetadataService multipathMetadataService,
                                    MultipathNetStatsCollectingService netStatsCollectingService) {
        MultipathFlowRuleService instance = getInstance();
        instance.flowRuleService = flowRuleService;
        instance.multipathDbService = multipathDbService;
        instance.mastershipService = mastershipService;
        instance.cacheService = cacheService;
        instance.deviceService =deviceService;
        instance.buildService = new MultipathFlowBuildService(interfaceService, multipathRelayNodeService, multipathMetadataService);
        instance.alarmService = alarmService;
        instance.multipathRelayNodeService = multipathRelayNodeService;
        instance.multipathConfigService = multipathConfigService;
        instance.seaepService = seaepService;
        instance.taskExecuteService = taskExecuteService;
        instance.multipathMetadataService = multipathMetadataService;
        instance.interfaceService = interfaceService;
        instance.netStatsCollectingService = netStatsCollectingService;
        return instance;
    }

    /**
     * 向设备下发flowrule
     *
     * @param deviceId    可用的设备
     */
    public void applyFlowRuleForDevice(DeviceId deviceId, RelayNextHop relayNextHop) {
        LOGGER.info("apply flow rule for device {}", deviceId);
        if (!DeviceUtil.isPof(deviceId)) {
            LOGGER.info("multipath apply flow rule, but not pof device or not master node {}", deviceId);
            return;
        }

        List<FlowRule> flowRuleList = new ArrayList<>();
        FlowRule seaIdFlowRule;

        if (multipathDbService.getSrcPeDevice().contains(deviceId.toString())
                || multipathDbService.getDstPeDevice().contains(deviceId.toString())) {
            seaIdFlowRule = buildService.buildMultipathSeaIdFlowRule(deviceId, relayNextHop, true);
        } else {
            seaIdFlowRule = buildService.buildMultipathSeaIdFlowRule(deviceId, relayNextHop, false);
        }

        if (seaIdFlowRule != null) {
            flowRuleList.add(seaIdFlowRule);
            LOGGER.info("multipath apply seaId flow entry");
        }

        cacheService.addFlowEntry2Cache(deviceId, flowRuleList);
        flowRuleService.applyFlowRules(flowRuleList.toArray(new FlowRule[0]));
    }

    public void applyAlgFlowRuleForDevice(DeviceId deviceId) {
        LOGGER.info("apply flow rule for device {}", deviceId);
        if (!DeviceUtil.isPof(deviceId)) {
            LOGGER.info("multipath apply flow rule, but not pof device or not master node {}", deviceId);
            return;
        }

        List<FlowRule> flowRuleList = new ArrayList<>();

        FlowRule alg1FlowRule = buildService.buildMultipathAlg1FlowRule(deviceId);
        if (alg1FlowRule != null) {
            flowRuleList.add(alg1FlowRule);
            LOGGER.info("multipath apply alg1 flow entry");
        }

        List<FlowRule> alg2FlowRule = buildService.buildMultipathAlg2FlowRule(deviceId);
        if (!alg2FlowRule.isEmpty()) {
            flowRuleList.addAll(alg2FlowRule);
            LOGGER.info("multipath apply alg2 flow entry, entrySize={}", alg2FlowRule.size());
        }

        cacheService.addFlowEntry2Cache(deviceId, flowRuleList);
        flowRuleService.applyFlowRules(flowRuleList.toArray(new FlowRule[0]));
    }

    /**
     * 删除设备上的flowrule
     *
     * @param deviceId    设备ID
     */
    public void removeFlowRuleForDevice(DeviceId deviceId) {
        if (!DeviceUtil.isPof(deviceId)) {
            LOGGER.info("multipath remove flow rule, but not pof device or not master node {}", deviceId);
            return;
        }

        // 从缓存获取需要删除的flowrule列表
        List<FlowRule> flowRuleList = cacheService.getFlowEntryCache(deviceId);
        LOGGER.info("multipath remove flow rules, size={}", flowRuleList.size());
        if (CollectionUtils.isNotEmpty(flowRuleList)) {
            flowRuleService.removeFlowRules(flowRuleList.toArray(new FlowRule[0]));
        }
        cacheService.clearFlowEntryCache(deviceId);
    }

    public synchronized void updateRelayNodeInfo(Map<String, String> newRelayDeviceInfo) {
        Map<String, String> oldRelayDeviceInfo = multipathDbService.getAllRelayDevice();
        for (String deviceId : newRelayDeviceInfo.keySet()) {
            oldRelayDeviceInfo.remove(deviceId);
        }
        for (Map.Entry<String, String> entry : oldRelayDeviceInfo.entrySet()) {
            String deviceIdStr = entry.getKey();
            String seaIdStr = entry.getValue();
            unRegisterRelaySeaid(deviceIdStr, seaIdStr);
            multipathDbService.deleteRelayDevice(DeviceId.deviceId(deviceIdStr));
            LOGGER.info("delete config success, deviceId:{}", deviceIdStr);
        }

        for (Device device : deviceService.getAvailableDevices()) {
            String newSeaIdStr = newRelayDeviceInfo.get(device.id().toString());
            String oldSeaIdStr = multipathDbService.getRelayDeviceSeaIdInfo(device.id().toString());

            if (Strings.isNullOrEmpty(newSeaIdStr)) {
                LOGGER.info("config update, but old seaId {} empty now for device {}", oldSeaIdStr, device);
                unRegisterRelaySeaid(device.id().toString(), oldSeaIdStr);
                multipathDbService.deleteRelayDevice(device.id());
                continue;
            }

            if (Strings.isNullOrEmpty(oldSeaIdStr)) {
                multipathDbService.addRelayDevice(device.id().toString(), newSeaIdStr);
                registerRelaySeaid(device.id().toString(), newSeaIdStr);
                LOGGER.info("add config success, deviceId:{}", device.id());
                continue;
            }

            if (!oldSeaIdStr.equals(newSeaIdStr)) {
                Set<String> oldSeaIdSet = Arrays.stream(oldSeaIdStr.split(MultipathConsts.COMMA)).collect(Collectors.toSet());
                Set<String> newSeaIdSet = Arrays.stream(newSeaIdStr.split(MultipathConsts.COMMA)).collect(Collectors.toSet());

                Set<String> removed = new HashSet<>(Sets.difference(oldSeaIdSet, newSeaIdSet));
                if (CollectionUtils.isNotEmpty(removed)) {
                    unRegisterRelaySeaIdSet(device.id().toString(), removed);
                    multipathDbService.deleteRelayDevice(device.id());
                    LOGGER.info("update<remove> seaId config success, deviceId:{}", device.id());
                }

                Set<String> added = new HashSet<>(Sets.difference(newSeaIdSet, oldSeaIdSet));
                if (CollectionUtils.isNotEmpty(added)) {
                    multipathDbService.addRelayDevice(device.id().toString(), newSeaIdStr);
                    registerRelaySeaIdSet(device.id().toString(), added);
                    LOGGER.info("update<add> seaId config success, deviceId:{}", device.id());
                }
            }
        }
    }

    public void unRegisterRelaySeaid(String deviceIdStr, String seaIdStr) {
        if (StringUtils.isEmpty(deviceIdStr) || StringUtils.isEmpty(seaIdStr)) {
            return;
        }
        Set<String> seaIdSet = Arrays.stream(seaIdStr.split(MultipathConsts.COMMA)).collect(Collectors.toSet());
        unRegisterRelaySeaIdSet(deviceIdStr, seaIdSet);
    }

    public void unRegisterRelaySeaIdSet(String deviceIdStr, Set<String> seaIdSet) {
        for (String seaId : seaIdSet) {
            multipathRelayNodeService.unRegisterRelayIp(deviceIdStr, SeaId.valueOf(seaId));
        }
    }

    public void registerRelaySeaid(String deviceIdStr, String seaIdStr) {
        if (StringUtils.isEmpty(deviceIdStr) || StringUtils.isEmpty(seaIdStr)) {
            return;
        }
        Set<String> seaIdSet = Arrays.stream(seaIdStr.split(MultipathConsts.COMMA)).collect(Collectors.toSet());
        registerRelaySeaIdSet(deviceIdStr, seaIdSet);
    }

    public void registerRelaySeaIdSet(String deviceIdStr, Set<String> seaIdSet) {
        for (String seaId : seaIdSet) {
            multipathRelayNodeService.registerRelayIp(deviceIdStr, SeaId.valueOf(seaId));
        }
    }

    public void updateEntryAfterResolve() {
        Map<IpAddress, Map<SeaId, Set<Ip6Address>>> oldResolveSeaidMap = deepCopy(multipathRelayNodeService.getResolveIpSeaidMap());
        Map<String, Set<String>> configSeaIdDeviceId = multipathConfigService.getConfigSeaIdDeviceId();
        Set<String> seaIdSet = configSeaIdDeviceId.keySet();

        int totalTasks = seaIdSet.stream().mapToInt(seaIdStr -> configSeaIdDeviceId.get(seaIdStr).size()).sum();
        CountDownLatch latch = new CountDownLatch(totalTasks);

        LOGGER.info("auxSeaId num is: {}", seaIdSet.size());
        seaIdSet.forEach(seaIdStr -> {
            SeaId auxSeaId = SeaId.valueOf(seaIdStr);
            Set<String> deviceIdSet = configSeaIdDeviceId.get(seaIdStr);

            deviceIdSet.forEach(deviceIdStr -> {
                DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
                Set<SeaepInfo> deviceSeaepInfo = AppConfig.getSeaepLevel(deviceId).getOrDefault(MultipathConsts.DEFAULT_SEAEP_LEVEL, new HashSet<>());

                taskExecuteService.execute(() -> {
                    seaepService.querySeaId(deviceId, auxSeaId, () -> {
                        try {
                            Set<Ip6Address> relayNodes = new HashSet<>(seaepService.getIpsFromCache(deviceId, auxSeaId));
                            LOGGER.info("add relay ip info, seaId is {}, deviceId is {}", auxSeaId.getSeaIdStr(), deviceId);
                            multipathRelayNodeService.setResolveIpSeaIdList(auxSeaId, relayNodes, deviceSeaepInfo);
                        } catch (Exception e) {
                            LOGGER.error("Exception occurred in seaepService querySeaId callback", e);
                        } finally {
                            latch.countDown();
                        }
                    });
                }, TaskPriority.LEVEL_4);
            });
        });

        try {
            if (latch.await(5, TimeUnit.SECONDS)) {
                updateNextHop(oldResolveSeaidMap);
            } else {
                LOGGER.warn("Timeout occurred while waiting for tasks to complete");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.error("Interrupted while waiting for tasks to complete", e);
        }
    }

    private void updateNextHop(Map<IpAddress, Map<SeaId, Set<Ip6Address>>> oldResolveSeaidMap) {
        Map<IpAddress, Map<SeaId, Set<Ip6Address>>> newResolveIpSeaidMap = multipathRelayNodeService.getResolveIpSeaidMap();
        for (IpAddress resolveIp : newResolveIpSeaidMap.keySet()) {
            LOGGER.info("update next hop, seaep ip is: {}", resolveIp.toString());
            Map<SeaId, Set<Ip6Address>> oldSeaIdMap = oldResolveSeaidMap.getOrDefault(resolveIp, Collections.emptyMap());
            Map<SeaId, Set<Ip6Address>> newSeaIdMap = newResolveIpSeaidMap.get(resolveIp);

            for (SeaId auxSeaId : newSeaIdMap.keySet()) {
                Set<Ip6Address> oldRelayNodeIp = oldSeaIdMap.getOrDefault(auxSeaId, Collections.emptySet());
                Set<Ip6Address> newRelayNodeIp = newSeaIdMap.get(auxSeaId);

                if (new HashSet<>(oldRelayNodeIp).equals(new HashSet<>(newRelayNodeIp))) {
                    continue;
                }

                synchronized (this) {
                    allNextHopList.removeIf(relayNextHop -> relayNextHop.getAuxSeaId().equals(auxSeaId));
                    calcAllNextHop(auxSeaId);
                    multipathMetadataService.updateGlobalMetaData(oldRelayNodeIp, newRelayNodeIp);
                }

                LOGGER.info("RelayNode ip has changed, seaId is {}", auxSeaId.getSeaIdStr());
                updateAuxSeaIdEntry(auxSeaId, 1, 1);
                updateAuxSeaIdEntry(auxSeaId, 1, 2);
                updateAuxSeaIdEntry(auxSeaId, 2, 1);
                updateAuxSeaIdEntry(auxSeaId, 2, 2);

                allNextHopList.stream().filter(relayNextHop -> relayNextHop.getAuxSeaId().equals(auxSeaId))
                        .forEach(relayNextHop -> LOGGER.info(relayNextHop.toString()));
            }
        }
    }

    private void updateAuxSeaIdEntry(SeaId auxSeaId, int mIra, int emi) {
        deviceIdNextHopMap.forEach((deviceId, relayNextHopList) -> {
            Set<RelayNextHop> oldUsedRelayNextHop = relayNextHopList.stream()
                    .filter(relayNextHop -> relayNextHop.getAuxSeaId().equals(auxSeaId))
                    .filter(relayNextHop -> relayNextHop.getmIra() == mIra)
                    .filter(relayNextHop -> relayNextHop.getEmi() == emi)
                    .collect(Collectors.toSet());
            relayNextHopList.removeAll(oldUsedRelayNextHop);

            oldUsedRelayNextHop.forEach(rnh -> {
                Ip6Address srcPeIp = netStatsCollectingService.getRelaySrcIp(deviceId, rnh);
                netStatsCollectingService.delNetStatsTarget(deviceId, rnh);
                removeDeviceRelayNextHop(deviceId, rnh);

                Optional<RelayNextHop> newRelayNextHop = allNextHopList.stream()
                        .filter(allRnh -> allRnh.equalsNoNextHop(rnh))
                        .findAny();
                newRelayNextHop.ifPresent(relayNextHopList::add);
                newRelayNextHop.ifPresent(this::updateMultipathFlowRule);
                newRelayNextHop.ifPresent(newRnh -> netStatsCollectingService.addNetStatsTarget(deviceId, srcPeIp, newRnh));
            });
        });
    }

    private Map<IpAddress, Map<SeaId, Set<Ip6Address>>> deepCopy(Map<IpAddress, Map<SeaId, Set<Ip6Address>>> original) {
        synchronized (original) {
            Map<IpAddress, Map<SeaId, Set<Ip6Address>>> copy = new ConcurrentHashMap<>();

            for (Map.Entry<IpAddress, Map<SeaId, Set<Ip6Address>>> entry : original.entrySet()) {
                IpAddress ipAddress = entry.getKey();
                Map<SeaId, Set<Ip6Address>> innerMap = entry.getValue();

                Map<SeaId, Set<Ip6Address>> innerMapCopy = new ConcurrentHashMap<>();
                for (Map.Entry<SeaId, Set<Ip6Address>> innerEntry : innerMap.entrySet()) {
                    SeaId seaId = innerEntry.getKey();
                    Set<Ip6Address> ip6Addresses = innerEntry.getValue();

                    Set<Ip6Address> ip6AddressesCopy = new HashSet<>(ip6Addresses);
                    innerMapCopy.put(seaId, ip6AddressesCopy);
                }

                copy.put(ipAddress, innerMapCopy);
            }

            return copy;
        }
    }

    public void calcAllNextHop(SeaId auxSeaId) {
        Map<IpAddress, Map<SeaId, Set<Ip6Address>>> resolveIpSeaidMap = multipathRelayNodeService.getResolveIpSeaidMap();

        Optional<IpAddress> middleResolveIp = resolveIpSeaidMap.keySet().stream().filter(multipathDbService::isMiddleSeaep).findFirst();
        if (middleResolveIp.isPresent()) {
            Set<Ip6Address> middleRelayNodeIp = multipathRelayNodeService.getRelayNodeIpList(middleResolveIp.get(), auxSeaId);
            LOGGER.info("calc mira=1 next hop");
            calcMira1AllNextHop(auxSeaId, middleRelayNodeIp, 1);
            calcMira1AllNextHop(auxSeaId, middleRelayNodeIp, 2);
        }

        Optional<IpAddress> sourceResolveIp = resolveIpSeaidMap.keySet().stream().filter(multipathDbService::isSourceSeaep).findFirst();
        Optional<IpAddress> dstResolveIp = resolveIpSeaidMap.keySet().stream().filter(multipathDbService::isDstSeaep).findFirst();
        if (sourceResolveIp.isPresent() && dstResolveIp.isPresent()) {
            Set<Ip6Address> sourceRelayNodeIp = multipathRelayNodeService.getRelayNodeIpList(sourceResolveIp.get(), auxSeaId);
            Set<Ip6Address> dstRelayNodeIp = multipathRelayNodeService.getRelayNodeIpList(dstResolveIp.get(), auxSeaId);
            if (sourceRelayNodeIp.isEmpty() || dstRelayNodeIp.isEmpty()) {
                LOGGER.warn("source relayNode ip or dst relayNode ip is empty");
                return;
            }
            LOGGER.info("calc mira=2 next hop");
            Set<String> srcPeDeviceSet = multipathDbService.getSrcPeDevice();
            Set<String> dstPeDeviceSet = multipathDbService.getDstPeDevice();

            calcMira2AllNextHop(auxSeaId, sourceRelayNodeIp, dstRelayNodeIp, 1, dstPeDeviceSet);
            calcMira2AllNextHop(auxSeaId, sourceRelayNodeIp, dstRelayNodeIp, 2, dstPeDeviceSet);

            calcMira2AllNextHop(auxSeaId, dstRelayNodeIp, sourceRelayNodeIp, 1, srcPeDeviceSet);
            calcMira2AllNextHop(auxSeaId, dstRelayNodeIp, sourceRelayNodeIp, 2, srcPeDeviceSet);
        }
    }

    private void calcMira1AllNextHop(SeaId auxSeaId, Set<Ip6Address> relayNodeIp, int emi) {
        int nextHopNum = emi == 1 ? 2 : 4;
        Set<String> srcPeDeviceSet = multipathDbService.getSrcPeDevice();
        Set<String> dstPeDeviceSet = multipathDbService.getDstPeDevice();

        if (relayNodeIp.size() == 1) {
            Ip6Address singleIp = relayNodeIp.iterator().next();
            List<List<Ip6Address>> nextHop = Collections.singletonList(Collections.singletonList(singleIp));
            setRelayNextHop(srcPeDeviceSet, auxSeaId, 1, emi, nextHop);
            setRelayNextHop(dstPeDeviceSet, auxSeaId, 1, emi, nextHop);
        } else {
            List<List<Ip6Address>> nextHops;
            if (relayNodeIp.size() < nextHopNum) {
                nextHops = Collections.singletonList(new ArrayList<>(relayNodeIp));
            } else {
                nextHops = generateMira1AllNextHops(new ArrayList<>(relayNodeIp), nextHopNum);
            }

            nextHops.forEach(nextHop -> {
                List<List<Ip6Address>> nextHopList = nextHop.stream().map(Collections::singletonList).collect(Collectors.toList());
                setRelayNextHop(srcPeDeviceSet, auxSeaId, 1, emi, nextHopList);
                setRelayNextHop(dstPeDeviceSet, auxSeaId, 1, emi, nextHopList);
            });
        }
    }

    private void setRelayNextHop(Set<String> extAddrDeviceSet, SeaId auxSeaId, int mIra, int emi, List<List<Ip6Address>> nextHop) {
        extAddrDeviceSet.forEach(deviceStr -> {
            Set<Interface> deviceIp = getDeviceIp(DeviceId.deviceId(deviceStr));
            if (CollectionUtils.isEmpty(deviceIp)) {
                LOGGER.info("extAddr device {} interface num is 0, dont calc next hop", deviceStr);
            }
            deviceIp.forEach(inter -> {
                List<InterfaceIpAddress> ipAddresses = inter.ipAddressesList();
                ipAddresses.forEach(ipaddr -> {
                    Ip6Address ip6Address = ipaddr.ipAddress().getIp6Address();
                    if (!Objects.isNull(ip6Address) && !ip6Address.isZero()) {
                        RelayNextHop relayNextHop = new RelayNextHop(ip6Address, auxSeaId, mIra, emi, nextHop);
                        allNextHopList.add(relayNextHop);
                    }
                });
            });
        });
    }

    private Set<Interface> getDeviceIp(DeviceId deviceId) {
        return interfaceService.getInterfacesByDeviceId(deviceId);
    }

    private List<List<Ip6Address>> generateMira1AllNextHops(List<Ip6Address> ipList, int nextHopNum) {
        List<List<Ip6Address>> nextHops = new ArrayList<>();
        generateMira1AllNextHopsHelper(ipList, nextHopNum, 0, new ArrayList<>(), nextHops);
        return nextHops;
    }

    private void generateMira1AllNextHopsHelper(List<Ip6Address> ipList, int nextHopNum, int start, List<Ip6Address> current, List<List<Ip6Address>> nextHops) {
        if (current.size() == nextHopNum) {
            nextHops.add(new ArrayList<>(current));
            return;
        }
        for (int i = start; i < ipList.size(); i++) {
            current.add(ipList.get(i));
            generateMira1AllNextHopsHelper(ipList, nextHopNum, i + 1, current, nextHops);
            current.remove(current.size() - 1);
        }
    }

    private void calcMira2AllNextHop(SeaId auxSeaId, Set<Ip6Address> sourceRelayNodeIp, Set<Ip6Address> dstRelayNodeIp, int emi, Set<String> extAddrDeviceSet) {
        int nextHopNum = emi == 1 ? 2 : 4;
        List<Ip6Address> sourceIpList = new ArrayList<>(sourceRelayNodeIp);
        List<Ip6Address> dstIpList = new ArrayList<>(dstRelayNodeIp);

        Set<Set<List<Ip6Address>>> uniqueNextHops = new HashSet<>();

        // Generate all combinations
        List<List<Ip6Address>> sourceCombinations = generateMira2AllNextHops(sourceIpList, nextHopNum);
        List<List<Ip6Address>> dstCombinations = generateMira2AllNextHops(dstIpList, nextHopNum);

        // Create RelayNextHop for each combination
        for (List<Ip6Address> srcCombo : sourceCombinations) {
            for (List<Ip6Address> dstCombo : dstCombinations) {
                List<List<Ip6Address>> nextHop = new ArrayList<>();
                for (int i = 0; i < nextHopNum; i++) {
                    List<Ip6Address> innerNextHop = new ArrayList<>(2);
                    if (i < srcCombo.size() && i < dstCombo.size()) {
                        innerNextHop.add(srcCombo.get(i));
                        innerNextHop.add(dstCombo.get(i));
                    }
                    if (!innerNextHop.isEmpty()) {
                        nextHop.add(innerNextHop);
                    }
                }
                if (uniqueNextHops.add(new HashSet<>(nextHop))) {
                    setRelayNextHop(extAddrDeviceSet, auxSeaId, 2, emi, nextHop);
                }
            }
        }
    }

    private List<List<Ip6Address>> generateMira2AllNextHops(List<Ip6Address> ipList, int nextHopNum) {
        List<List<Ip6Address>> combinations = new ArrayList<>();
        generateMira2AllNextHopsHelper(ipList, new ArrayList<>(), combinations, nextHopNum);
        return combinations;
    }

    private void generateMira2AllNextHopsHelper(List<Ip6Address> ipList, List<Ip6Address> currentCombo, List<List<Ip6Address>> combinations, int nextHopNum) {
        if (currentCombo.size() == nextHopNum || currentCombo.size() == ipList.size()) {
            combinations.add(new ArrayList<>(currentCombo));
            return;
        }

        for (Ip6Address ip : ipList) {
            if (!currentCombo.contains(ip)) {
                currentCombo.add(ip);
                generateMira2AllNextHopsHelper(ipList, currentCombo, combinations, nextHopNum);
                currentCombo.remove(currentCombo.size() - 1);
            }
        }
    }

    public List<RelayNextHop> getAllNextHopList() {
        return allNextHopList;
    }

    public void initALGFlowRule() {
        for (Device device : deviceService.getAvailableDevices()) {
            if (DeviceUtil.isPof(device.id()) && device.isTableReady()) {
                LOGGER.info("multipath init alg flow rule, device is: {}", device.id());
                applyAlgFlowRuleForDevice(device.id());
            }
        }
    }

    public void updateMultipathFlowRule(RelayNextHop relayNextHop) {
        for (Device device : deviceService.getAvailableDevices()) {
            if(device.isTableReady()) {
                // removeFlowRuleForDevice(device.id());
                applyFlowRuleForDevice(device.id(), relayNextHop);
            }
        }
    }

    public void updateMultipathFlowRule(DeviceId deviceId, RelayNextHop relayNextHop) {
        Device device = deviceService.getDevice(deviceId);
        if(device.isTableReady()) {
            applyFlowRuleForDevice(deviceId, relayNextHop);
        }
    }

    public List<RelayNextHop> getDeviceUsedRelayNextHopList(DeviceId deviceId) {
        return new ArrayList<>(deviceIdNextHopMap.getOrDefault(deviceId, Collections.emptySet()));
    }

    public Map<DeviceId, Set<RelayNextHop>> getDeviceRelayNextHop() {
        return deviceIdNextHopMap;
    }

    public void addDeviceRelayNextHop(DeviceId deviceId, RelayNextHop relayNextHop) {
        deviceIdNextHopMap.computeIfAbsent(deviceId, k -> new HashSet<>()).add(relayNextHop);
    }

    public void removeDeviceRelayNextHop(DeviceId deviceId, RelayNextHop relayNextHop) {
        deviceIdNextHopMap.computeIfPresent(deviceId, (id, nextHopList) -> {
            nextHopList.removeIf(nextHop -> nextHop.equals(relayNextHop));
            return nextHopList.isEmpty() ? null : nextHopList;
        });
    }

}
