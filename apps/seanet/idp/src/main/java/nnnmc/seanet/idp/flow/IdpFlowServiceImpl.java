package nnnmc.seanet.idp.flow;

import nnnmc.seanet.idp.api.IdpConfigService;
import nnnmc.seanet.idp.api.IdpFlowService;
import nnnmc.seanet.idp.cache.IdpResolveResultObject;
import nnnmc.seanet.idp.consts.PropertyConst;
import org.onlab.packet.IpAddress;
import org.onosproject.core.ApplicationId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.util.Set;

/**
 *
 * 对查询回来的解析下发流表
 *
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpFlowServiceImpl implements IdpFlowService {
    private final Logger log = LoggerFactory.getLogger(IdpFlowServiceImpl.class);

    private final FlowRuleService flowRuleService;
    private final ApplicationId appId;
    private final IdpConfigService idpConfigServer;
    private final FlowTableIndexService flowTableIndexService;
    private final MastershipService mastershipService;


    public IdpFlowServiceImpl(
            ApplicationId appId,
            FlowRuleService flowRuleService,
            IdpConfigService idpConfigServer,
            FlowTableIndexService flowTableIndexService,
            MastershipService mastershipService
    ){
        this.flowRuleService = flowRuleService;
        this.appId =appId;
        this.idpConfigServer =idpConfigServer;
        this.flowTableIndexService =flowTableIndexService;
        this.mastershipService =mastershipService;
    }

    @Override
    public void applyFlow(DeviceId deviceId, IdpResolveResultObject idpResolveResultObject){
        if (!mastershipService.isLocalMaster(deviceId)){
            log.error("local is not master:{}",deviceId);
            return;
        }
        Integer index = idpResolveResultObject.getIndex(deviceId,flowTableIndexService);
        FlowRule table30Entry = IdpFlowRuleHelper.getTable30Entry(this.appId,deviceId,idpResolveResultObject.getIpAddress(),index, idpConfigServer.getFlowSoftTimeOut());
        log.info("apply device:{}  replace flowRule seaId:{} IP:{} entry id:{} table:{}",
                deviceId,
                idpResolveResultObject.getSeaId(),
                idpResolveResultObject.getIpAddress(),
                table30Entry.id(),
                table30Entry.table());
        flowRuleService.applyFlowRules(table30Entry);
        // 下发具体的流表
        FlowRule table25Entry = IdpFlowRuleHelper.getTable25Entry(
                this.appId,
                deviceId,
                idpResolveResultObject.getSeaId(),
                index,
                idpConfigServer.getFlowSoftTimeOut()
        );
        log.info("apply device:{}  replace flowRule SEAID:{} IP:{} entry id:{} table:{}",
                deviceId,
                idpResolveResultObject.getSeaId(),
                idpResolveResultObject.getIpAddress(),
                table25Entry.id(),
                table25Entry.table());
        flowRuleService.applyFlowRules(table25Entry);
    }
    /**
     * 先不记录seaId和index的映射关系，直接让25表更新就行了，30表会自动超时
     */
    @Override
    public void flushFlow(String seaId,IdpResolveResultObject idpResolveResultObject){
        Set<DeviceId> deviceIds = idpConfigServer.getPofDevices();
        for(DeviceId deviceId:deviceIds){
            applyFlow(deviceId,idpResolveResultObject);
        }
    }
}
