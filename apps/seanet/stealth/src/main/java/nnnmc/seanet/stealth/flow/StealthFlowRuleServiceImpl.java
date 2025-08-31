package nnnmc.seanet.stealth.flow;


import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.stealth.config.StealthConfigObject;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.*;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.pof.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import nnnmc.seanet.stealth.consts.StealthPropertyConst;
import nnnmc.seanet.stealth.api.StealthFlowRuleService;

import java.util.*;
import java.util.stream.Collectors;

/**
 *
 * 处理表项和指令相关
 *
 * @author liqiang
 * @date 2023/11/22
 *
 **/
public class StealthFlowRuleServiceImpl implements StealthFlowRuleService{
  private static final Logger log = LoggerFactory.getLogger(StealthFlowRuleServiceImpl.class);
  private final FlowRuleService flowRuleService;
  private final ApplicationId appId;
  private final NodeId local;
  private final MastershipService mastershipService;
  private final InterfaceService interfaceService;
  private final DeviceService deviceService;


  public StealthFlowRuleServiceImpl(
          FlowRuleService flowRuleService,
          ApplicationId appId,
          NodeId local,
          MastershipService mastershipService,
          InterfaceService interfaceService,
          DeviceService deviceService
  ) {
    this.flowRuleService = flowRuleService;
    this.appId = appId;
    this.local = local;
    this.mastershipService = mastershipService;
    this.interfaceService = interfaceService;
    this.deviceService = deviceService;
  }

  private Set<IpAddress> getDeviceIps(DeviceId deviceId){
    return  interfaceService.getInterfacesByDeviceId(deviceId).stream()
            .map(Interface::ipAddressesList)
            .filter(CollectionUtils::isNotEmpty)
            .flatMap(Collection::stream)
            .filter(intfIp -> Objects.nonNull(intfIp.ipAddress()) && intfIp.ipAddress().isIp6())
            .map(intfIp -> intfIp.ipAddress().getIp6Address())
            .collect(Collectors.toSet());
  }

  private void deleteFlowRule(int tableId, DeviceId deviceId){
    log.debug("delete table:{} device:{}",tableId, deviceId);
    for (FlowEntry flowEntry : flowRuleService.getFlowEntriesById(appId)) {
      if (flowEntry.type() == FlowRuleType.FLOW_MOD && ((IndexTableId)(flowEntry.table())).id() == tableId){
        DeviceId flowDeviceId = flowEntry.deviceId();
        if (deviceId.equals(flowDeviceId) && mastershipService.isLocalMaster(deviceId)){
          log.debug("delete device:{} table:{} entry:{}",flowEntry.deviceId(), flowEntry.table(),flowEntry.id());
          flowRuleService.removeFlowRules(flowEntry);
        }
      }
    }
  }

  @Override
  public void applyEntryTable20(DeviceId deviceId, StealthConfigObject stealthConfigObject) {
    if (!mastershipService.isLocalMaster(deviceId)){
      log.warn("local nodeId:{} is not master do not apply flow",local);
      return;
    }
    FlowRule stealthTable20Entry = StealthEntryHelper.getStealthTable20Entry(appId,deviceId,stealthConfigObject);
    log.debug("----- apply entry  cookie :{} table:{} device:{} -----", stealthTable20Entry.id(), stealthTable20Entry.table(), deviceId);
    flowRuleService.applyFlowRules(stealthTable20Entry);
  }

  @Override
  public void applyEntryTable25(DeviceId deviceId, StealthConfigObject stealthConfigObject) {
    if (!mastershipService.isLocalMaster(deviceId)){
      log.warn("local nodeId:{} is not master do not apply flow",local);
      return;
    }
    if (stealthConfigObject.getIps().size() < 2){
      log.info("seaId:{} ip:{} size less than 2 do not apply table 25.",stealthConfigObject.getSeaId(),stealthConfigObject.getIps());
      return;
    }
    // 下发新的表项以前删除旧的
    deleteFlowRule(StealthPropertyConst.SEA_ID_TABLE_ID, deviceId);
    FlowRule table25Entry = StealthEntryHelper.getStealthTable25Entry(appId,deviceId, stealthConfigObject);
    log.debug("apply entry  cookie :{} table:{} device:{} ", table25Entry.id(), table25Entry.table(), deviceId);
    flowRuleService.applyFlowRules(table25Entry);
  }

