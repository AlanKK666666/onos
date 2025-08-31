package nnnmc.seanet.controller.snmp.agent;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.controller.snmp.agent.bean.AppConfig;
import nnnmc.seanet.controller.snmp.agent.listener.SnmpAgentDeviceFlowTableListener;
import nnnmc.seanet.controller.snmp.agent.listener.SnmpAgentDeviceListener;
import nnnmc.seanet.controller.snmp.agent.listener.SnmpAgentFlowRuleListener;
import nnnmc.seanet.controller.snmp.agent.listener.SnmpAgentMastershipListener;
import nnnmc.seanet.controller.snmp.agent.listener.SnmpAgentPacketListener;
import nnnmc.seanet.controller.snmp.agent.listener.SnmpAgentPacketProcessor;
import nnnmc.seanet.controller.snmp.agent.service.ControllerDataCollectService;
import nnnmc.seanet.controller.snmp.agent.service.DataCollectCacheService;
import nnnmc.seanet.controller.snmp.agent.service.SnmpService;
import nnnmc.seanet.utils.sender.DataObject;
import nnnmc.seanet.utils.sender.SenderResult;
import nnnmc.seanet.utils.sender.ZabbixSender;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Dictionary;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static nnnmc.seanet.controller.snmp.agent.OsgiPropertyConstants.DEFAULT_NETWORK_MANAGER_SERVER;
import static nnnmc.seanet.controller.snmp.agent.OsgiPropertyConstants.DEFAULT_NETWORK_MANAGER_SERVER_DEFAULT;
import static nnnmc.seanet.controller.snmp.agent.OsgiPropertyConstants.FLOW_COUNT_INTERVAL;
import static nnnmc.seanet.controller.snmp.agent.OsgiPropertyConstants.FLOW_COUNT_INTERVAL_DEFAULT;
import static nnnmc.seanet.controller.snmp.agent.OsgiPropertyConstants.LITTLE_NODE_FIX_ENTRY_NUM;
import static nnnmc.seanet.controller.snmp.agent.OsgiPropertyConstants.LITTLE_NODE_FIX_ENTRY_NUM_DEFAULT;

/*
 * http://192.168.9.159
 * Admin/zabbix
*/

@Component(
	    immediate = true,
	    property = {
	    		DEFAULT_NETWORK_MANAGER_SERVER + ":String=" + DEFAULT_NETWORK_MANAGER_SERVER_DEFAULT,
				LITTLE_NODE_FIX_ENTRY_NUM + ":Integer=" + LITTLE_NODE_FIX_ENTRY_NUM_DEFAULT,
				FLOW_COUNT_INTERVAL + ":Integer=" + FLOW_COUNT_INTERVAL_DEFAULT
	    }
	)
public class SNMPAgentApp {
	private final static Logger log = LoggerFactory.getLogger(SNMPAgentApp.class);

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected ClusterService clusterService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected MastershipService mastershipService;
	
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected ComponentConfigService componentConfigService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceService deviceService;
	
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceFlowTableService deviceFlowTableService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected ConfigService configService;

	/**
	 * 控制器数据采集服务
	 */
	private ControllerDataCollectService dataCollectService;

    private String networkManagerServer = DEFAULT_NETWORK_MANAGER_SERVER_DEFAULT;

	private String littleNodeFixEntryNum = LITTLE_NODE_FIX_ENTRY_NUM;

	private static final String DEFAULT_AGENT_ADDR = "0.0.0.0/161";

	private String flowCountInterval = FLOW_COUNT_INTERVAL;

	/**
	 * zabbix sender配置KEY，从平台读取配置服务端和本机信息
	 */
	private static final String ZABBIX_CONFIG_KEY = "zabbixSender";

	/**
	 * 是否配置了zabbix服务端信息，如果没配置，不会发送采集信息，仅打印日志
	 */
	private boolean zabbixConfigured = false;

	/**
	 * 对端主机IP，zabbix-server端IP
	 */
	private String remoteHost = "";

	/**
	 * 对端监听端口，zabbix-server监听端口
	 */
	private int remotePort = 10051;

	/**
	 * 本机名称，需要和zabbix-server端配置一致
	 */
	private String localHostName = "";

