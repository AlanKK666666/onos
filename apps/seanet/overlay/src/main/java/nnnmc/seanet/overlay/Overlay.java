package nnnmc.seanet.overlay;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.overlay.cli.OverlayService;
import nnnmc.seanet.overlay.entity.OverlayIp;
import nnnmc.seanet.overlay.entity.OverlayLink;
import nnnmc.seanet.overlay.entity.OverlayRoute;
import nnnmc.seanet.overlay.flowrulesender.FlowRuleBuilder;
import nnnmc.seanet.overlay.flowrulesender.OverlayRuleSender;

import nnnmc.seanet.overlay.linkmonitor.LinkMonitor;
import nnnmc.seanet.overlay.service.OverlayMongoTable;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.store.service.mongo.DocumentEvent;
import org.onosproject.store.service.mongo.DocumentEventListener;
import org.osgi.service.component.annotations.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.google.common.base.Strings;


import org.osgi.service.component.ComponentContext;

import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.db.IDatabase;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.net.packet.PacketService;
import org.onosproject.cfg.ConfigService;
import nnnmc.seanet.common.util.DeviceUtil;

import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.MetadataType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionBranch;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoDirectTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetFieldFromMetadata;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionWriteMetadata;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onlab.util.Tools;

import nnnmc.seanet.overlay.service.OverlayMongoService;

import java.util.*;
import java.util.stream.Collectors;

import static nnnmc.seanet.overlay.Constants.*;
import static nnnmc.seanet.overlay.linkmonitor.LinkMonitor.TIMEOUT;

@Component(immediate = true)
public class Overlay implements OverlayService {
	private final Logger log = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IDatabase iDataBase;
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected FlowTableIndexService indexService;
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected TaskExecuteService taskExecuteService;
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected ApplicationAlarmService alarmService;
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
    private InterfaceService interfaceService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	private ConfigService  configService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected PacketService packetService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected MastershipService mastershipService;

	private OverlayMongoService overlayMongoService = null;

	private OverlayRuleSender ruleSender;
	private FlowRuleBuilder flowRuleBuilder;
	private LinkMonitor monitor;

	private OverlayDeviceListener deviceListener;
	private OverlayFlowRuleListener overlayFlowRuleListener;
	private OverlayInterfaceListener overlayInterfaceListener;
	private OverlayCfgListener overlayCfgListener;
    private static ApplicationId appId;

	private boolean isLoadingCfg = false;
	private OverlayDBListener overlayRouteListener;

	/**
	 * 应用启动
	 * @param context
	 */
	@Activate
	public void activate(ComponentContext context) {
		try {
			appId = coreService.registerApplication("org.onosproject.overlay");

			overlayMongoService = OverlayMongoService.instance(iDataBase, interfaceService);
			OverlayUtil.init(overlayMongoService,interfaceService,deviceService,taskExecuteService, alarmService, mastershipService, appId);
			ruleSender = new OverlayRuleSender(flowRuleService, taskExecuteService, appId);
			deviceListener = new OverlayDeviceListener(ruleSender,deviceService,overlayMongoService,taskExecuteService,mastershipService);
			overlayRouteListener = new OverlayDBListener(ruleSender,appId,taskExecuteService,overlayMongoService,mastershipService);
			overlayFlowRuleListener = new OverlayFlowRuleListener(ruleSender,appId,taskExecuteService);
			overlayInterfaceListener = new OverlayInterfaceListener(ruleSender, interfaceService, deviceService, appId,taskExecuteService, mastershipService);

			overlayCfgListener = new OverlayCfgListener(this,taskExecuteService);
			ruleSender.init();
			monitor = new LinkMonitor(taskExecuteService,alarmService,overlayMongoService, packetService, interfaceService, deviceService, mastershipService);

			taskExecuteService.schedule(()->{registerListeners();//注册监听器
											initDevices();//初始化下发设备表项
											updateWithCfg();//更新数据库配置
											monitor.start();});//开启链路监测
		} catch (Exception e) {
			log.error("active overlay app error.", e);
		}
        log.info("SAENet Overlay App activate");
	}

