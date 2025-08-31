package nnnmc.seanet.controller.multipath.service;

import com.google.common.collect.Sets;
import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import nnnmc.seanet.controller.multipath.seaep.SeaepService;
import nnnmc.seanet.controller.multipath.task.DynamicSelectTask;
import nnnmc.seanet.controller.multipath.task.QueryRelayNodeTask;
import nnnmc.seanet.controller.multipath.task.SeaepFailedMsgTask;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @author fany
 * @since 2024/05/28
 **/
public class MultipathService {
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());

    private MultipathDbService multipathDbService;
    private MultipathFlowRuleService multipathFlowRuleService;
    private SeaepService seaepService;
    private TaskExecuteService taskExecuteService;
    private InterfaceService interfaceService;
    private MultipathNetStatsCollectingService multipathNetStatsCollectingService;

    private TimerTask seaepFailedMsgTimerTask;
    private TimerTask queryRelayNodeTimerTask;
    private TimerTask dynamicSelectTimerTask;

    private MultipathService() {
    }

    private static class SingletonHolder {
        private static final MultipathService INSTANCE = new MultipathService();
    }

    public static MultipathService getInstance() {
        return SingletonHolder.INSTANCE;
    }

    public static MultipathService init(MultipathDbService multipathDbService,
                                        MultipathFlowRuleService multipathFlowRuleService,
                                        SeaepService seaepService,
                                        TaskExecuteService taskExecuteService,
                                        InterfaceService interfaceService,
                                        MultipathNetStatsCollectingService netStatsCollectingService) {
        MultipathService instance = getInstance();
        instance.multipathDbService = multipathDbService;
        instance.multipathFlowRuleService = multipathFlowRuleService;
        instance.seaepService = seaepService;
        instance.taskExecuteService = taskExecuteService;
        instance.interfaceService = interfaceService;
        instance.multipathNetStatsCollectingService = netStatsCollectingService;
        return instance;
    }

    public boolean addRelayDevice(DeviceId deviceId, String seaIdStr) {
        String existDeviceSeaId = multipathDbService.getRelayDeviceSeaIdInfo(deviceId.toString());
        if (!seaIdStr.trim().equals(existDeviceSeaId)) {
            LOGGER.info("exist seaId: {}, new seaId: {} are diffrent. remove old, add new entry", existDeviceSeaId, seaIdStr);

            Set<String> oldSeaIdSet = Arrays.stream(existDeviceSeaId.split(MultipathConsts.COMMA)).collect(Collectors.toSet());
            Set<String> newSeaIdSet = Arrays.stream(seaIdStr.split(MultipathConsts.COMMA)).collect(Collectors.toSet());

            Set<String> removed = new HashSet<>(Sets.difference(oldSeaIdSet, newSeaIdSet));
            if (CollectionUtils.isNotEmpty(removed)) {
                multipathFlowRuleService.unRegisterRelaySeaIdSet(deviceId.toString(), removed);
                multipathDbService.deleteRelayDevice(deviceId);
                LOGGER.info("update<remove> seaId config success, deviceId:{}", deviceId);
            }

            Set<String> added = new HashSet<>(Sets.difference(newSeaIdSet, oldSeaIdSet));
            if (CollectionUtils.isNotEmpty(added)) {
                multipathDbService.addRelayDevice(deviceId.toString(), seaIdStr);
                multipathFlowRuleService.registerRelaySeaIdSet(deviceId.toString(), added);
                LOGGER.info("update<add> seaId config success, deviceId:{}", deviceId);
            }

            multipathFlowRuleService.updateEntryAfterResolve();
        }
        return true;
    }

    public Map<String, String> getAllRelayDevice() {
        return multipathDbService.getAllRelayDevice();
    }

    public void createTimerTask() {
        queryRelayNodeTimerTask = taskExecuteService.scheduleAtFixedRate(new QueryRelayNodeTask(multipathFlowRuleService),
                1000, AppConfig.getQueryRelayNodeInterval(), TimeUnit.MILLISECONDS);
        seaepFailedMsgTimerTask = taskExecuteService.scheduleAtFixedRate(new SeaepFailedMsgTask(seaepService),
                1000, AppConfig.getSeaepFailedMsgRetryInterval(), TimeUnit.MILLISECONDS);
        dynamicSelectTimerTask = taskExecuteService.scheduleAtFixedRate(new DynamicSelectTask(multipathFlowRuleService, multipathNetStatsCollectingService, multipathDbService),
                0, AppConfig.getDynamicSelectInterval(), TimeUnit.MILLISECONDS);

    }

    public void updateDynamicSelectTimerTask() {
        LOGGER.info("update dynamic select task");
        if (Objects.nonNull(dynamicSelectTimerTask)) {
            boolean canceled = dynamicSelectTimerTask.cancel();
            LOGGER.debug("dynamic select task canceled: {}", canceled);
            dynamicSelectTimerTask = taskExecuteService.scheduleAtFixedRate(new DynamicSelectTask(multipathFlowRuleService, multipathNetStatsCollectingService, multipathDbService),
                    0, AppConfig.getDynamicSelectInterval(), TimeUnit.MILLISECONDS);
        }
    }

    public void cancelTimerTask() {
        if (Objects.nonNull(queryRelayNodeTimerTask)) {
            boolean canceled = queryRelayNodeTimerTask.cancel();
            LOGGER.info("query relay node task canceled: {}", canceled);
        }

        if (Objects.nonNull(seaepFailedMsgTimerTask)) {
            boolean canceled = seaepFailedMsgTimerTask.cancel();
            LOGGER.info("seaep failed msg task canceled: {}", canceled);
        }
        if (Objects.nonNull(dynamicSelectTimerTask)) {
            boolean canceled = dynamicSelectTimerTask.cancel();
            LOGGER.info("dynamic select task canceled: {}", canceled);
        }
    }

    public boolean isLocalIp(DeviceId deviceId, IpAddress dstIp) {
        return interfaceService.getInterfacesByDeviceId(deviceId).stream()
                .map(Interface::ipAddressesList)
                .filter(CollectionUtils::isNotEmpty)
                .flatMap(Collection::stream)
                .anyMatch(intfIp -> Objects.equals(intfIp.ipAddress(), dstIp));
    }

}
