/*
 * Copyright 2019-present Open Networking Foundation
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
package nnnmc.seanet.multicast;


import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.dao.MulticastDao;
import nnnmc.seanet.multicast.dao.MulticastFlowDao;
import nnnmc.seanet.multicast.dao.impl.MulticastDaoImpl;
import nnnmc.seanet.multicast.dao.impl.MulticastFlowDaoImpl;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.listener.CommonConfigListener;
import nnnmc.seanet.multicast.listener.InternalDeviceListener;
import nnnmc.seanet.multicast.listener.InternalFlowRuleListener;
import nnnmc.seanet.multicast.listener.InternalInterfaceListener;
import nnnmc.seanet.multicast.listener.InternalMasterChangeListener;
import nnnmc.seanet.multicast.listener.MulticastConfigListener;
import nnnmc.seanet.multicast.processor.MulticastPacketProcessor;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.seaep.SeaepServiceImply;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import nnnmc.seanet.multicast.utils.AppContextUtil;
import nnnmc.seanet.multicast.utils.ClusterHelper;
import org.onlab.util.Tools;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cfg.ConfigProperty;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.db.IDatabase;
import org.onosproject.db.IKeyValueStore;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.net.statistic.PortStatisticsService;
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

import static nnnmc.seanet.multicast.OsgiPropertyConstants.*;

/**
 * Skeletal ONOS application component.
 */
@Component(immediate = true,
        enabled = true,
        property = {
                littleProviderName + ":String=" + LITTLE_NODE_PROVIDER_NAME,
                routingPolicy + ":Integer=" + ROUTING_POLICY_DEFAULT,
                indirectLoadRange + ":String=" + INDIRECT_LOAD_RANGE_DEFAULT,
                scmpResendTimes + ":Integer=" + SCMP_RESEND_TIMES_DEFAULT,
                scmpResendInterval + ":Integer=" + SCMP_RESEND_INTERVAL_DEFAULT,
                reselectNodeInterval + ":Integer=" + RESELECT_NODE_INTERVAL_DEFAULT,
                checkSeaepTimeoutInterval + ":Integer=" + CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT,

                seaepFailedMsgRetryInterval + ":Integer=" + SEAEP_FAILEDMSG_RETRY_INTERVAL_DEFAULT,
                seaepTimeout + ":Integer=" + SEAEP_TIMEOUT_DEFAULT,
                seaepRetryTimes + ":Integer=" + SEAEP_RETRY_TIMES_DEFAULT,

                queryLittleNodeInterval + ":Integer=" + QUERY_LITTLE_NODE_INTERVAL,
                calculateLittleNodeBandwidthInterval + ":Integer=" + CALCULATE_LITTLE_NODE_BANDWIDTH_INTERVAL,

                heartbeatInterval + ":Integer=" + HEARTBEAT_INTERVAL,
                heartbeatTimeout + ":Integer=" + HEARTBEAT_TIMEOUT,

                srcManagerPort + ":Integer=" + SRC_MANAGER_PORT,
                cltManagerPort + ":Integer=" + CLT_MANAGER_PORT,
                littleNodePort + ":Integer=" + LITTLE_NODE_PORT,
                mongodbBulkSubmitSize + ":Integer=" + MONGODB_BULK_SUBMIT_SIZE,
                mongodbBulkSubmitInterval + ":Integer=" + MONGODB_BULK_SUBMIT_INTERVAL,
                bitrateKbps + ":Integer=" + BITRATE_KBPS_DEFAULT,

                selectNodeStrategy + ":String=" + SELECTNODES_STRATEGY_DEFAULT,
                littleNodeReselectNum + ":Integer=" + LITTLE_NODE_RESELECT_NUM_DEFAULT,
                littleNodeRequestRate + ":Float=" + LITTLE_NODE_REQUEST_RATE_DEFAULT,

                maxTreeLevel + ":Integer=" + MAX_TREE_LEVEL,
                maxIndirectDownstreamNum + ":Integer=" + MAX_INDIRECT_DOWNSTREAM_NUM,

                maxPacketLossRate + ":Float=" + MAX_PACKET_LOSS_RATE,

                checkSeqNum  + ":Boolean=" + CHECK_SEQNUM_DEFAULT,
        })