	@Deactivate
	public void deactivate(ComponentContext context) {
		deviceService.removeListener(deviceListener);
		flowRuleService.removeListener(overlayFlowRuleListener);
		interfaceService.removeListener(overlayInterfaceListener);
		configService.removeConfigListener(OVERLAY_KEY, overlayCfgListener);
		iDataBase.removeListener(OverlayMongoTable.OVERLAY_ROUTE, overlayRouteListener);
		monitor.stop();
		ruleSender.destroy();

		log.info("deactivate");
	}

	/**
	 * 初始化所有table ready的节点，下发overlay指令块及表项
	 */
	public void initDevices(){
		log.info("in init devices");
		//overlayMongoService.initIndexUsedTimes();
		deviceService.getAvailableDevices().forEach(device -> {
			DeviceId deviceId = device.id();
			if(!DeviceUtil.isPof(deviceId)){
				return;
			}
			if(!mastershipService.isLocalMaster(deviceId)){
				return;
			}
			log.info("initdevice {} ready? {} !!!!!!!!",deviceId.toString(),device.isTableReady());
			if(device.isTableReady()){
				log.info("initdevice {} overlay !!!!!!!!",deviceId.toString());
				ruleSender.initDevice(deviceId);
			}
		});
	}

	private void registerListeners(){
		log.info("listener");

		deviceService.addListener(deviceListener);
		flowRuleService.addListener(overlayFlowRuleListener);
		interfaceService.addListener(overlayInterfaceListener);
		configService.addConfigListener(OVERLAY_KEY,overlayCfgListener);
		iDataBase.addListener(OverlayMongoTable.OVERLAY_ROUTE, overlayRouteListener);

	}

	public boolean updateWithCfg(ObjectNode config){
			if(config == null){
				log.info("config is null");
				return true;
			}
			isLoadingCfg = true;
			OverlayCfgParser parser = new OverlayCfgParser();
			parser.parseCfg(config);
			log.info("start update");
			boolean res = ruleSender.updateWithCfg(parser);
			log.info("update end");
			isLoadingCfg = false;
			parser.cleanParser();
			return res;
	}
	public boolean updateWithCfg(){
		ObjectNode config = configService.getConfig(OVERLAY_KEY);
		if(config == null){
			log.info("no overlay config get");
			return true;
		}
		//log.info(config.toPrettyString());
		return updateWithCfg(config);
	}

	public static ApplicationId getAppId(){
		return appId;
	}

	public boolean isLoadingCfg(){
		return isLoadingCfg;
	}

	@Override
	public String overlayNodeAdd(int topoId, String deviceId) {
		if(overlayMongoService.cantAddNode(DeviceId.deviceId(deviceId), topoId)==1){
			return CLI_FAILED_PREFIX+"node exists";
		}
		overlayMongoService.addOverlayNode2Topo(DeviceId.deviceId(deviceId),topoId);
		return CLI_SUCCESS_PREFIX+"node added";
	}

	@Override
	public String overlayNodeDel(int topoId, String deviceId) {
		int checkRes = overlayMongoService.cantDelNode(DeviceId.deviceId(deviceId), topoId);
		if(checkRes==2){
			return CLI_FAILED_PREFIX+"please delete the node's overlay route in this topo first";
		}
		if(checkRes==3){
			return CLI_FAILED_PREFIX+"please delete the node's link in this topo first";
		}
		if(checkRes==1){
			return CLI_FAILED_PREFIX+"node not in this topo";
		}
		if(overlayMongoService.delOverlayNodeFromTopo(DeviceId.deviceId(deviceId),topoId)){
			return CLI_SUCCESS_PREFIX+"node deleted from topo "+String.valueOf(topoId);
		}
		return CLI_FAILED_PREFIX+"node delete failed";
	}

