package nnnmc.seanet.controller.iproute.actions.impl;

import nnnmc.seanet.common.util.CommonUtil;
import nnnmc.seanet.common.util.IpNetUtil;
import nnnmc.seanet.controller.iproute.actions.BasicTableActions;
import nnnmc.seanet.controller.iproute.actions.FlowRuleActions;
import nnnmc.seanet.controller.iproute.util.AppContextUtil;
import nnnmc.seanet.controller.iproute.util.AppFlowRuleBuilder;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.controller.iproute.util.ConfigUtil;
import org.onlab.packet.*;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.ETH_TABLE_ID_DEFAULT;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.IPV4_TABLE_ID_DEFAULT;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.IPV6_TABLE_ID_DEFAULT;

/**
 * @author puhaiyang
 * @since 2023/11/28 11:21
 * PofBasicTableActions
 */
@Service
@Component(immediate = true, service = BasicTableActions.class)
public class PofBasicTableActions implements BasicTableActions {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleActions pofFlowRuleActions;

    private int ethTableId = ETH_TABLE_ID_DEFAULT;
    private int ipv4TableId = IPV4_TABLE_ID_DEFAULT;
    private int ipv6TableId = IPV6_TABLE_ID_DEFAULT;
    private static int localCheckTableId = 64;
    private static int srcTableId = 48;

    /**
     * TODO 待init与交换机流表项切换后，此部分代码调整为addRemoveEthTableEntryV2方法
     */
    @Override
    public void addRemoveEthTableEntry(DeviceId deviceId, int priority, int inPort, MacAddress ethDst,
                                       int vlanId, int gotoTableId, boolean add) {
//        addRemoveEthTableEntryV1(deviceId, priority, inPort, ethDst, vlanId, gotoTableId, add);
        addRemoveEthTableEntryV2(deviceId, priority, inPort, ethDst, vlanId, gotoTableId, add);
    }