	private void readComponentConfiguration(ComponentContext context) {
		Dictionary<?, ?> properties = context.getProperties();
		String newValue = Tools.get(properties, "networkManagerServer");
		if (newValue != null) {
			networkManagerServer = newValue;
		}

		AppConfig.setLittleNodeFixEntryNum(Tools.getIntegerProperty(properties, littleNodeFixEntryNum, LITTLE_NODE_FIX_ENTRY_NUM_DEFAULT));

		int oldFlowCount = AppConfig.getFlowCountInterval();
		AppConfig.setFlowCountInterval(Tools.getIntegerProperty(properties, flowCountInterval, FLOW_COUNT_INTERVAL_DEFAULT));
		int newFlowCount = AppConfig.getFlowCountInterval();
		if (oldFlowCount != newFlowCount) {
			changeExecutorService();
		}

		// 读取zabbix配置信息
		ObjectNode config = configService.getConfig(ZABBIX_CONFIG_KEY);
		if (Objects.nonNull(config)) {
			try {
				remoteHost = config.get("remoteHost").asText();
				remotePort = config.get("port").asInt();
				localHostName = config.get("localHostName").asText();
				zabbixConfigured = true;
				log.info("zabbix sender configured, localHostName={}, remoteHost={}, remotePort={}",
						localHostName, remoteHost, remotePort);
			} catch (Exception e) {
				zabbixConfigured = false;
				log.error("zabbix-sender read json file error, send collect info use: logger", e);
			}
		} else {
			log.warn("zabbix-sender.json file not exist, send collect info use: logger");
		}
	}

	@Modified
	public void modified(ComponentContext context) {
		readComponentConfiguration(context);
	}

	private NodeId local;
	protected ApplicationId appId;
	
	private SnmpAgentDeviceListener deviceListener;
	private SnmpAgentMastershipListener mastershipListener;
	private SnmpAgentFlowRuleListener flowRuleListener;
	private SnmpAgentPacketProcessor packetProcessor;
	private SnmpAgentPacketListener packetListener;
	private SnmpAgentDeviceFlowTableListener deviceFlowTableListener;

	private SnmpService snmpService;

	private DataCollectCacheService cacheService;

	private ScheduledExecutorService executor;


	@Activate
	public void activate(ComponentContext context) throws IOException {
		appId = coreService.registerApplication("org.onosproject.snmpagent");
		local = clusterService.getLocalNode().id();
		
		componentConfigService.registerProperties(getClass());
		readComponentConfiguration(context);

		//实例化服务
		cacheService = new DataCollectCacheService(deviceService, flowRuleService);
		dataCollectService = new ControllerDataCollectService(
				mastershipService,
				deviceService,
				cacheService,
				local);
		snmpService = new SnmpService(networkManagerServer);
		snmpService.init();
		//初始化监听器
		initListener();

		updateFlowCount();

		executor = Executors.newSingleThreadScheduledExecutor(
				Tools.minPriority(Tools.groupedThreads("onos/snmp-agent", "snmp-agent", log)));
		executor.scheduleWithFixedDelay(this::task, AppConfig.getFlowCountInterval(), AppConfig.getFlowCountInterval(), TimeUnit.SECONDS);
		log.info("activate");
	}

	/**
	 * 初始化监听器动作
	 */
	private void initListener() {
		deviceListener = new SnmpAgentDeviceListener(
				snmpService,
				mastershipService,
				deviceService,
				local);
		deviceService.addListener(deviceListener);

		mastershipListener = new SnmpAgentMastershipListener(
				snmpService,
				mastershipService,
				local);
		mastershipService.addListener(mastershipListener);

		flowRuleListener = new SnmpAgentFlowRuleListener(mastershipService,
				flowRuleService,
				cacheService,
				local);
		flowRuleService.addListener(flowRuleListener);

		deviceFlowTableListener = new SnmpAgentDeviceFlowTableListener(cacheService);
		deviceFlowTableService.addListener(deviceFlowTableListener);

		packetProcessor = new SnmpAgentPacketProcessor(cacheService);
		packetService.addProcessor(packetProcessor, PacketProcessor.advisor(2));

		packetListener = new SnmpAgentPacketListener(cacheService);
		packetService.addListener(packetListener);
	}

	/**
	 * 移除监听器
	 */
	private void removeListener() {
		flowRuleService.removeListener(flowRuleListener);
		mastershipService.removeListener(mastershipListener);
		deviceService.removeListener(deviceListener);
		packetService.removeListener(packetListener);
		packetService.removeProcessor(packetProcessor);
		deviceFlowTableService.removeListener(deviceFlowTableListener);
	}

	@Deactivate
	public void deactivate(ComponentContext context) {
		log.info("snmp agent deactivate start");
		componentConfigService.unregisterProperties(getClass(), false);
		removeListener();
		executor.shutdownNow();
		snmpService.closeSession();
		log.info("snmp agent deactivate end");
	}
	

