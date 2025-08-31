package nnnmc.seanet.tempflowrule.listener;

import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.controller.util.GetHexStr;
import nnnmc.seanet.controller.util.GetIpNetmask;
import nnnmc.seanet.tempflowrule.builder.FlowRuleBuilder;
import nnnmc.seanet.tempflowrule.initial.PopTableInitial;
import nnnmc.seanet.tempflowrule.util.AppConfig;
import nnnmc.seanet.tempflowrule.util.AppContextUtil;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onlab.packet.IpPrefix;

import java.util.concurrent.ExecutorService;

import static nnnmc.seanet.tempflowrule.OsgiPropertyConstants.BASE_PRIORITY;

public class InternalFlowRuleListener implements FlowRuleListener {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final ExecutorService executor;
    /**
     * 设备接口
     */
    private final DeviceService deviceService;
    private final MastershipService mastershipService;
    private final InterfaceService interfaceService;

    private final FlowRuleCache tableSentCache;
    private final FlowRuleCache tableInstalledCache;
    private final FlowRuleCache instructionBlockSentCache;
    private final FlowRuleCache instructionBlockInstalledCache;
    private final FlowRuleCache flowEntrySentCache;


    private final PopTableInitial popTableInitial;

    private final FlowRuleService flowRuleService;

    private boolean flag;

    public InternalFlowRuleListener(ExecutorService executor, DeviceService deviceService, MastershipService mastershipService,
                                    InterfaceService interfaceService, FlowRuleCache tableSentCache,
                                    FlowRuleCache tableInstalledCache, FlowRuleCache instructionBlockSentCache, FlowRuleCache instructionBlockInstalledCache,
                                    FlowRuleCache flowEntrySentCache, PopTableInitial popTableInitial, FlowRuleService flowRuleService, Boolean flag) {
        this.executor = executor;
        this.deviceService = deviceService;
        this.mastershipService = mastershipService;
        this.interfaceService = interfaceService;
        this.tableSentCache = tableSentCache;
        this.tableInstalledCache = tableInstalledCache;
        this.instructionBlockSentCache = instructionBlockSentCache;
        this.instructionBlockInstalledCache = instructionBlockInstalledCache;
        this.flowEntrySentCache = flowEntrySentCache;
        this.popTableInitial = popTableInitial;
        this.flowRuleService = flowRuleService;
        this.flag = flag;
    }

    public void setFlag(boolean flag) {
        this.flag = flag;
    }

    @Override
    public void event(FlowRuleEvent event) {
        executor.execute(() -> {
            processFlowRuleEvent(event);
        });
    }

    private boolean allPopInstructionBlocksInstalled(DeviceId deviceId) {
        log.debug("allPopInstructionBlocksInstalled, instructionBlockInstalledCache.size({})={}.", deviceId, instructionBlockInstalledCache.size(deviceId));
        //instructionBlockInstalledCache.size(deviceId) == 19

        boolean instructionBlockInstalled = false;

        if (instructionBlockSentCache.size(deviceId) == 0) {
            log.error("instructionBlockSentCache.size(deviceId) == 0!", deviceId);
            return false;
        }

        instructionBlockInstalled = instructionBlockSentCache.contrains(instructionBlockInstalledCache, deviceId);

        return instructionBlockInstalled;
    }


    private boolean allTablesInstalled(DeviceId deviceId) {
        log.debug("allTablesStored, tableInstalledCache.size({})={}.", deviceId, tableInstalledCache.size(deviceId));
        //tableInstalledCache.size(deviceId) == 19

        boolean tableInstalled = false;

        if (tableSentCache.size(deviceId) == 0) {
            log.error("tableSentCache.size(deviceId) == 0!", deviceId);
            return false;
        }

        tableInstalled = tableSentCache.contrains(tableInstalledCache, deviceId);

        return tableInstalled;
    }


    private void processFlowRuleEvent(FlowRuleEvent event) {
        FlowRule rule = event.subject();
        DeviceId deviceId = rule.deviceId();
        if (CheckDevice.checkPof(deviceId)) {
            log.info("init deviceId={}, event.type()={}, rule.type()={}.", deviceId, event.type(), rule.type());
            switch (event.type()) {
                case RULE_ADD_REQUESTED: {
                    if (CheckDevice.checkPof(deviceId)) {
                        NodeId master = mastershipService.getMasterFor(deviceId);
                        if (AppContextUtil.isSameNode(master)) {
                            log.debug("init RULE_ADD_REQUESTED InternalFlowRuleListener deviceId={}, rule.type()={}.", deviceId, rule.type());

                            switch (rule.type()) {
                                case FlowRuleType.INSTRUCTION_BLOCK_MOD: {
                                    if (instructionBlockSentCache.contains(rule)) {
                                        instructionBlockInstalledCache.add(rule);
                                        log.debug("allInitInstructionBlocksInstalled({{})={} For TempFlowRuleApp. ins={}.", deviceId, allPopInstructionBlocksInstalled(deviceId), rule.toString());

                                        if (allPopInstructionBlocksInstalled(deviceId)) {
                                            popTableInitial.initTable(deviceId);
                                            log.info("{} creat tables For TempFlowRuleApp.", deviceId);
                                        }
                                    }
                                }
                                break;

                                case FlowRuleType.TABLE_MOD: {

                                    if (tableSentCache.contains(rule)) {
                                        tableInstalledCache.add(rule);
                                        //下发表项
                                        if (allTablesInstalled(deviceId) && (flowEntrySentCache.size(deviceId) == 0)) {
                                            log.info("{} addIpv4TableEntries For TempFlowRuleApp begin.", deviceId);
                                            addIpv4TableEntries(deviceId);
                                            //匹配srcIp和inPort到网关
                                            addPopTableEntries(deviceId);
                                        }
                                    }
                                    if(flag){
                                        addTempRib(deviceId);
                                    }

                                }
                                default:
                                    break;
                            }
                        }

                    }
                }
                break;

                default:
                    break;
            }
        }
    }

