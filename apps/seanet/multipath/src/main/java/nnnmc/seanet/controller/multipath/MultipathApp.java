/*
 * Copyright 2017-present Open Networking Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nnnmc.seanet.controller.multipath;


import nnnmc.seanet.common.util.CommonUtil;
import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.cache.MultipathCacheService;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import nnnmc.seanet.controller.multipath.listener.CommonConfigListener;
import nnnmc.seanet.controller.multipath.listener.MultipathConfigListener;
import nnnmc.seanet.controller.multipath.listener.MultipathDeviceListener;
import nnnmc.seanet.controller.multipath.listener.MultipathFlowRuleListener;
import nnnmc.seanet.controller.multipath.listener.MultipathInterfaceListener;
import nnnmc.seanet.controller.multipath.processor.MultipathProcessor;
import nnnmc.seanet.controller.multipath.seaep.SeaepService;
import nnnmc.seanet.controller.multipath.seaep.SeaepServiceImply;
import nnnmc.seanet.controller.multipath.service.*;
import nnnmc.seanet.controller.multipath.util.AppContextUtil;
import org.onlab.util.Tools;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cfg.ConfigProperty;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.core.CoreService;
import org.onosproject.db.IDatabase;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.metadata.MetadataService;
import org.onosproject.net.multipart.MultipartRequestService;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Dictionary;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Set;
import java.util.Objects;

import static nnnmc.seanet.controller.multipath.OsgiPropertyConstants.*;

/**
 * MyTunnel application which provides forwarding between each pair of hosts via
 * MyTunnel protocol as defined in mytunnel.p4.
 * <p>
 * The app works by listening for host events. Each time a new host is
 * discovered, it provisions a tunnel between that host and all the others.
 *
 * @author luliangwei
 */
@Component(immediate = true,
        property = {
                CHECK_SEAEP_TIMEOUT_INTERVAL + ":Integer=" + CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT,
                SEAEP_TIMEOUT + ":Integer=" + SEAEP_TIMEOUT_DEFAULT,
                SEAEP_RETRY_TIMES + ":Integer=" + SEAEP_RETRY_TIMES_DEFAULT,
                SEAEP_FAILED_MSG_RETRY_INTERVAL + ":Integer=" + SEAEP_FAILEDMSG_RETRY_INTERVAL_DEFAULT,
                QUERY_RELAY_NODE_INTERVAL + ":Integer=" + QUERY_RELAY_NODE_INTERVAL_DEFAULT,
                DYNAMIC_SELECT_INTERVAL + ":Integer=" + DYNAMIC_SELECT_INTERVAL_DEFAULT,
                DETECTION_INTERVAL + ":Integer=" + DETECTION_INTERVAL_DEFAULT,
        })
