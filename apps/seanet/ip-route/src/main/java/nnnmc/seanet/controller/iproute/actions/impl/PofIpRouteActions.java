package nnnmc.seanet.controller.iproute.actions.impl;

import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.common.util.CommonUtil;
import nnnmc.seanet.controller.iproute.actions.FlowRuleActions;
import nnnmc.seanet.controller.iproute.actions.IpRouteActions;
import nnnmc.seanet.controller.iproute.bean.IpRoute;
import nnnmc.seanet.controller.iproute.util.AppContextUtil;
import nnnmc.seanet.controller.iproute.util.AppFlowRuleBuilder;
import nnnmc.seanet.controller.iproute.util.ConfigUtil;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpPrefix;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDrop;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * @author puhaiyang
 * @since 2023/11/14 15:21
 * PofIpRouteActions
 */
@Service
@Component(immediate = true, service = IpRouteActions.class)
public class PofIpRouteActions implements IpRouteActions {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleActions pofFlowRuleActions;

    @Override
    public void applyNeighbourFlowRule(IpRoute ipRoute) {
        log.info("neighbourTableId :{} index:{}", ipRoute.gotoNeighbourSourceTableId(), ipRoute.getNeighborIndex());
        //生成arp表的转发表项
        FlowModTreatment forwardFlowModTreatment = buildForwardFlowModTreatment(ipRoute.getDeviceId(), ipRoute, Math.toIntExact(ipRoute.getNeighborIndex()));
        //指定空的匹配域
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(new OFMatchXSelector(), ipRoute.getDeviceId());
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(forwardFlowModTreatment, ipRoute.getDeviceId());

        FlowRule flowRule = new PofFlowRuleBuilder()
                .withCookie(ipRoute.getNeighborIndex())
                .fromApp(AppContextUtil.getAppId())
                .forDevice(ipRoute.getDeviceId())
                .forTable(ipRoute.gotoNeighbourTableId())
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(ipRoute.getPriority())
                //非软超时
//                .makePermanent()
                //软超时
                .makeTemporary(ConfigUtil.neighbourTemporarySeconds)
                .build();
        //进行表项下发
        pofFlowRuleActions.applyFlowRuleWithoutDBCheck(flowRule);
    }

    @Override
    public void applyGotoNeighbourTableIndexFlowMod(IpRoute ipRoute) {
        log.info("ipRoute:{} gotoNeighbourSourceTableId:{}, arpIndex:{}, gotoNeighbourTableId:{}", ipRoute.toString(), ipRoute.gotoNeighbourSourceTableId(), ipRoute.getNeighborIndex(), ipRoute.gotoNeighbourTableId());
        //得到目标表treatment
        FlowRule gotoNeighbourFlowRule = buildGotoNeighbourTableFlowRule(ipRoute, ipRoute.getDeviceId(), ipRoute.gotoNeighbourSourceTableId());
        //进行表项下发
        applyFlowRules(gotoNeighbourFlowRule, FlowRuleType.FLOW_MOD);
    }

    private static FlowRule buildGotoNeighbourTableFlowRule(IpRoute ipRoute, DeviceId deviceId, int index) {
        FlowModTreatment gotoDstTableTreatment;
        if(ipRoute.isIpv6()){
            gotoDstTableTreatment = new FlowModTreatment(CommonConstants.IPV6_LPM_INSBLOCK);
        }else{
            gotoDstTableTreatment = new FlowModTreatment(CommonConstants.IPV4_LPM_INSBLOCK);
        }
        gotoDstTableTreatment.setFlowmetadaLen(3);

        gotoDstTableTreatment.putBytes2FlowMetadata(0, CommonUtil.shortToBytesArray(ipRoute.getNeighborIndex().shortValue()));
        gotoDstTableTreatment.putByte2FlowMetadata(2,(byte)0x00);
        //生成表项
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(ipRoute.getSelector(), ipRoute.getDeviceId());
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(gotoDstTableTreatment, ipRoute.getDeviceId());

        return new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(index)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(ipRoute.getPriority())
                .makePermanent()
                .build();
    }

