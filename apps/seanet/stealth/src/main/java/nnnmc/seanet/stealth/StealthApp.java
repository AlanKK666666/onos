package nnnmc.seanet.stealth;


import java.util.*;
import java.util.concurrent.TimeUnit;

import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.stealth.api.StealthConfigService;

import nnnmc.seanet.stealth.api.StealthDaoService;
import nnnmc.seanet.stealth.api.StealthFlowRuleService;
import nnnmc.seanet.stealth.config.StealthConfigListener;
import nnnmc.seanet.stealth.config.StealthConfigServerImpl;

import nnnmc.seanet.stealth.db.StealthDao;
import nnnmc.seanet.stealth.db.StealthDaoServiceImpl;
import nnnmc.seanet.stealth.device.StealthDeviceServiceImpl;
import nnnmc.seanet.stealth.flow.StealthFlowRuleListener;
import nnnmc.seanet.stealth.flow.StealthFlowRuleServiceImpl;
import nnnmc.seanet.stealth.resolve.*;
import nnnmc.seanet.stealth.resolve.StealthRateQueryTask;
import nnnmc.seanet.stealth.device.StealthDeviceListener;
import nnnmc.seanet.stealth.device.StealthInterfaceListener;

import org.onlab.packet.IpAddress;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ConfigProperty;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.db.IKeyValueStore;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import org.onosproject.task.TaskExecuteService;
import org.onosproject.task.ScheduleTask;
import org.onosproject.net.socket.SocketService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.db.IDatabase;

import static nnnmc.seanet.stealth.consts.StealthPropertyConst.*;


/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
@Component(immediate = true,
    property = {
        STEALTH_SEA_EP_TTL+":Integer="+STEALTH_SEA_EP_TTL_DEFAULT,
        STEALTH_SEA_EP_TRY_MAX+":Integer="+STEALTH_SEA_EP_TRY_MAX_DEFAULT,
        STEALTH_SEA_EP_INTV+":Integer="+STEALTH_SEA_EP_INTV_DEFAULT,
        STEALTH_NEXT_NODE_UPDATE_INTV+":Integer="+STEALTH_NEXT_NODE_UPDATE_INTV_DEFAULT,
        STEALTH_SEA_EP_LEVEL+":Integer="+STEALTH_SEA_EP_LEVEL_DEFAULT,
    })
public class StealthApp {
  public final Logger log = LoggerFactory.getLogger(getClass());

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
  protected TaskExecuteService taskExecuteService;


  @Reference(cardinality = ReferenceCardinality.MANDATORY)
  protected SocketService socketService;

  @Reference(cardinality = ReferenceCardinality.MANDATORY)
  protected InterfaceService interfaceService;

  @Reference(cardinality = ReferenceCardinality.MANDATORY)
  protected ApplicationAlarmService applicationAlarmService;

  @Reference(cardinality = ReferenceCardinality.MANDATORY)
  protected IDatabase iDataBase;

  @Reference(cardinality = ReferenceCardinality.MANDATORY)
  protected FlowTableIndexService flowTableIndexService;

  @Reference(cardinality = ReferenceCardinality.MANDATORY)
  protected ConfigService configService;

  @Reference(cardinality = ReferenceCardinality.MANDATORY)
  protected IKeyValueStore keyValueStore;

  public ApplicationId appId;
  public NodeId local;


  private  StealthRateQueryTask stealthRateQueryTask;
  private  ScheduleTask scheduleTaskForFlow;

  private InterfaceListener interfaceListener;
  private StealthDeviceListener deviceListener;
  private StealthFlowRuleListener deviceFlowTableListener;
  private StealthResolveListener covertTransResolveListener;
  private StealthConfigListener stealthConfigListener;
  private StealthConfigService stealthConfigService;
  private StealthFlowRuleService stealthFlowRuleService ;

  private int seaepTTL = STEALTH_SEA_EP_TTL_DEFAULT;
  private int seaepTryMax = STEALTH_SEA_EP_TRY_MAX_DEFAULT;
  private int seaepTryIntv = STEALTH_SEA_EP_INTV_DEFAULT;

  private int srcIndex = SRC_INDEX_DEFAULT;
  private int seaepLevel = STEALTH_SEA_EP_LEVEL_DEFAULT;
  private int nextNodeUpdateIntv = STEALTH_NEXT_NODE_UPDATE_INTV_DEFAULT;