	@Override
	public String overlayNodeDel(int topoId) {
		int checkRes = overlayMongoService.cantDelNode(topoId);
		if(checkRes==1){
			return CLI_FAILED_PREFIX+"please delete all overlay route in this topo first";
		}
		if(checkRes==2){
			return CLI_FAILED_PREFIX+"please delete all overlay link in this topo first";
		}
		if(overlayMongoService.delOverlayNodeFromTopo(topoId)){
			return CLI_SUCCESS_PREFIX+"topo " + String.valueOf(topoId) +"node cleared";
		}
		return CLI_FAILED_PREFIX+"node clear failed";
	}

	@Override
	public String overlayNodeList() {
		StringBuffer sb = new StringBuffer();
		Set<Integer> topoList = overlayMongoService.getTopoSet();
		int totalSize = 0;
		for(int topoId : topoList){
			List<DeviceId> overlayNodes = overlayMongoService.getDeviceIdByTopoId(topoId);
			overlayNodes.sort(Comparator.comparing(DeviceId::toString));
			sb.append("TopologyId ="+topoId +"\r\n");
			for(DeviceId item : overlayNodes) {
				sb.append(item.toString());
				sb.append("\r\n");
			}
			sb.append("total size for topology " + topoId +" is:");
			totalSize += overlayNodes.size();
			sb.append(overlayNodes.size());
			sb.append("\r\n\r\n");
		}
		sb.append("total size is:"+ totalSize);
		return sb.toString();
	}

	@Override
	public String overlayNodeList(int topoId) {
		StringBuffer sb = new StringBuffer();
		List<DeviceId> overlayNodes = overlayMongoService.getDeviceIdByTopoId(topoId);
		overlayNodes.sort(Comparator.comparing(DeviceId::toString));
		sb.append("TopologyId ="+topoId +"\r\n");
		for(DeviceId item : overlayNodes) {
			sb.append(item.toString());
			sb.append("\r\n");
		}
		sb.append("total size for topology " + topoId +" is:");
		sb.append(overlayNodes.size());
		return sb.toString();
	}

	@Override
	public String overlayLinkAdd(String deviceId1, String ip1, String deviceId2, String ip2, int topologyId, double cost) {
		DeviceId id1 = DeviceId.deviceId(deviceId1);
		DeviceId id2 = DeviceId.deviceId(deviceId2);
		OverlayIp na1 = new OverlayIp(ip1);
		OverlayIp na2 = new OverlayIp(ip2);
		/**
		 * link检查是否存在或冲突
		 */
		int checkRes = overlayMongoService.cantAddLink(id1, na1, id2, na2, topologyId, cost);
		if(checkRes == 0){
			/**
			 * 存储link
			 */
			boolean res = overlayMongoService.addOverlayLink(topologyId, id1, na1, id2, na2, cost);
			if(!res) {
				return CLI_FAILED_PREFIX+"DB link store failed";
			}

			/**
			 * 更新表项源ip
			 */
			log.info("add link, updateStep3Entry");
			updateStep3Entry(id1, topologyId, na1, na2);
			updateStep3Entry(id2, topologyId, na1, na2);

			return CLI_SUCCESS_PREFIX+"newlink added: "+ "[oid1=" + id1 + ", oid2=" + id2 + ", ona1=" + na1 + ", ona2=" + na2 + "]";
		}else{
			if(checkRes == 1) {
				return CLI_FAILED_PREFIX+"link exists or clashed with existing link";
			}
			if(checkRes == 2){
				return CLI_FAILED_PREFIX+"device "+ deviceId1 + " not in topo " + String.valueOf(topologyId);
			}
			if(checkRes == 3){
				return CLI_FAILED_PREFIX+"device "+ deviceId2 + " not in topo " + String.valueOf(topologyId);
			}
			if(checkRes == 4){
				return CLI_FAILED_PREFIX+"device "+ deviceId1 + " dont have ip " + ip1;
			}
			if(checkRes == 5){
				return CLI_FAILED_PREFIX+"device "+ deviceId2 + " dont have ip " + ip2;
			}
		}
		log.error("unKnown check result. checkRes:" + checkRes);
		return CLI_FAILED_PREFIX+"link add check err";
	}