public class MultipathApp {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultipathApp.class);

    private static final String APP_NAME = "org.onosproject.seanet.multipath";

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceFlowTableService deviceFlowTableService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IDatabase database;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected TaskExecuteService taskExecuteService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService alarmService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ConfigService configService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SocketService socketService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService applicationAlarmService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MetadataService metadataService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MultipartRequestService multipartRequestService;

    /**
     * 多路径表项下发接口
     */
    private MultipathFlowRuleService multipathFlowRuleService;

    private MultipathNetStatsCollectingService netStatsCollectingService;

    private MultipathDbService multipathDbService;

    private MultipathDeviceListener deviceListener;

    private MultipathFlowRuleListener flowRuleListener;

    private MultipathConfigListener multipathConfigListener;

    private MultipathConfigService multipathConfigService;

    private MultipathCacheService cacheService;

    private SeaepService seaepService;
    private MultipathRelayNodeService multipathRelayNodeService;
    private MultipathInterfaceListener multipathInterfaceListener;

    private MultipathProcessor multipathProcessor;

    private MultipathService multipathService;
    private CommonConfigListener commonConfigListener;
    private MultipathMetadataService multipathMetadataService;

    protected String checkSeaepTimeoutInterval = OsgiPropertyConstants.CHECK_SEAEP_TIMEOUT_INTERVAL;
    protected String seaepTimeout = OsgiPropertyConstants.SEAEP_TIMEOUT;
    protected String seaepRetryTimes = OsgiPropertyConstants.SEAEP_RETRY_TIMES;
    protected String seaepFailedMsgRetryInterval = OsgiPropertyConstants.SEAEP_FAILED_MSG_RETRY_INTERVAL;
    protected String queryRelayNodeInterval = OsgiPropertyConstants.QUERY_RELAY_NODE_INTERVAL;
    protected String dynamicSelectInterval = OsgiPropertyConstants.DYNAMIC_SELECT_INTERVAL;
    protected String detectionInterval = OsgiPropertyConstants.DETECTION_INTERVAL;

    @Activate
    public void activate(ComponentContext context) {
        LOGGER.info("start to activate app: org.onosproject.multipath");
        try {
            AppContextUtil.setAppId(coreService.registerApplication(APP_NAME), clusterService.getLocalNode().id());
            componentConfigService.registerProperties(getClass());
            modified(context);

            multipathDbService = MultipathDbService.init(database);
            seaepService = SeaepServiceImply.init(socketService, taskExecuteService, applicationAlarmService, MultipathConsts.MULTIPATH_PORT);
            multipathMetadataService = MultipathMetadataService.init(metadataService, deviceService);
            netStatsCollectingService = new MultipathNetStatsCollectingService(flowRuleService,mastershipService,taskExecuteService,packetService,deviceService,interfaceService,multipartRequestService);

            multipathRelayNodeService = new MultipathRelayNodeService(interfaceService, seaepService, multipathMetadataService);
            multipathConfigService = new MultipathConfigService(configService, multipathRelayNodeService, multipathDbService, deviceService);
            cacheService = new MultipathCacheService(alarmService, flowRuleService, deviceService);
            multipathFlowRuleService = MultipathFlowRuleService.init(flowRuleService, multipathDbService,
                    mastershipService, cacheService, deviceService, alarmService, multipathRelayNodeService,
                    multipathConfigService, interfaceService, seaepService, taskExecuteService, multipathMetadataService, netStatsCollectingService);
            multipathFlowRuleService.initALGFlowRule();
            multipathService = MultipathService.init(multipathDbService, multipathFlowRuleService, seaepService, taskExecuteService, interfaceService, netStatsCollectingService);
            addRemoveTask(true);
            addRemoveListener(true);
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
        LOGGER.info("end to activate app: org.onosproject.multipath");
    }

    @Deactivate
    public void deactivate() {
        LOGGER.info("multipath app deactivate start.");
        try {
            for (Device device : deviceService.getAvailableDevices()) {
                if(CommonUtil.checkPof(device.id())) {
                    LOGGER.info("delete device multipath entries when app deactivated. deviceId={}", device.id());
                    multipathFlowRuleService.removeFlowRuleForDevice(device.id());
                }
            }
            for (String device : multipathConfigService.getConfigDevice()) {
                multipathFlowRuleService.unRegisterRelaySeaid(device, multipathDbService.getRelayDeviceSeaIdInfo(device));
            }

            cacheService.cleanTimeoutCache();

            addRemoveListener(false);
            addRemoveTask(false);
            componentConfigService.unregisterProperties(getClass(), false);
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
        seaepService.stop();
        LOGGER.info("multipath app deactivate end.");
    }

    @Modified
    public void modified(ComponentContext context) {
        readComponentConfiguration(context);
    }

    private void readComponentConfiguration(ComponentContext context) {
        //获取出所有配置项
        Set<ConfigProperty> propertySet =  componentConfigService.getProperties(MultipathApp.class.getName());
        HashMap<String, String> hashmap = new HashMap<>();
        propertySet.forEach(p -> {
            hashmap.put(p.name(), p.value());
        });
        Dictionary<String, String> properties = new Hashtable<>(hashmap);

        AppConfig.setSeaepTimeoutInterval(Tools.getIntegerProperty(properties, checkSeaepTimeoutInterval,
                CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT));
        AppConfig.setSeaepTimeout(Tools.getIntegerProperty(properties, seaepTimeout, SEAEP_TIMEOUT_DEFAULT));
        AppConfig.setSeaepRetryTimes(Tools.getIntegerProperty(properties, seaepRetryTimes, SEAEP_RETRY_TIMES_DEFAULT));
        AppConfig.setSeaepFailedMsgRetryInterval(Tools.getIntegerProperty(properties, seaepFailedMsgRetryInterval,
                SEAEP_FAILEDMSG_RETRY_INTERVAL_DEFAULT));
        AppConfig.setQueryRelayNodeInterval(Tools.getIntegerProperty(properties, queryRelayNodeInterval,
                QUERY_RELAY_NODE_INTERVAL_DEFAULT));

        int dynamicSelectIntervalOld = AppConfig.getDynamicSelectInterval();
        int dynamicSelectIntervalNew = Tools.getIntegerProperty(properties, dynamicSelectInterval, DYNAMIC_SELECT_INTERVAL_DEFAULT);
        if (dynamicSelectIntervalNew <= 0) {
            LOGGER.error("dynamic select interval invalid, please give a positive number");
        } else if (dynamicSelectIntervalOld != dynamicSelectIntervalNew) {
            AppConfig.setDynamicSelectInterval(dynamicSelectIntervalNew);
            multipathService.updateDynamicSelectTimerTask();
        }

        int detectionIntervalBefore = AppConfig.getDetectionInterval();
        int curDetectionInterval = Tools.getIntegerProperty(properties, detectionInterval,DETECTION_INTERVAL_DEFAULT);
        if (curDetectionInterval < DETECTION_INTERVAL_MIN) {
            LOGGER.error("net status detection task interval current value:{} cannot be less than {}ms", curDetectionInterval, DETECTION_INTERVAL_MIN);
        } else if (curDetectionInterval != detectionIntervalBefore) {
            AppConfig.setDetectionInterval(curDetectionInterval);
            // update task
            if (Objects.nonNull(netStatsCollectingService)){
                netStatsCollectingService.updateTaskInterval();
            }
        }
    }

    private void addRemoveTask(boolean add) {
        if (add) {
            multipathService.createTimerTask();
            netStatsCollectingService.start();
        } else {
            multipathService.cancelTimerTask();
            netStatsCollectingService.stop();
        }
    }

    private void addRemoveListener(boolean add) {
        if (add) {
            deviceListener = new MultipathDeviceListener(multipathFlowRuleService, cacheService, configService, multipathConfigService, multipathDbService, deviceService, mastershipService, multipathMetadataService);
            flowRuleListener = new MultipathFlowRuleListener(cacheService, alarmService, netStatsCollectingService);
            multipathConfigListener = new MultipathConfigListener(multipathConfigService, multipathFlowRuleService);
            multipathInterfaceListener = new MultipathInterfaceListener(multipathRelayNodeService, multipathConfigService, multipathFlowRuleService);
            commonConfigListener = new CommonConfigListener(multipathDbService, multipathRelayNodeService);

            multipathProcessor = new MultipathProcessor(multipathFlowRuleService, multipathService, netStatsCollectingService, multipathMetadataService);

            deviceService.addListener(deviceListener);
            flowRuleService.addListener(flowRuleListener);
            configService.addConfigListener(MultipathConsts.MULTIPATH_CONFIG_KEY, multipathConfigListener);
            configService.addConfigListener(MultipathConsts.COMMON_CONFIG_KEY, commonConfigListener);
            interfaceService.addListener(multipathInterfaceListener);

            packetService.addProcessor(multipathProcessor, PacketProcessor.director(130));
        } else {
            packetService.removeProcessor(multipathProcessor);

            interfaceService.removeListener(multipathInterfaceListener);
            configService.removeConfigListener(MultipathConsts.COMMON_CONFIG_KEY, commonConfigListener);
            configService.removeConfigListener(MultipathConsts.MULTIPATH_CONFIG_KEY, multipathConfigListener);
            flowRuleService.removeListener(flowRuleListener);
            deviceService.removeListener(deviceListener);
        }
    }

}

