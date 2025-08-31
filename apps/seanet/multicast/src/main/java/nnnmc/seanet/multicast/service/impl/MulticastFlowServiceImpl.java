package nnnmc.seanet.multicast.service.impl;

import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.dao.MulticastFlowDao;
import nnnmc.seanet.multicast.dao.impl.MulticastFlowDaoImpl;
import nnnmc.seanet.multicast.service.MulticastFlowService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.utils.AppContextUtil;
import nnnmc.seanet.multicast.utils.CommonUtil;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.onlab.packet.Ip6Address;
import org.onosproject.core.ApplicationId;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;


public class MulticastFlowServiceImpl implements MulticastFlowService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    protected FlowRuleService flowRuleService;
    protected FlowTableIndexService flowTableIndexService;
    protected ApplicationId appId;

    private final MulticastService multicastService;
    protected MulticastFlowDao multicastFlowDao;

    public MulticastFlowServiceImpl(FlowRuleService flowRuleService, FlowTableIndexService flowTableIndexService) {
        this.flowRuleService = flowRuleService;
        this.flowTableIndexService = flowTableIndexService;
        this.appId = AppContextUtil.getAppId();
        this.multicastService = MulticastServiceImpl.getInstance();
        this.multicastFlowDao = MulticastFlowDaoImpl.getInstance();
    }

    @Override
    public void removeAllEntries(DeviceId deviceId) {
        log.info("device({}) remove all flowRules", deviceId);
        removeTable2ByDevice(deviceId);
        removeOldFlowRules(deviceId);
    }

    // add or remove data1 entry
    @Override
    public FlowRule addOrRemoveData1Entry(Command command, DeviceId deviceId, boolean isLittleNode, MulticastSeaIdInfo seaIdInfo) {
        if (Objects.isNull(seaIdInfo.getSeaId())) {
            log.error("seaId({})", Objects.isNull(seaIdInfo.getSeaId()));
            return null;
        }
        if (command != Command.REMOVE && !multicastService.isDeviceReady(deviceId)) {
            log.warn("device {} is not ready, command:{}", deviceId, command);
            return null;
        }

        OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("IrA_Type", FieldId.PACKET_METADATA, PACKETMETADATA_IRA_TYPE_OFFSET, PACKETMETADATA_IRA_TYPE_LEN, "03", "0F");
        selector.addOFMatchX("DST_SEAID", FieldId.PACKET, DST_SEAID_OFFSET, DST_SEAID_LEN, seaIdInfo.getSeaId().getSeaIdStr(), SEAID_FULL_MASK);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector, deviceId);

        long blockCookie = CommonConstants.SEAID_INSBLOCK;

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);
        enableBytesCount(flowModTreatment);

        if (command != Command.REMOVE) {
            byte[] flowMetadata = buildFlowMetadata(deviceId, isLittleNode, seaIdInfo.getDownStreamInfos());
            flowModTreatment.setFlowmetadaLen(FLOWMETADATA_TABLE25_LEN);
            flowModTreatment.putBytes2FlowMetadata(0, flowMetadata);
        }

        trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(SEA_ID_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(PRIORITY_DEFAULT_MULTICASTDATA)
                // .makeStored(false)
                .makePermanent()
                .build();

        if (log.isInfoEnabled()) {
            log.info("{} {}, blockId:{}, {} table:{}, rule:{}", deviceId, seaIdInfo.getSeaId(), blockCookie, command,
                    flowRule.table(), flowRule.id().toString());
        }
        applyFlowRule(command, flowRule);
        return flowRule;
    }

    private void applyFlowRule(Command command, FlowRule flowRule) {
        if (command == Command.ADD || command == Command.UPDATE) {
            flowRuleService.applyFlowRules(flowRule);
        } else if (command == Command.REMOVE) {
            flowRuleService.removeFlowRules(flowRule);
        }
    }

    private byte[] buildFlowMetadata(DeviceId deviceId, boolean isLittleNode, Map<MulticastNode, MulticastDownStream> downStreamInfos) {
        byte[] bytes = new byte[FLOWMETADATA_TABLE25_LEN];
        bytes[FLOWMETADATA_ACTION_OFFSET] = CommonConstants.SEAID_TABLE_MULTICAST_INS_OFFSET;

        fillIndex(bytes, deviceId, isLittleNode, downStreamInfos);
        return bytes;
    }

    private void fillIndex(byte[] bytes, DeviceId deviceId, boolean isLittleNode, Map<MulticastNode, MulticastDownStream> downStreamInfos) {
        if (MapUtils.isEmpty(downStreamInfos)) {
            bytes[FLOWMETADATA_NUM_OFFSET] = getJumpNum(0);
            return;
        }
        boolean dupToGateway = isLittleNode;
        int ipNum = 0;
        Ip6Address localIp = null;
        Device.ISPType isp = null;
        for (MulticastDownStream downStream : downStreamInfos.values()) {
            MulticastNode downStreamNode = downStream.getDownStreamNode();
            boolean isGateway = downStreamNode.isPort();
            isp = multicastService.getIsp(deviceId, downStream.getLocalIp(), isLittleNode);
            localIp = downStream.getLocalIp();
            if (isGateway) {
                dupToGateway = true;
                continue;
            }
            if (Objects.equals(isp, Device.ISPType.CHINA_DEFAULT)) {
                isp = multicastService.getIsp(downStreamNode.getIpValue());
            }
            ipNum = fillIndex(bytes, deviceId, ipNum, downStreamNode.getIpValue(), isp);
        }
        if (dupToGateway) {
            localIp = Objects.nonNull(localIp) && !localIp.isZero() ? localIp : multicastService.getLocalIp(deviceId);

            if (localIp.isZero()) {
                log.warn("cannot find ip for {}", deviceId);
            } else {
                ipNum = fillIndex(bytes, deviceId, ipNum, localIp, isp);
            }
        }
        // 跳过的指令数
        bytes[FLOWMETADATA_NUM_OFFSET] = getJumpNum(ipNum);
    }

    private int fillIndex(byte[] bytes, DeviceId deviceId, int ipNum, Ip6Address dstIp, Device.ISPType isp) {
        long table2Index = getTable2Index(deviceId, dstIp, isp);
        if (!checkIndexRange(table2Index)) {
            log.error("get index error, result:{}, {}, {}, {}", table2Index, deviceId, dstIp, isp);
            return ipNum;
        }
        copyBytes(bytes, FLOWMETADATA_INDEX_OFFSET + ipNum * FLOWMETADATA_INDEX_BYTES, CommonUtil.toByteArray((short) table2Index));
        ipNum++;
        return ipNum;
    }

    private static void copyBytes(byte[] dst, int offset, byte[] src) {
        System.arraycopy(src, 0, dst, offset, src.length);
    }

    private static byte getJumpNum(int num) {
        return (byte) (MulticastConstant.MULTICAST_MAX_DOWNSTREAM_NUM + 1 - num);
    }

    // add or remove data2 entry
    @Override
    public FlowRule addOrRemoveData2Entry(Command command, DeviceId deviceId, Long index, int isp, Ip6Address ip) {
        log.debug("command:{},device:{},index:{},isp:{},ip:{}", command, deviceId, index, isp, ip);

        boolean deviceReady = multicastService.isDeviceReady(deviceId);
        if (command != Command.REMOVE && !deviceReady) {
            log.warn("device {} is not ready, command:{}", deviceId, command);
            return null;
        }
        long blockCookie = CommonConstants.IP_CHANGE_INSBLOCK;

        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie, index.intValue());
        flowModTreatment.setFlowmetadaLen(FLOWMETADATA_TABLE30_LEN);
        flowModTreatment.putBytes2FlowMetadata(0, ip.toOctets());
        flowModTreatment.putByte2FlowMetadata(Ip6Address.BYTE_LENGTH, (byte) isp);

        OFMatchXSelector selector = new OFMatchXSelector();
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .withCookie(index)
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(IP_CHANGE_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(PRIORITY_DEFAULT_MULTICASTDATA)
                // .makeStored(false)
                .makePermanent()
                .build();

        log.info("{},blockId:{}, {}({}, {}) {} tableId:{}", deviceId, blockCookie, ip, index, isp, command, flowRule.table());
        applyFlowRule(command, flowRule);
        return flowRule;
    }

    private void enableBytesCount(ExtensionTreatment extensionTreatment) {
        if (extensionTreatment instanceof FlowModTreatment) {
            FlowModTreatment treatment = ((FlowModTreatment) extensionTreatment);
            treatment.enableFlag(OFModFlags.FlowModFlags.NO_PKT_COUNTS)
                    .disableFlag(OFModFlags.FlowModFlags.SEND_FLOW_REM)
                    .disableFlag(OFModFlags.FlowModFlags.NO_BYT_COUNTS);
            return;
        }
        if (extensionTreatment instanceof TableModTreatment) {
            TableModTreatment treatment = ((TableModTreatment) extensionTreatment);
            treatment.enableFlag(OFModFlags.TableModFlags.NO_PKT_COUNTS)
                    .disableFlag(OFModFlags.TableModFlags.NO_BYT_COUNTS);
        }
    }

    private void removeOldFlowRules(DeviceId deviceId) {
        Iterable<FlowEntry> flowEntries = flowRuleService.getFlowEntries(deviceId);
        if (Objects.isNull(flowEntries)) {
            return;
        }
        try {
            for (FlowEntry flowEntry : flowEntries) {
                if (!AppContextUtil.isCurrentApp(flowEntry.appId())) {
                    continue;
                }
                applyFlowRule(Command.REMOVE, flowEntry);
                log.debug("removeOldFlowRules {} removeFlowRules {}!", deviceId, flowEntry);
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    private long getTable2Index(DeviceId deviceId, Ip6Address ip, Device.ISPType ispType) {
        Optional<Pair<Long, Integer>> indexAndIsp = multicastFlowDao.getTable2Index(deviceId, ip);

        long index;
        if (indexAndIsp.isEmpty()) {
            index = flowTableIndexService.getNextAvaliableIndex(deviceId, MulticastFlowServiceImpl.IP_CHANGE_TABLE_ID,
                    IP_CHANGE_TABLE_INDEX_MIN, IP_CHANGE_TABLE_INDEX_MAX);
            if (!checkIndexRange(index)) {
                return index;
            }
            log.info("{} no ip({}) in table2,add index({},isp:{})", deviceId, ip, index, ispType);

            addOrRemoveData2Entry(Command.ADD, deviceId, index, ispType.typeCode(), ip);
            multicastFlowDao.addTable2Index(index, deviceId, ip, ispType);
        } else {
            index = indexAndIsp.get().getLeft();
            Integer oriIsp = indexAndIsp.get().getRight();
            if (Objects.equals(ispType.typeCode(), oriIsp)) {
                log.info("{} {} {} exist index {}", deviceId, ip, ispType, index);
            } else {
                log.info("{} {} {} update isp from {} to {}", deviceId, ip, index, oriIsp, ispType);
                addOrRemoveData2Entry(Command.UPDATE, deviceId, index, ispType.typeCode(), ip);
                multicastFlowDao.addTable2Index(index, deviceId, ip, ispType);
            }
        }

        return index;
    }

    private boolean checkIndexRange(Long index) {
        if (Objects.isNull(index)) {
            return false;
        }
        return index >= IP_CHANGE_TABLE_INDEX_MIN && index <= IP_CHANGE_TABLE_INDEX_MAX;
    }

    // IP改变，index不变
    @Override
    public long updateTable2Ip(DeviceId deviceId, Ip6Address oldIp, Ip6Address newIp) {
        Optional<Pair<Long, Integer>> indexAndIspOpt = multicastFlowDao.getTable2Index(deviceId, oldIp);

        if (indexAndIspOpt.isEmpty()) {
            log.info("not exist entry, when {} update ip from {} to {}", deviceId, oldIp, newIp);
            return -1;
        }
        Pair<Long, Integer> indexAndIsp = indexAndIspOpt.get();
        Long index = indexAndIsp.getLeft();
        int isp = indexAndIsp.getRight();
        // update table2 entry
        multicastFlowDao.removeTable2Ip(deviceId, oldIp);
        if (newIp.isZero()) {
            addOrRemoveData2Entry(Command.REMOVE, deviceId, index, isp, newIp);
        } else {
            addOrRemoveData2Entry(Command.UPDATE, deviceId, index, isp, newIp);
            multicastFlowDao.addTable2Index(index, deviceId, newIp, isp);
        }
        return index;
    }

    // 设备下线，删除IP和表项
    @Override
    public long removeTable2Ip(DeviceId deviceId, Ip6Address ip) {
        Optional<Pair<Long, Integer>> indexAndIspOpt = multicastFlowDao.getTable2Index(deviceId, ip);

        if (indexAndIspOpt.isEmpty()) {
            return -1;
        }
        Pair<Long, Integer> indexAndIsp = indexAndIspOpt.get();
        Long index = indexAndIsp.getLeft();
        int isp = indexAndIsp.getRight();
        addOrRemoveData2Entry(Command.REMOVE, deviceId, index, isp, ip);
        multicastFlowDao.removeTable2Ip(deviceId, ip);
        return 0;
    }

    @Override
    public boolean removeTable2ByDevice(DeviceId deviceId) {
        multicastFlowDao.removeTable2Ip(deviceId);
        return true;
    }
}