	// /**
	//  * 检查ip是否在device的interface上
	//  * @param ip IP地址
	//  * @param deviceId 设备id
	//  * @return ip在device的interface上返回true 否则返回false
	//  */
	// public boolean ipInDevice(OverlayIp ip, DeviceId deviceId){
	// 	if(ip.isIpv6Id()){
	// 		return true;
	// 	}
	// 	return !(interfaceService.getInterfacesByIp(ip.toIpv6()).
	// 				stream().
	// 				filter(intf -> intf.connectPoint().deviceId().equals(deviceId)).
	// 				findFirst().isEmpty());
	// }
	@Override
	public String overlayLinkDel(String deviceId1, String ip1, String deviceId2, String ip2, int topologyId) {
		int checkRes = overlayMongoService.cantDelLink(deviceId1, ip1, deviceId2, ip2, topologyId);
		if(checkRes == 1){
			return CLI_FAILED_PREFIX+"There exist overlay routes based on this link,please remove these overlay routes before deleting this link";
		}
		boolean res = overlayMongoService.delOverlayLink(topologyId, DeviceId.deviceId(deviceId1), new OverlayIp(ip1), DeviceId.deviceId(deviceId2), new OverlayIp(ip2));
		if(!res) {
			return CLI_FAILED_PREFIX+"delete failed, or link doesn't exist";
		}

		return CLI_SUCCESS_PREFIX+"deleted link: "+ "[oid1=" + deviceId1 + ", oid2=" + deviceId2 + ", ona1=" + ip1 + ", ona2=" + ip2 + "]";

	}

	@Override
	public String overlayLinkDel(int topologyId) {
		int checkRes = overlayMongoService.cantDelLink(topologyId);
		if(checkRes == 1){
			return CLI_FAILED_PREFIX+"please remove overlay routes in this topo before deleting these links";
		}
		boolean res = overlayMongoService.delOverlayLink(topologyId);
		if(!res) {
			return CLI_FAILED_PREFIX+"delete failed";
		}
		return CLI_SUCCESS_PREFIX+"topo "+topologyId+" link clear";
	}

	@Override
	public String overlayLinkList() {
		StringBuffer sb = new StringBuffer();
		int totalSize = 0;
		Set<Integer> topos = overlayMongoService.getTopoSet();

		for(int topo : topos) {
			sb.append("TopologyId ="+topo +"\r\n");
			List<OverlayLink> links = overlayMongoService.getOverlayLinkByTopoId(topo);
			for(OverlayLink link : links) {
				sb.append(link.toString());
				sb.append("\r\n");
			}
			sb.append("total size for topology " + topo +" is:");
			totalSize += links.size();
			sb.append(links.size());
			sb.append("\r\n\r\n");
		}
		sb.append("total size is:"+ totalSize);
		return sb.toString();
	}

	@Override
	public String overlayLinkList(int topologyId) {
		StringBuffer sb = new StringBuffer();
		sb.append("TopologyId ="+topologyId +"\r\n");
		List<OverlayLink> links = overlayMongoService.getOverlayLinkByTopoId(topologyId);
		for(OverlayLink link : links) {
			sb.append(link.toString());
			sb.append("\r\n");
		}
		sb.append("total size for topology " + topologyId +" is:");
		sb.append(links.size());
		sb.append("\r\n\r\n");
		return sb.toString();
	}