    @Override
    public void applyLpmDropFlowRule(IpRoute ipRoute) {
        FlowRule dropFlowEntry = buildDropFlowEntry(ipRoute.getDeviceId(), ipRoute.getSelector(), ipRoute.lpmTableId(), ipRoute);
        //进行下发
        applyFlowRules(dropFlowEntry, FlowRuleType.FLOW_MOD);
    }

    private FlowRule buildDropFlowEntry(DeviceId deviceId, OFMatchXSelector selector, int tableId,IpRoute ipRoute) {
        //with drop
        long cookie;
        if(ipRoute.isIpv6()){
            cookie = CommonConstants.IPV6_LPM_INSBLOCK;
        }else{
            cookie = CommonConstants.IPV4_LPM_INSBLOCK;
        }

        FlowModTreatment flowModTreatment = new FlowModTreatment(cookie);

        flowModTreatment.setFlowmetadaLen(3);
        flowModTreatment.putByte2FlowMetadata(2,(byte)0x01);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);

        return new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(tableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(IpRoute.flowRulePriority())
                .makePermanent()
                .build();
    }

    @Override
    public void applyWithdrawHost(DeviceId deviceId, IpRoute ipRoute) {
        //construct selector
        OFMatchXSelector selector = ipRoute.getSelector();
        long cookie;
        if(ipRoute.isIpv6()){
            cookie = CommonConstants.IPV6_LPM_INSBLOCK;
        }else{
            cookie = CommonConstants.IPV4_LPM_INSBLOCK;
        }

        FlowModTreatment flowModTreatment = new FlowModTreatment(cookie);
        flowModTreatment.setFlowmetadaLen(3);
        flowModTreatment.putByte2FlowMetadata(2,(byte)0x02);
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(ipRoute.hostTableId())
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(ipRoute.getPriority())
                .makePermanent()
                .build();
        //进行删除
        pofFlowRuleActions.removeFlowRulesIfExist(flowRule);
    }

    @Override
    public void applyWithdrawLpm(DeviceId deviceId, IpRoute ipRoute) {
        //construct selector
        OFMatchXSelector selector = ipRoute.getSelector();
        long cookie;
        if(ipRoute.isIpv6()){
            cookie = CommonConstants.IPV6_LPM_INSBLOCK;
        }else{
            cookie = CommonConstants.IPV4_LPM_INSBLOCK;
        }
        FlowModTreatment flowModTreatment = new FlowModTreatment(cookie);
        flowModTreatment.setFlowmetadaLen(3);
        flowModTreatment.putByte2FlowMetadata(2,(byte)0x02);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(ipRoute.lpmTableId())
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(ipRoute.getPriority())
                .makePermanent()
                .build();
        //进行下发
        applyFlowRules(flowRule, FlowRuleType.FLOW_REMOVED);
    }

    @Override
    public void applyWithdrawNeighbor(DeviceId deviceId, IpRoute ipRoute) {
        log.debug("withdrawNeighbor,deviceId={},ipRoute={}", deviceId, ipRoute);
        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        long cookie;
        if(ipRoute.isIpv6()){
            cookie = CommonConstants.IPV6_NEIGH_INSBLOCK;
        }else{
            cookie = CommonConstants.IPV4_NEIGH_INSBLOCK;
        }

        // 删除线性表的表项时指令块的cookie必须填一个存在的值，且必须指定index
        FlowModTreatment flowModTreatment = new FlowModTreatment(cookie,ipRoute.getNeighborIndex());
        flowModTreatment.setFlowmetadaLen(3);
        flowModTreatment.putByte2FlowMetadata(2,(byte)0x02);
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .withCookie(ipRoute.getNeighborIndex())
                .forDevice(deviceId)
                .forTable(ipRoute.neighbourTableId())
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(ipRoute.getPriority())
                .makePermanent()
                .build();
        // 删除flowRule
        pofFlowRuleActions.removeFlowRulesIfExist(flowRule);
    }

