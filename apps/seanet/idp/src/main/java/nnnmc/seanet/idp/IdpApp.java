package nnnmc.seanet.idp;

import java.util.concurrent.TimeUnit;

import nnnmc.seanet.idp.api.IdpFlowService;
import nnnmc.seanet.idp.cache.IdpResolveCacheRefreshTask;
import nnnmc.seanet.idp.config.IdpConfigServiceImpl;
import nnnmc.seanet.idp.consts.PropertyConst;
import nnnmc.seanet.idp.flow.IdpFlowServiceImpl;
import nnnmc.seanet.idp.pkt.IdpPacketProcessor;
import nnnmc.seanet.idp.resolve.IdpResolveListener;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ConfigService;
import org.onosproject.db.IDatabase;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.task.ScheduleTask;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;

import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;

import static nnnmc.seanet.idp.consts.PropertyConst.*;


@Component(immediate = true,
        property = {
                IDP_SEA_EP_TRY_MAX+":Integer="+IDP_SEA_EP_TRY_MAX_DEFAULT,
                IDP_SEA_EP_TRY_INTV+":Integer="+IDP_SEA_EP_TRY_INTV_DEFAULT,
                IDP_FLOW_SOFT_TIMEOUT+":Integer="+IDP_FLOW_SOFT_TIMEOUT_DEFAULT,
                IDP_SEA_EP_LEVEL+":Integer="+IDP_SEA_EP_LEVEL_DEFAULT,
        })
public class IdpApp {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected TaskExecuteService taskExecuteService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SocketService socketService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService applicationAlarmService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IDatabase iDataBase;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ConfigService configService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowTableIndexService flowTableIndexService;


    private int flowSoftTimeOut = IDP_FLOW_SOFT_TIMEOUT_DEFAULT;
    private int seaepTryIntv = IDP_SEA_EP_TRY_INTV_DEFAULT;
    private int seaepTryMax = IDP_SEA_EP_TRY_MAX_DEFAULT;
    private int seaepLevel = IDP_SEA_EP_LEVEL_DEFAULT;


    private ScheduleTask cacheFlushScheduleTask;
    private IdpPacketProcessor idpPacketProcessor;
    private NodeId local;
    private ApplicationId appId;
    private IdpResolveListener idpResolveListener;

    private final IdpConfigServiceImpl idpConfigServer = IdpConfigServiceImpl.getInstance();



    @Modified
    public void modified(ComponentContext context) {
        idpConfigServer.readComponentConfiguration(context);
    }

    @Activate
    public void activate(ComponentContext context) {
        appId = coreService.registerApplication("org.onosproject.idp");
        componentConfigService.registerProperties(getClass());
        local = clusterService.getLocalNode().id();
        idpConfigServer.init(deviceService,mastershipService);
        IdpFlowService idpFlowService = new IdpFlowServiceImpl(appId, flowRuleService, idpConfigServer, flowTableIndexService,mastershipService);
        // 包监听
        idpPacketProcessor = new IdpPacketProcessor(
                applicationAlarmService,
                idpConfigServer,
                socketService,
                packetService,
                taskExecuteService,
                idpFlowService);
        // 处理pkt_in
        packetService.addProcessor(idpPacketProcessor, PropertyConst.IDP_PKT_PROCESSOR_PRIORITY);

        // 定时查看缓存是否需要更新
        cacheFlushScheduleTask =  taskExecuteService.scheduleAtFixedRate(new IdpResolveCacheRefreshTask(
                idpConfigServer,
                socketService,
                applicationAlarmService,
                taskExecuteService,
                idpFlowService,
                flowRuleService,
                appId
        ), 0, idpConfigServer.getCacheUpdateIntv(), TimeUnit.MILLISECONDS);

        idpResolveListener = new IdpResolveListener(
                idpConfigServer,
                taskExecuteService

        );
        socketService.registerListener(IDP_SOCKET_PORT, idpResolveListener);
        configService.addConfigListener(COMMON_CONFIG_KEY, idpConfigServer);
        idpConfigServer.handleConfig(configService.getConfig(COMMON_CONFIG_KEY));
        log.info("activate done.");
    }


    @Deactivate
    public void deactivate(ComponentContext context) {
        componentConfigService.unregisterProperties(getClass(), false);
        cacheFlushScheduleTask.cancel();
        packetService.removeProcessor(idpPacketProcessor);
        socketService.unRegisterListener(IDP_SOCKET_PORT, idpResolveListener);
        configService.removeConfigListener(COMMON_CONFIG_KEY, idpConfigServer);
        appOffline();
        log.info("deactivate done.");
    }

    private void appOffline(){
        deviceService.getAvailableDevices().forEach(
            device -> {
                if (!mastershipService.isLocalMaster(device.id())){
                    log.info("device:{} offline but localNode:{} is not master.",device.id(),local);
                    return;
                }
                Iterable<FlowEntry> entries = flowRuleService.getFlowEntries(device.id());
                entries.forEach(
                        flowEntry -> {
                            if (flowEntry.type() == FlowRuleType.FLOW_MOD &&
                                    flowEntry.appId() == appId.id()){
                                flowRuleService.removeFlowRules(flowEntry);
                                log.debug("remove flow rule for  entry deviceId:{} flow id:{} table:{}",
                                        flowEntry.deviceId(),
                                        flowEntry.id(),
                                        flowEntry.table()
                                );
                            }
                        }
                );
            }
        );
    }

}