    private void addPopTableEntries(DeviceId deviceId) {
        AppConfig.pop2PeConfigs.forEach(pop2PeConfig -> {
            if (StringUtils.equals(pop2PeConfig.getUri(), deviceId.uri().toString())) {
                //下发表项
                log.info("{} addPopTableEntries begin", deviceId);
                IpAddress srcIp = IpAddress.valueOf(pop2PeConfig.getSrcIp());
                Integer inPort = pop2PeConfig.getInPort();
                log.info("addPopTableEntries srcIp:{} inport:{}", srcIp, inPort);
                //construct selector
                OFMatchXSelector selector = new OFMatchXSelector();
                selector.addOFMatchX("INPORT", FieldId.INPORT, (0 * 8), (2 * 8), GetHexStr.shortToHex(inPort), "FFFF");
                selector.addOFMatchX("IPV4_SRC", FieldId.PACKET, (12 * 8), (4 * 8), GetHexStr.bytesToHex(srcIp.getIp4Address().toOctets()),
                        GetIpNetmask.getIpv4Netmask(32));
                TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
                //construct treatment
                FlowModTreatment flowModTreatment = new FlowModTreatment(FlowRuleBuilder.buildPacketOutInstructionBlock(deviceId, 65532).id().value());
                TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

                FlowRule flowRule = new PofFlowRuleBuilder()
                        .fromApp(AppContextUtil.getAppId())
                        .forDevice(deviceId)
                        .forTable(AppConfig.popTableId)
                        .withTreatment(trafficTreatmentBuilder.build())
                        .withSelector(trafficSelectorBuilder.build())
                        .withPriority(BASE_PRIORITY)
                        .makePermanent()
                        .build();

                flowRuleService.applyFlowRules(flowRule);
                flowEntrySentCache.add(flowRule);

                log.info("{} addPopTableEntries end,flowRule is {}", deviceId, flowRule);

            }
        });
    }

    private void addIpv4TableEntries(DeviceId deviceId) {
        AppConfig.pop2PeConfigs.forEach(pop2PeConfig -> {
            if (StringUtils.equals(pop2PeConfig.getUri(), deviceId.uri().toString())) {
                //下发表项
                log.info("{} addIpv4TablePopEntries {} begin", deviceId);
                IpAddress dstIp = IpAddress.valueOf(pop2PeConfig.getDstIp());
                //construct selector
                OFMatchXSelector selector = new OFMatchXSelector();
                selector.addOFMatchX("IPV4_DST", FieldId.PACKET, (16 * 8), (4 * 8), GetHexStr.bytesToHex(dstIp.getIp4Address().toOctets()), GetIpNetmask.getIpv4Netmask(32));
                TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);

                //construct treatment
                FlowModTreatment flowModTreatment = new FlowModTreatment(FlowRuleBuilder.buildGotoTableInstructionBlock(deviceId, AppConfig.popTableId).id().value());
                TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);


                FlowRule flowRule = new PofFlowRuleBuilder()
                        .fromApp(AppContextUtil.getAppId())
                        .forDevice(deviceId)
                        .forTable(4)
                        .withTreatment(trafficTreatmentBuilder.build())
                        .withSelector(trafficSelectorBuilder.build())
                        .withPriority(BASE_PRIORITY)
                        .makePermanent()
                        .build();

                flowRuleService.applyFlowRules(flowRule);
                flowEntrySentCache.add(flowRule);

                log.info("{} addIpv4TablePopEntries end,flowRule is {}", deviceId, flowRule);
            }
        });
    }

    private void addTempRibEntry(DeviceId deviceId, String net, String nextMac, String gatewayMac, String interfaceMac, int port) {
        //insblock
        FlowRule forwardInstructionBlockForGatewayIPv6 = FlowRuleBuilder.buildForwardInstructionBlockForGatewayIPv6(deviceId, nextMac, gatewayMac, interfaceMac, port);
        flowRuleService.applyFlowRules(forwardInstructionBlockForGatewayIPv6);

        //entry
        int tableId = 60;
        IpPrefix prefix = IpPrefix.valueOf(net);


        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IPV6_DST", FieldId.PACKET, (24 * 8), (16 * 8), GetHexStr.bytesToHex(prefix.getIp6Prefix().address().toOctets()), GetIpNetmask.getIpv6Netmask(prefix.prefixLength()));

        long blockCookie = forwardInstructionBlockForGatewayIPv6.id().value();
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);


        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(60)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(3016)
                .makePermanent()
                .build();
        log.info("--------------------{} submitPof flowRule {}, blockCookie:{} end", deviceId, flowRule, blockCookie);

        flowRuleService.applyFlowRules(flowRule);
    }

    public void addTempRib(DeviceId deviceId) {
        if(deviceId.toString().equals("pof:0000000000001f87")){
            addTempRibEntry(deviceId, "240e::/16", "00005e000101", "a42305807410", "a42305807405", 4);
            addTempRibEntry(deviceId, "2400::/16", "00005e000101", "a42305807410", "a42305807404", 4);
        }
    }

}