    private void addRemoveEthTableEntryV1(DeviceId deviceId, int priority, int inPort, MacAddress ethDst, int vlanId, int gotoTableId, boolean add) {
        log.debug("{} addRemoveEthTableEntry {} {} {} {} {} {} begin,add={}", deviceId, priority, inPort, ethDst, vlanId, gotoTableId, add);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("INPORT", FieldId.INPORT, (0 * 8), (2 * 8), CommonUtil.shortToHex(inPort), "FFFF");

        selector.addOFMatchX("ETH_DST", FieldId.PACKET, (0 * 8), (6 * 8), ethDst.toStringNoColon(), "FFFFFFFFFFFF");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);

        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.LOCAL_ETH_INSBLOCK);
        flowModTreatment.setFlowmetadaLen(3);
        byte vlanFlag;
        if(vlanId == 0){
            vlanFlag = (byte)0x00;
        }else {
            vlanFlag = (byte)0x80;
        }
        flowModTreatment.putByte2FlowMetadata(0, (byte)(vlanFlag | (byte) gotoTableId));
        flowModTreatment.putShort2FlowMetadata(1, (short) vlanId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(ConfigUtil.localEthTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
        if (add) {
            pofFlowRuleActions.applyFlowRules(flowRule);
        } else {
            pofFlowRuleActions.removeFlowRules(flowRule);
        }
        log.debug("------------{} addRemoveEthTableEntry end,flowRule is {},add={}", deviceId, flowRule, add);
    }

    public void addRemoveEthTableEntryV2(DeviceId deviceId, int priority, int inPort, MacAddress ethDst,
                                       int vlanId, int gotoTableId, boolean add) {
        log.debug("{} addRemoveEthTableEntry {} {} {} {} {} {} begin,add={}", deviceId, priority, inPort, ethDst, vlanId, gotoTableId, add);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("INPORT", FieldId.INPORT, (0 * 8), (2 * 8), CommonUtil.shortToHex(inPort), "FFFF");

        selector.addOFMatchX("ETH_DST", FieldId.PACKET, (0 * 8), (6 * 8), ethDst.toStringNoColon(), "FFFFFFFFFFFF");
        //vlanFlag:接口有vlan时为1，否则为0
        if (vlanId == 0) {
            selector.addOFMatchX("VLAN_FLAG", FieldId.PACKET_METADATA, 35, 1, "00", "0F");
            selector.addOFMatchX("VLAN_ID", FieldId.PACKET, (14 * 8 + 4), 12, "0000", "0000");
        } else {
            selector.addOFMatchX("VLAN_FLAG", FieldId.PACKET_METADATA, 35, 1, "01", "0F");
            selector.addOFMatchX("VLAN_ID", FieldId.PACKET, (14 * 8 + 4), 12, CommonUtil.shortToHex(vlanId), "0FFF");
        }

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);

        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.LOCAL_ETH_INSBLOCK);
        flowModTreatment.setFlowmetadaLen(1);
        flowModTreatment.putByte2FlowMetadata(0, (byte)gotoTableId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(ConfigUtil.localEthTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
        if (add) {
            pofFlowRuleActions.applyFlowRules(flowRule);
        } else {
            pofFlowRuleActions.removeFlowRules(flowRule);
        }
        log.debug("------------{} addRemoveEthTableEntry end,flowRule is {},add={}", deviceId, flowRule, add);
    }

    @Override
    public void addRemoveIpv4TableEntry(DeviceId deviceId, int priority, Ip4Prefix ip4Prefix, int flag, boolean add) {
        log.debug("{} addRemoveIpv4TableEntry {} {} {} begin,add={}", deviceId, priority, ip4Prefix, flag, add);
        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IPV4_DST", FieldId.PACKET, (16 * 8), (4 * 8), CommonUtil.bytesToHex(ip4Prefix.address().toOctets()), IpNetUtil.getIpv4Netmask(ip4Prefix.prefixLength()));

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = null;
        if (flag == 1) {
            flowModTreatment = new FlowModTreatment(CommonConstants.IPV4_INSBLOCK);
        }
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(ConfigUtil.ipv4TableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
        if (add) {
            pofFlowRuleActions.applyFlowRules(flowRule);
        } else {
            pofFlowRuleActions.removeFlowRules(flowRule);
        }
        log.debug("{} addIpv4TableEntry end,flowRule is {},add={}", deviceId, flowRule, add);
    }

    @Override
    public void addRemoveLocalIpvTableEntry(DeviceId deviceId, int priority, Ip6Prefix ip6Prefix, long blockCookie, boolean add) {
        log.debug("{} addRemoveLocalIpvTableEntry {} {} {} begin,add:{}", deviceId, priority, ip6Prefix, blockCookie, add);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IPV6_DST", FieldId.PACKET, (24 * 8), (16 * 8), CommonUtil.bytesToHex(ip6Prefix.address().toOctets()), IpNetUtil.getIpv6Netmask(ip6Prefix.prefixLength()));

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(ConfigUtil.localIpTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
        if (add) {
            pofFlowRuleActions.applyFlowRules(flowRule);
        } else {
            pofFlowRuleActions.removeFlowRules(flowRule);
        }
        log.debug("{} addRemoveLocalIpvTableEntry end,flowRule is {}", deviceId, flowRule);
    }

    @Override
    public void addSrcTableEntry(DeviceId deviceId, Integer ispType, IpAddress srcIpv6) {
        //将ispType转为index
        int srcIndex = ispType;
        log.info("addSrcTableEntry,ispType{} srcIpv6:{}", ispType, srcIpv6.toString());

        //得到目标表treatment
        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.SRCV6_INSBLOCK, srcIndex);
        flowModTreatment.setFlowmetadaLen(16);
        //设置srcIp
        flowModTreatment.putBytes2FlowMetadata(0, srcIpv6.getIp6Address().toOctets());
        //生成表项
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(new OFMatchXSelector(), deviceId);
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .withCookie(srcIndex)
                .forDevice(deviceId)
                .forTable(ConfigUtil.srcTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(2500)
                .makePermanent()
                .build();
        //进行表项下发
        pofFlowRuleActions.applyFlowRules(flowRule);
    }

    @Override
    public void removeSrcTableEntry(DeviceId deviceId, Integer ispType, IpAddress srcIpv6) {
        //将ispType转为index
        int srcIndex = ispType;
        log.info("removeSrcTableEntry,ispType{} ", ispType);

        //得到目标表treatment
        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.SRCV6_INSBLOCK, srcIndex);
        flowModTreatment.setFlowmetadaLen(16);
        //设置srcIp
        flowModTreatment.putBytes2FlowMetadata(0, srcIpv6.getIp6Address().toOctets());
        //生成表项
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(new OFMatchXSelector(), deviceId);
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .withCookie(srcIndex)
                .forDevice(deviceId)
                .forTable(srcTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(2500)
                .makePermanent()
                .build();
        //进行表项删除
        pofFlowRuleActions.removeFlowRules(flowRule);
    }

}