public class Multicast {
    private final Logger log = LoggerFactory.getLogger(getClass());

    // property编译需要
    protected String littleProviderName = OsgiPropertyConstants.littleProviderName;
    protected String routingPolicy = OsgiPropertyConstants.routingPolicy;
    protected String indirectLoadRange = OsgiPropertyConstants.indirectLoadRange;
    protected String scmpResendTimes = OsgiPropertyConstants.scmpResendTimes;
    protected String scmpResendInterval = OsgiPropertyConstants.scmpResendInterval;
    protected String reselectNodeInterval = OsgiPropertyConstants.reselectNodeInterval;
    protected String checkSeaepTimeoutInterval = OsgiPropertyConstants.checkSeaepTimeoutInterval;
    protected String seaepFailedMsgRetryInterval = OsgiPropertyConstants.seaepFailedMsgRetryInterval;

    protected String seaepTimeout = OsgiPropertyConstants.seaepTimeout;
    protected String seaepRetryTimes = OsgiPropertyConstants.seaepRetryTimes;

    protected String queryLittleNodeInterval = OsgiPropertyConstants.queryLittleNodeInterval;
    protected String calculateLittleNodeBandwidthInterval = OsgiPropertyConstants.calculateLittleNodeBandwidthInterval;

    protected String heartbeatInterval = OsgiPropertyConstants.heartbeatInterval;
    protected String heartbeatTimeout = OsgiPropertyConstants.heartbeatTimeout;

    protected String srcManagerPort = OsgiPropertyConstants.srcManagerPort;
    protected String cltManagerPort = OsgiPropertyConstants.cltManagerPort;
    protected String littleNodePort = OsgiPropertyConstants.littleNodePort;
    protected String mongodbBulkSubmitSize = OsgiPropertyConstants.mongodbBulkSubmitSize;
    protected String mongodbBulkSubmitInterval = OsgiPropertyConstants.mongodbBulkSubmitInterval;
    protected String bitrateKbps = OsgiPropertyConstants.bitrateKbps;
    protected String selectNodeStrategy = OsgiPropertyConstants.selectNodeStrategy;
    protected String littleNodeReselectNum = OsgiPropertyConstants.littleNodeReselectNum;
    protected String littleNodeRequestRate = OsgiPropertyConstants.littleNodeRequestRate;

    protected String maxTreeLevel = OsgiPropertyConstants.maxTreeLevel;
    protected String maxIndirectDownstreamNum = OsgiPropertyConstants.maxIndirectDownstreamNum;
    protected String maxPacketLossRate = OsgiPropertyConstants.maxPacketLossRate;
    protected String checkSeqNum = OsgiPropertyConstants.checkSeqNum;
    // end

    public static final String APP_NAME = "org.onosproject.multicast";

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ConfigService configService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected TaskExecuteService taskExecuteService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SocketService socketService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowTableIndexService flowTableIndexService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService applicationAlarmService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PortStatisticsService portStatisticsService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IDatabase database;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IKeyValueStore keyValueStore;

    protected ApplicationId appId;
    protected MulticastService multicastService;
    protected MulticastDao multicastDao;
    protected MulticastFlowDao multicastFlowDao;
    protected SeaepService seaepService;

    protected MulticastPacketProcessor multicastPacketProcessor;

    private InternalDeviceListener deviceListener;
    private InternalFlowRuleListener flowRuleListener;
    private InternalInterfaceListener interfaceListener;
    protected InternalMasterChangeListener masterChangeListener;
    private final MulticastConfigListener multicastConfigListener = new MulticastConfigListener();
    private final CommonConfigListener commonConfigListener = new CommonConfigListener();

    @Activate
    public void activate(ComponentContext context) {
        log.info("activate begin");

        // 初始化
        initApp(context);
        addRemoveListener(true);
        addRemoveTask(true);
        log.info("activate end");
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        log.info("deactivate begin");
        seaepService.stop();
        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            NodeId master = mastershipService.getMasterFor(deviceId);

            if (AppContextUtil.isSameNode(master)) {
                multicastService.removeAllEntries(deviceId);
            }
        }