  private void nextNodeUpdateIntvUpdate(Integer intv){
    // 更新定时任务
    scheduleTaskForFlow.cancel();
    scheduleTaskForFlow =  taskExecuteService.scheduleAtFixedRate(
      stealthRateQueryTask,
      0,
            intv,
      TimeUnit.MILLISECONDS);
  }


  @Modified
  public void modified(ComponentContext context) {
    log.info("onos cfg modified");
    Set<ConfigProperty> propertySet =  componentConfigService.getProperties(StealthApp.class.getName());
    HashMap<String, String> hashmap = new HashMap<>();
    propertySet.forEach(p -> {
      hashmap.put(p.name(), p.value());
    });
    Dictionary<String, String> properties = new Hashtable<>(hashmap);
    stealthConfigService.readComponentConfiguration(properties, this::nextNodeUpdateIntvUpdate);
  }

  @Activate
  public void activate(ComponentContext context) {
    log.info("activate start.");
    appId = coreService.registerApplication(STEALTH_COMPONENT_NAME);
    local = clusterService.getLocalNode().id();
    stealthFlowRuleService = new StealthFlowRuleServiceImpl(flowRuleService, appId,local, mastershipService, interfaceService,deviceService);
    stealthConfigService = StealthConfigServerImpl.getStealthConfigServer(
            interfaceService,
            deviceService,
            taskExecuteService,
            applicationAlarmService,
            socketService,
            stealthFlowRuleService,
            clusterService,
            configService
    );


    // 添加监听
    addListener();

    log.info("activate done.");
  }

  private void appOnline(){
    log.info("stealth app online start");
    StealthDaoService daoService = new StealthDaoServiceImpl(iDataBase);
    List<StealthDao> historyList = daoService.queryAll();
    log.info("history devices info:{} ", historyList.toString());
    Set<String> seaIds = stealthConfigService.getSeaIds();
    log.info("current SeaIds:{} ", seaIds);
    // 设备有变化，地址有变化，SeaId有变化都需要注销历史设备
    // 注销操作只有leader才处理
    if (!historyList.isEmpty() && clusterService.isLocalLeader()){
      historyList.forEach(
              (obj -> {
                // 如果已经没有数据了直接删除
                if (obj.getIpAddressSet().isEmpty()){
                  log.info("history seaId :{} ip is empty delete it.", obj.getSeaId());
                  daoService.delete(obj.getSeaId());
                  return;
                }
                // 当前没有配置历史中的seaId,直接注销
                if (!seaIds.contains(obj.getSeaId())){
                  log.info("current seaIds not contain seaId:{} delete it.",obj.getSeaId());
                  String oldSeaId = obj.getSeaId();
                  obj.getIpAddressSet().forEach(
                          ipAddress -> {
                            taskExecuteService.schedule(new StealthResolveTask(
                                    taskExecuteService,
                                    applicationAlarmService,
                                    socketService,
                                    stealthConfigService,
                                    new StealthResolveContext(
                                            stealthConfigService.getSeaepLevel() == 1 ? StealthResolveMsgHelper.ResolveEnhance1TypeUnReg: StealthResolveMsgHelper.ResolveTypeUnReg,
                                            oldSeaId, ipAddress)
                            ));
                          }
                  );
                }
              })
      );
    }
    // 给当前的所有的配置了的设备，下发20表
    for (String seaId: seaIds){
      stealthConfigService.getStealthConfDevices(seaId)
              .stream()
              .filter(deviceService::isAvailable)
              .filter(deviceId ->  deviceService.getDevice(deviceId) != null && deviceService.getDevice(deviceId).isTableReady())
              .filter(DeviceUtil::isPof)
              .filter(mastershipService::isLocalMaster)
              .forEach(
              (deviceId)->{
                stealthFlowRuleService.applyEntryTable20(deviceId,stealthConfigService.getStealthConfigBySeaId(seaId));
                // 应该在下发30的时候下发
                // stealthFlowRuleService.applyEntryTable25(deviceId,stealthConfigService.getStealthConfigBySeaId(seaId));
              }
      );
    }
    log.info("stealth app online done.");
  }
  private void appOffline() {
    log.info("app offline");
    // 提前清理所有的表项
    stealthConfigService.getAvailablePofDevices().stream().filter(mastershipService::isLocalMaster).forEach(
            stealthFlowRuleService::offlineDevice
    );
    // 下线所有

    for (Map.Entry<String, Set<IpAddress>> entry : StealthResolveServiceImpl.SEA_ID_IP_MAP.entrySet()) {
      String localSeaId = entry.getKey();
      Set<IpAddress> ipAddresses = entry.getValue();
      log.info("offline seaId {} ips:{}" ,localSeaId,ipAddresses);
      for (IpAddress ipAddress:ipAddresses){
        taskExecuteService.schedule(new StealthResolveTask(
                taskExecuteService,
                applicationAlarmService,
                socketService,
                stealthConfigService,
                new StealthResolveContext(StealthResolveMsgHelper.ResolveTypeUnReg,localSeaId, ipAddress)
        ));
      }
    }
  }