    @Override
    public void applyFlowRuleIfNecessary(List<FlowRule> flowRuleList) {
        pofFlowRuleActions.applyFlowRuleIfNecessary(flowRuleList);
    }

    @Override
    public void applyWithdrawDirectRouteLpm(DeviceId deviceId, InterfaceIpAddress intfIp, boolean install) {
        IpRoute ipRoute = IpRoute.valueOf(deviceId, intfIp.subnetAddress());

        long cookie;
        if(ipRoute.isIpv6()){
            cookie = CommonConstants.IPV6_LPM_INSBLOCK;
        }else{
            cookie = CommonConstants.IPV4_LPM_INSBLOCK;
        }

        //construct selector
        OFMatchXSelector selector = ipRoute.getSelector();
        //packetIn
        FlowModTreatment flowModTreatment = new FlowModTreatment(cookie);
        flowModTreatment.setFlowmetadaLen(3);
        flowModTreatment.putByte2FlowMetadata(2,(byte)0x02);
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(ipRoute.lpmTableId())
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(ipRoute.getPriority())
                .makePermanent()
                .build();
        //进行下发
        if (install) {
            applyFlowRules(flowRule, FlowRuleType.FLOW_MOD);
        } else {
            applyFlowRules(flowRule, FlowRuleType.FLOW_REMOVED);
        }
    }

    @Override
    public void applyWithdrawDirectRouteLpm(DeviceId deviceId, IpPrefix ipPrefix, boolean install) {
        IpRoute ipRoute = IpRoute.valueOf(deviceId, ipPrefix);

        long cookie;
        if(ipRoute.isIpv6()){
            cookie = CommonConstants.IPV6_LPM_INSBLOCK;
        }else{
            cookie = CommonConstants.IPV4_LPM_INSBLOCK;
        }

        //construct selector
        OFMatchXSelector selector = ipRoute.getSelector();
        //packetIn
        FlowModTreatment flowModTreatment = new FlowModTreatment(cookie);
        flowModTreatment.setFlowmetadaLen(3);
        flowModTreatment.putByte2FlowMetadata(2,(byte)0x02);
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(ipRoute.lpmTableId())
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(ipRoute.getPriority())
                .makePermanent()
                .build();
        //进行下发
        if (install) {
            applyFlowRules(flowRule, FlowRuleType.FLOW_MOD);
        } else {
            applyFlowRules(flowRule, FlowRuleType.FLOW_REMOVED);
        }
    }

    /**
     * 发下FlowRule
     *
     * @param flowRule     flowRule
     * @param flowRuleType 类型<br>
     *                     <p>
     *                     支持类型：<br>
     *                     指令块：FlowRuleType.INSTRUCTION_BLOCK_MOD<br>
     *                     表项：FlowRuleType.FLOW_MOD
     *                     </p>
     */
    private void applyFlowRules(FlowRule flowRule, short flowRuleType) {
        if (FlowRuleType.INSTRUCTION_BLOCK_MOD == flowRuleType) {
            //指令块
            pofFlowRuleActions.applyFlowRules(flowRule);
        } else if (FlowRuleType.FLOW_MOD == flowRuleType) {
            //表项
            pofFlowRuleActions.applyFlowRules(flowRule);
        } else if (FlowRuleType.FLOW_REMOVED == flowRuleType) {
            //remove flowRules
            pofFlowRuleActions.removeFlowRules(flowRule);
        } else {
            throw new IllegalArgumentException("unSupport flowRuleType:" + flowRuleType);
        }
    }

    /**
     * 创建表项，指导转发规则
     */
    public FlowModTreatment buildForwardFlowModTreatment(DeviceId deviceId, IpRoute ipRoute, int arpIndex) {
        return AppFlowRuleBuilder.buildForwardFlowModTreatment(deviceId, ipRoute.getDstPrefix(), ipRoute.getNextHopHostId().mac(),
                ipRoute.getEgressPortId(), ipRoute.isDefaultRouting(), arpIndex);
    }
}