  @Override
  public void applyEntryTable30(DeviceId deviceId, StealthConfigObject stealthConfigObject) {
    if (!mastershipService.isLocalMaster(deviceId)){
      log.warn("local nodeId:{} is not master do not apply flow",local);
      return;
    }
    Set<IpAddress> deviceIps = getDeviceIps(deviceId);
    log.debug("device:{} ips:{}",deviceId, deviceIps);
    Set<IpAddress> ipAddressSet = new HashSet<>(stealthConfigObject.getIps());
    log.debug("ipSets:{}",ipAddressSet);
    ipAddressSet.removeAll(deviceIps);
    if (ipAddressSet.size() == 0){
      log.error("device:{} apply table 30 flow rule fail because the size of nextNode ips is zero.",deviceId);
      return;
    }
    // 下发新的表项以前删除旧的
    deleteFlowRule(StealthPropertyConst.IP_CHANGE_TABLE_ID, deviceId);
    List<FlowRule> applyRuleList = new ArrayList<>();
    // 先下发30号表
    int index = 0;
    boolean stop = false;
    while (!stop) {
      // 需要排除自己的ip
      for (IpAddress tmpAddress : ipAddressSet) {
        if (index >= stealthConfigObject.getNextNodeNum()) {
          stop = true;
          break;
        }

        FlowRule tmpFlowRule = StealthEntryHelper.getStealthTable30Entry(
                appId,
                deviceId,
                tmpAddress,
                StealthPropertyConst.STEALTH_IP_CHANGE_TABLE_INDEX_OFFSET+index
        );
        applyRuleList.add(tmpFlowRule);
        index++;
      }
    }
    applyRuleList.forEach(
            (tmpFlowRule) ->{
              log.debug("apply entry  cookie :{} table:{} device:{} ", tmpFlowRule.id(), tmpFlowRule.table(), deviceId);
            }
    );
    flowRuleService.applyFlowRules(applyRuleList.toArray(new FlowRule[0]));
  }

  /**
   * 解析响应的内容有了变化这里需要更新一下对应seaId下的所有设备
   * 主要更新30表来更新集合内容
   * @param stealthConfigObject 对应的配置对象
   */
  @Override
  public void nextNodeSetUpdate(StealthConfigObject stealthConfigObject){
    // 获取所有的设备来执行更新
    // 如果下一跳只有一个了则需要删除表项
    if (stealthConfigObject.getIps().size()<2){
      log.debug("seaId:{} ip:{} size lee than 2", stealthConfigObject.getSeaId(), stealthConfigObject.getIps());
      stealthConfigObject.getDeviceIds().forEach(
        deviceId -> {
          deleteFlowRule(StealthPropertyConst.SEA_ID_TABLE_ID, deviceId);
          deleteFlowRule(StealthPropertyConst.IP_CHANGE_TABLE_ID, deviceId);
          log.debug("get ip size lee than 2 delete device:{} table:{} and {}", deviceId, StealthPropertyConst.SEA_ID_TABLE_ID, StealthPropertyConst.IP_CHANGE_TABLE_ID);
        }
      );
      return;
    }
    stealthConfigObject.getDeviceIds().stream()
            .filter(deviceId -> deviceService.getDevice(deviceId) != null )
            .filter(deviceService::isAvailable)
            .filter(DeviceUtil::isPof)
            .filter(deviceId->deviceService.getDevice(deviceId).isTableReady())
            .filter(mastershipService::isLocalMaster)
            .forEach(deviceId -> {
              applyEntryTable25(deviceId, stealthConfigObject);
              applyEntryTable30(deviceId, stealthConfigObject);}
    );
  }

  /**
   * 一定需要更新20号表，因为不管哪一个参数更新都需要更新20
   * 如果是下一跳数量更新就需要更新三个表
   * @param stealthConfigObject 配置对象
   * @param nextNodeNumUpdate  下一跳是否更新
   */
  @Override
  public void configUpdate(StealthConfigObject stealthConfigObject, boolean nextNodeNumUpdate){
    stealthConfigObject.getDeviceIds()
            .stream()
            .filter(deviceId -> deviceService.getDevice(deviceId) != null )
            .filter(deviceService::isAvailable)
            .filter(DeviceUtil::isPof)
            .filter(deviceId->deviceService.getDevice(deviceId).isTableReady())
            .filter(mastershipService::isLocalMaster)
            .forEach(
            deviceId -> {
              applyEntryTable20(deviceId, stealthConfigObject);
              if (nextNodeNumUpdate){
                // 如果数量不够的话应该是不存在25表项的，因为会在解析回来以后自动处理这个看是添加或者删除,这里确保25存在
                if (stealthConfigObject.getIps().size() >= 2){
                  applyEntryTable25(deviceId, stealthConfigObject);
                }
                applyEntryTable30(deviceId, stealthConfigObject);
              }
            }
    );
  }
  @Override
  public void offlineDevice(DeviceId deviceId) {
    if (!mastershipService.isLocalMaster(deviceId)){
      log.info("device:{} offline but localNode:{} is not master.",deviceId,local);
      return;
    }
    log.info("offline device:{}",deviceId);
    flowRuleService.getFlowEntriesById(appId).forEach(
            flowEntry -> {
              if (flowEntry.type() == FlowRuleType.FLOW_MOD &&
                      deviceId.equals(flowEntry.deviceId())){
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
}