  @Deactivate
  public void deactivate(ComponentContext context) {
    // 不在重复下发
    StealthResolveTask.setDeactivate();
    // 关闭定时解析
    stealthRateQueryTask.stop();
    // 取消注册
    appOffline();
    removeListener();
    // 移除redis的监听
    log.info("deactivate");
  }

  public void removeListener(){
    componentConfigService.unregisterProperties(getClass(), false);
    deviceService.removeListener(deviceListener);
    interfaceService.removeListener(interfaceListener);
    covertTransResolveListener.clean();
    socketService.unRegisterListener(SOCKET_PORT, covertTransResolveListener);
    // 流表
    flowRuleService.removeListener(deviceFlowTableListener);
    // 关闭定时任务
    scheduleTaskForFlow.cancel();
    // 取消配置寄文件监听
    configService.removeConfigListener(STEALTH_CONFIG_KEY, stealthConfigListener);
    configService.removeConfigListener(STEALTH_CONFIG_COMMON_KEY, stealthConfigListener);
  }

  private void addListener(){
    // 注册配置
    componentConfigService.registerProperties(getClass());
    // 监听配置文件
    stealthConfigListener = StealthConfigListener.createStealthConfigListener(stealthConfigService);

    // 读取配置文件
    configService.addConfigListener(STEALTH_CONFIG_KEY, stealthConfigListener);
    configService.addConfigListener(STEALTH_CONFIG_COMMON_KEY, stealthConfigListener);

    // 初始化读取配置文件信息
    //    stealthConfigListener.onConfigChange(configService.getConfig(STEALTH_CONFIG_KEY));

    // 解析监听
    covertTransResolveListener = StealthResolveListener.getInstance(
            stealthConfigService,
            taskExecuteService,
            new StealthResolveServiceImpl(
                    stealthConfigService,
                    deviceService,
                    stealthFlowRuleService,
                    new StealthDaoServiceImpl(iDataBase),
                    taskExecuteService,
                    applicationAlarmService,
                    socketService,
                    mastershipService
            )
    );

    socketService.registerListener(SOCKET_PORT, covertTransResolveListener);

    // 设备的监听
    deviceListener = new StealthDeviceListener(
            deviceService,
            new StealthDeviceServiceImpl(stealthConfigService, stealthFlowRuleService),
            taskExecuteService,
            stealthConfigService,
            mastershipService
    );
    deviceService.addListener(deviceListener);

    // interface 监听
    interfaceListener = new StealthInterfaceListener(
            mastershipService,
            local,
            taskExecuteService
            );
    interfaceService.addListener(interfaceListener);

    // 流表的监听
    deviceFlowTableListener = new StealthFlowRuleListener(
            appId);
    flowRuleService.addListener(deviceFlowTableListener);

    // 定时触发解析
    stealthRateQueryTask = StealthRateQueryTask.getInstance(
            taskExecuteService,
            applicationAlarmService,
            socketService,
            stealthConfigService,
            appId,
            flowRuleService
    );
    // 定时查看流表的下发是否成功并下发解析查询请求
    scheduleTaskForFlow =  taskExecuteService.scheduleAtFixedRate(
            stealthRateQueryTask,
            0,
            stealthConfigService.getNodeUpdateIntv(),
            TimeUnit.MILLISECONDS);

    appOnline();
  }
}