	private void task() {
		// try {
		// 	snmpService.setInteger(SeanetOid.CPU_USER_INFO, nnnmc.seanet.controller.snmp.agent.util.Tools.getCpuUserInfo());
		// 	snmpService.setInteger(SeanetOid.CPU_SYSTEM_INFO, nnnmc.seanet.controller.snmp.agent.util.Tools.getCpuSystemInfo());
		// 	snmpService.setInteger(SeanetOid.CPU_IDLE, nnnmc.seanet.controller.snmp.agent.util.Tools.getCpuIdleInfo());
		// 	snmpService.setInteger(SeanetOid.TOTAL_DISK, nnnmc.seanet.controller.snmp.agent.util.Tools.getTotalDiskSpace());
		// 	snmpService.setInteger(SeanetOid.FREE_DISK, nnnmc.seanet.controller.snmp.agent.util.Tools.getFreeDiskSpace());
		// 	snmpService.setInteger(SeanetOid.FREE_MEM, nnnmc.seanet.controller.snmp.agent.util.Tools.getFreeMem());
		// 	snmpService.setInteger(SeanetOid.TOTAL_MEM, nnnmc.seanet.controller.snmp.agent.util.Tools.getTotalMem());
		// 	snmpService.setInteger(SeanetOid.AVALIABLE_DEV_COUNT, deviceService.getAvailableDeviceCount());
		// 	snmpService.setInteger(SeanetOid.PACKET_IN_RATE, cacheService.getPacketInRate());
		// 	snmpService.setInteger(SeanetOid.FLOW_MOD_RATE, cacheService.getFlowModRate());
		// 	snmpService.setInteger(SeanetOid.PACKET_OUT_RATE, cacheService.getPacketOutRate());
		// 	snmpService.setInteger(SeanetOid.MASTER_DEVICE_COUNT, dataCollectService.getMasterDeviceCount());
		// 	snmpService.setInteger(SeanetOid.MASTER_DEVICE_TABLE_COUNT, dataCollectService.getMasterTableCount());
		// 	snmpService.setInteger(SeanetOid.MASTER_DEVICE_FLOW_RULE_COUNT, dataCollectService.getMasterFlowRuleCount());
		// }catch(Exception e) {
		// 	log.error("task"+e.getMessage(),e);
		// }
		updateFlowCount();

		collectInfoSend(OsgiPropertyConstants.MASTER_DEVICE_COUNT_KEY, dataCollectService.getMasterDeviceCount());
		collectInfoSend(OsgiPropertyConstants.MASTER_DEVICE_TABLE_COUNT_KEY, dataCollectService.getMasterTableCount());
		collectInfoSend(OsgiPropertyConstants.MASTER_DEVICE_FLOW_RULE_COUNT_KEY, dataCollectService.getMasterFlowRuleCount());
		collectInfoSend(OsgiPropertyConstants.PACKET_IN_RATE_KEY, cacheService.getPacketInRate());
		collectInfoSend(OsgiPropertyConstants.PACKET_OUT_RATE_KEY, cacheService.getPacketOutRate());
		collectInfoSend(OsgiPropertyConstants.FLOW_MOD_RATE_KEY, cacheService.getFlowModRate());
	}

	private boolean collectInfoSend(String key, int value) {
		if (!zabbixConfigured) {
			log.info("send collect info success, key={}, value={}", key, value);
			return true;
		}
		return zabbixSend(key, value);
	}

	/**
	 * 发送采集信息到zabbix服务端
	 *
	 * @param key zabbix采集信息的key
	 * @param value 采集直
	 * @return  true-发送成功，false-发送失败
	 */
	private boolean zabbixSend(String key, int value) {
		try {
			ZabbixSender zabbixSender = new ZabbixSender(remoteHost, remotePort);
			DataObject dataObj = new DataObject();
			dataObj.setHost(localHostName);
			dataObj.setKey(key);
			dataObj.setValue(String.valueOf(value));

			dataObj.setClock(System.currentTimeMillis()/1000);
			SenderResult result = zabbixSender.send(dataObj);
			if (!result.success()) {
				log.error("send collect failed, key={}, value={}", key, value);
			}
			return result.success();
		} catch (Exception e) {
			log.error("send collect error, trace={}, key={}, value={}", e, key, value);
			return false;
		}
	}

	private void updateFlowCount() {
		for (Device device : deviceService.getAvailableDevices()) {
			DeviceId deviceId = device.id();
			log.info("snmp agent for device_id = {}", deviceId);
			cacheService.changeFlowRuleCount(deviceId);
			cacheService.changeFlowTableCount(deviceId);
		}
	}

	private void changeExecutorService() {
		executor.shutdown();

		executor = Executors.newSingleThreadScheduledExecutor(
				Tools.minPriority(Tools.groupedThreads("onos/snmp-agent", "snmp-agent", log)));
		executor.scheduleWithFixedDelay(this::task, AppConfig.getFlowCountInterval(), AppConfig.getFlowCountInterval(), TimeUnit.SECONDS);

		log.info("update timer interval(now {}s) success", AppConfig.getFlowCountInterval());
	}

}