	@Override
	public String overlayRibAdd(String deviceId, String dstNa, String nextHop,int topologyId) {
		DeviceId id = DeviceId.deviceId(deviceId);
		OverlayIp dstIp = new OverlayIp(dstNa);
		OverlayIp nextIp = new OverlayIp(nextHop);
		OverlayRoute oRoute = new OverlayRoute(topologyId, id, dstIp, nextIp);


		int checkRes = ruleSender.sendRoute(id,oRoute);
		
		if (checkRes == 1) {
			return CLI_FAILED_PREFIX+"route with same dstNa exists";
		}
		/**
		 * 需要拓扑中存在节点和link
		 */
		if(checkRes == 2){
			return CLI_FAILED_PREFIX+"node not in this topo";
		}
		if(checkRes == 3){
			return CLI_FAILED_PREFIX+"no link to nextHop ip in this topology";
		}

		return CLI_SUCCESS_PREFIX+"route added";
	}

	@Override
	public String overlayRibDel(String deviceId, String dstNa, String nextHop, int topologyId) {
		DeviceId id = DeviceId.deviceId(deviceId);
		OverlayIp dstIp = new OverlayIp(dstNa);
		OverlayIp nextIp = new OverlayIp(nextHop);

		int checkRes = ruleSender.delRoute(id,new OverlayRoute(topologyId, id, dstIp, nextIp));

		if(checkRes == 1) {
			return CLI_FAILED_PREFIX+"no such rib in topology " + topologyId;
		}

		return CLI_SUCCESS_PREFIX+"route deleted";
	}
	
    /**
     * 删除拓扑路由，数据库中的条目在执行删除任务TopoRouteTask时逐device删除
     * @param topoId
     * @return 返回提示
     */
	@Override
	public String overlayRibDel(int topoId) {
		int checkRes = ruleSender.delRoute(topoId);
		if (checkRes == -1) {
			return CLI_FAILED_PREFIX+"DB write failed";
		}
		return CLI_SUCCESS_PREFIX+"topo "+ topoId + " route deleted";
	}

	@Override
	public String overlayRibList() {
		StringBuilder sb = new StringBuilder();
		Set<Integer> topoList = overlayMongoService.getTopoSet();
		for(int topoId : topoList){
			sb.append(overlayRibList(topoId));
		}
		return sb.toString();
	}

	@Override
	public String overlayRibList(int topoId) {
		StringBuilder sb = new StringBuilder();
		List<OverlayRoute> ribList = overlayMongoService.getOverlayRouteByTopoId(topoId);
		sb.append("TopologyId=").append(topoId).append("\r\n");
		List<OverlayRoute> sortRibList = ribList.stream().sorted(Comparator.comparing(o -> o.getDeviceId().toString()))
				.collect(Collectors.toList());
		for (OverlayRoute rib : sortRibList) {
			sb.append(rib.getDeviceId()).append("\t\t")
					.append(rib.getDstOverlayNa()).append("\t\t")
					.append(rib.getNextHopNa()).append("\t\t")
					.append("\r\n");
		}
		sb.append("total size for topology ").append(topoId).append(" is:").append(ribList.size());
		sb.append("\r\n").append("\r\n");

		return sb.toString();
	}