        addRemoveListener(false);
        addRemoveTask(false);
        componentConfigService.unregisterProperties(getClass(), false);

        log.info("deactivate finished");
    }

    @Modified
    public void modified(ComponentContext context) {
        readComponentConfiguration(context);
    }

    private void initApp(ComponentContext context) {
        this.appId = coreService.registerApplication(APP_NAME);
        AppContextUtil.setAppId(appId, clusterService.getLocalNode().id());
        componentConfigService.registerProperties(getClass());

        // 配置文件初始化
        initConfig(context);

        ClusterHelper.init(mastershipService, clusterService);
        seaepService = SeaepServiceImply.init(socketService, taskExecuteService, applicationAlarmService, MulticastConstant.MULTICAST_PORT);
        multicastDao = MulticastDaoImpl.init(database, keyValueStore);
        multicastFlowDao = MulticastFlowDaoImpl.init(keyValueStore);
        multicastService = MulticastServiceImpl.init(deviceService, interfaceService, packetService, flowRuleService,
                flowTableIndexService, multicastDao, seaepService, taskExecuteService, applicationAlarmService,
                portStatisticsService);
        initMulticastMsgProcessor();
    }

    private void initConfig(ComponentContext context) {
        modified(context);
        ObjectNode multicastConfig = configService.getConfig(MulticastConstant.CONFIG_KEY_MULTICAST);
        ObjectNode commonConfig = configService.getConfig(CommonConstants.CONFIG_KEY_COMMON);
        AppConfig.parseMulticastConfig(multicastConfig);
        AppConfig.parseCommonConfig(commonConfig);
    }

    private void initMulticastMsgProcessor() {
        MulticastCtlMsgProcessorFactory.getAllProcessor().forEach(processor -> {
            processor.setMulticastService(multicastService);
        });
    }

    private void readComponentConfiguration(ComponentContext context) {
        //获取出所有配置项
        // Dictionary<?, ?> properties = context.getProperties();
        Set<ConfigProperty> propertySet =  componentConfigService.getProperties(Multicast.class.getName());
        HashMap<String, String> hashmap = new HashMap<>();
        propertySet.forEach(p -> {
            hashmap.put(p.name(), p.value());
        });
        Dictionary<String, String> properties = new Hashtable<>(hashmap);

        AppConfig.parseLittleProviderSeaId(Tools.get(properties, littleProviderName));
        AppConfig.parseRoutingPolicy(Tools.getIntegerProperty(properties, routingPolicy, ROUTING_POLICY_DEFAULT));
        AppConfig.parseIndirectRange(Tools.get(properties, indirectLoadRange));
        AppConfig.setScmpResendTimes(Tools.getIntegerProperty(properties, scmpResendTimes, SCMP_RESEND_TIMES_DEFAULT));
        AppConfig.setScmpResendInterval(Tools.getIntegerProperty(properties, scmpResendInterval, SCMP_RESEND_INTERVAL_DEFAULT));
        AppConfig.setReselectNodeInterval(Tools.getIntegerProperty(properties, reselectNodeInterval, RESELECT_NODE_INTERVAL_DEFAULT));

        AppConfig.setSeaepTimeoutInterval(Tools.getIntegerProperty(properties, checkSeaepTimeoutInterval,
                CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT));
        AppConfig.setSeaepTimeout(Tools.getIntegerProperty(properties, seaepTimeout, SEAEP_TIMEOUT_DEFAULT));
        AppConfig.setSeaepRetryTimes(Tools.getIntegerProperty(properties, seaepRetryTimes, SEAEP_RETRY_TIMES_DEFAULT));
        AppConfig.setSeaepFailedMsgRetryInterval(Tools.getIntegerProperty(properties, seaepFailedMsgRetryInterval, SEAEP_FAILEDMSG_RETRY_INTERVAL_DEFAULT));

        AppConfig.setQueryLittleNodeInterval(Tools.getIntegerProperty(properties, queryLittleNodeInterval,
                QUERY_LITTLE_NODE_INTERVAL));
        AppConfig.setCalculateLittleNodeBandwidthInterval(Tools.getIntegerProperty(properties, calculateLittleNodeBandwidthInterval,
                CALCULATE_LITTLE_NODE_BANDWIDTH_INTERVAL));
        AppConfig.setHeartbeatInterval(Tools.getIntegerProperty(properties, heartbeatInterval, HEARTBEAT_INTERVAL));
        AppConfig.setHeartbeatTimeout(Tools.getIntegerProperty(properties, heartbeatTimeout, HEARTBEAT_TIMEOUT));

        AppConfig.setSrvManagerPort(Tools.getIntegerProperty(properties, srcManagerPort, SRC_MANAGER_PORT));
        AppConfig.setCltManagerPort(Tools.getIntegerProperty(properties, cltManagerPort, CLT_MANAGER_PORT));
        AppConfig.setLittleNodePort(Tools.getIntegerProperty(properties, littleNodePort, LITTLE_NODE_PORT));

        AppConfig.setMongodbBulkSubmitSize(Tools.getIntegerProperty(properties, mongodbBulkSubmitSize, MONGODB_BULK_SUBMIT_SIZE));
        AppConfig.setMongodbBulkSubmitInterval(Tools.getIntegerProperty(properties, mongodbBulkSubmitInterval, MONGODB_BULK_SUBMIT_INTERVAL));

        AppConfig.setBitrateKbps(Tools.getIntegerProperty(properties, bitrateKbps, BITRATE_KBPS_DEFAULT));

        AppConfig.parseSelectNodeStrategies(Tools.get(properties, selectNodeStrategy));

        AppConfig.parseLittleNodeReselectStrategies(Tools.getIntegerProperty(properties, littleNodeReselectNum, LITTLE_NODE_RESELECT_NUM_DEFAULT));
        AppConfig.setLittleNodeRequestRate(Tools.getFloatProperty(properties, littleNodeRequestRate));

        AppConfig.setMaxTreeLevel(Tools.getIntegerProperty(properties, maxTreeLevel, MAX_TREE_LEVEL));
        AppConfig.setMaxIndirectDownstreamNum(Tools.getIntegerProperty(properties, maxIndirectDownstreamNum, MAX_INDIRECT_DOWNSTREAM_NUM));

        AppConfig.setMaxPacketLossRate(Tools.getFloatProperty(properties, maxPacketLossRate));

        AppConfig.setCheckSeqNum(Tools.isPropertyEnabled(properties, checkSeqNum));
    }

    private void addRemoveListener(boolean add) {
        if (add) {
            multicastPacketProcessor = new MulticastPacketProcessor(multicastService, seaepService);
            deviceListener = new InternalDeviceListener(deviceService, multicastService, taskExecuteService);
            flowRuleListener = new InternalFlowRuleListener(multicastService);
            interfaceListener = new InternalInterfaceListener(multicastService);
            masterChangeListener = new InternalMasterChangeListener(deviceService, taskExecuteService, multicastService);

            deviceService.addListener(deviceListener);
            flowRuleService.addListener(flowRuleListener);
            mastershipService.addListener(masterChangeListener);
            // 包处理器
            packetService.addProcessor(multicastPacketProcessor, PacketProcessor.director(100));
            interfaceService.addListener(interfaceListener);
            configService.addConfigListener(MulticastConstant.CONFIG_KEY_MULTICAST, multicastConfigListener);
            configService.addConfigListener(CommonConstants.CONFIG_KEY_COMMON, commonConfigListener);
        } else {
            packetService.removeProcessor(multicastPacketProcessor);
            deviceService.removeListener(deviceListener);
            flowRuleService.removeListener(flowRuleListener);
            interfaceService.removeListener(interfaceListener);
            mastershipService.removeListener(masterChangeListener);
            configService.removeConfigListener(MulticastConstant.CONFIG_KEY_MULTICAST, multicastConfigListener);
            configService.removeConfigListener(CommonConstants.CONFIG_KEY_COMMON, commonConfigListener);
        }
    }

    private void addRemoveTask(boolean add) {
        if (add) {
            multicastService.processAppStarted();
        } else {
            multicastService.processAppClosed();
        }
    }

}