	@Override
	public String overlayPathCheck(int topoId, String id1, String na1, String id2, String na2) {
		StringBuilder sb = new StringBuilder();
		DeviceId deviceId1 = DeviceId.deviceId(id1);
		DeviceId deviceId2 = DeviceId.deviceId(id2);
		OverlayIp ip1 = new OverlayIp(na1);
		OverlayIp ip2 = new OverlayIp(na2);
		List<OverlayLink> path = getPath(topoId,deviceId1,deviceId2,ip1,ip2);
		if(path.isEmpty()){
			sb.append("no path between these two nodes");
			return sb.toString();
		}
		sb.append("TopologyId=").append(topoId).append("\r\n");
		for (OverlayLink link : path) {
			sb.append(link.getDeviceId1()).append("\t\t")
					.append(link.getDeviceNa1()).append("\t\t")
					.append(link.getDeviceId2()).append("\t\t")
					.append(link.getDeviceNA2()).append("\t\t");
					if(System.currentTimeMillis() - link.getTimeStamp() > TIMEOUT){
						sb.append("link timeout").append("\t\t");
					}else{
						sb.append("link ok").append("\t\t");
					}
					sb.append("\r\n");
		}

		if(path.size() == 100){
			sb.append("the first 100 hop is shown,the path may be incomplete").append("\r\n");
		}else{
			sb.append("total size for path :").append(path.size()).append("\r\n");
		}

		OverlayLink lastHop = path.get(path.size()-1);
		if(!deviceId2.equals(lastHop.getDeviceId1()) && !deviceId2.equals(lastHop.getDeviceId2())){
			sb.append("the last hop isn`t destination. Either somethings wrong with the overlay configuration, or the path length simply exceeds 100.").append("\r\n");
		}
		sb.append("\r\n");

		return sb.toString();
	}

	/**
	 * 根据link和路由配置获取两点间的路径
	 * @param topoId 拓扑
	 * @param from 起始点
	 * @param to 终点
	 * @param firstNa 起始ip
	 * @param extNa 终点ip
	 * @return 两点间的路径，为overlaylink列表
	 */
	private List<OverlayLink> getPath(int topoId, DeviceId from, DeviceId to,OverlayIp firstNa, OverlayIp extNa){
		List<OverlayLink> path = new ArrayList<>();
		DeviceId nextHop = from;
		DeviceId thisHop = null;
		OverlayIp thisHopIp = null;
		OverlayIp nextHopIp = firstNa;
		while(!nextHop.equals(to)){
			thisHop = nextHop;
			thisHopIp = nextHopIp;
			OverlayRoute rib = overlayMongoService.getOverlayRoute(topoId,thisHop,extNa);
			if(rib == null){
				log.error("no rib to destination. thisHop {}",thisHop);
				return path;
			}
			nextHopIp = rib.getNextHopNa();
			OverlayLink link =overlayMongoService.getOverlayLink2NextHop(topoId,thisHop,nextHopIp);
			if(link == null){
				log.error("path link err. no link to nexthop! thisHop {}, rib : {}",thisHop,rib);
				return path;
			}
			path.add(link);
			nextHop = getNextHop(thisHop, link);
			if(nextHop == null){
				log.error("path link err. this hop not in link! thisHop {}, link: {}",thisHop,link);
				return path;
			}
			if(path.size()==100){
				return path;
			}
		}
		return path;
	}

	/**
	 * 根据oevrlaylink获取下一跳设备id
	 * @param thisHop 当前跳设备id
	 * @param link 当前设备与下一跳设备间的link
	 * @return 下一跳设备id
	 */
	private DeviceId getNextHop(DeviceId thisHop, OverlayLink link){
		List<Object> list = new ArrayList<>();
		if(thisHop.equals(link.getDeviceId1())){
			return link.getDeviceId2();
		}
		if(thisHop.equals(link.getDeviceId2())){
			return link.getDeviceId1();
		}
		return null;
	}

	/**
	 *
	 * @param deviceId
	 * @param topoId
	 * @param na1
	 * @param na2
	 */
	private void updateStep3Entry(DeviceId deviceId, int topoId, OverlayIp na1, OverlayIp na2) {
		List<OverlayRoute> overlayRoute = overlayMongoService.getOverlayRoute(topoId, deviceId);
		if (CollectionUtils.isEmpty(overlayRoute)) {
			return;
		}
		for (OverlayRoute route : overlayRoute) {
			OverlayIp dstNa = route.getDstOverlayNa();
			OverlayIp nextHopNa = route.getNextHopNa();
			if(nextHopNa.equals(na1) || nextHopNa.equals(na2)){
				ruleSender.sendRoute(deviceId,route);
			}
		}
	}

}