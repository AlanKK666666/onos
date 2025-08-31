package nnnmc.seanet.highrel;

import nnnmc.seanet.controller.util.GetHexStr;
import nnnmc.seanet.highrel.bean.AppConfig;
import nnnmc.seanet.highrel.listener.HighRelFlowRuleListener;
import nnnmc.seanet.highrel.processor.HighRelProcessor;
import nnnmc.seanet.highrel.util.AppContextUtil;
import nnnmc.seanet.highrel.util.PacketInfo;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.floodlightpof.protocol.OFFlowFailed;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMovePacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetField;
import org.onosproject.floodlightpof.protocol.instruction.OutPutType;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.*;
import org.onosproject.net.packet.DefaultInboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.pof.*;

import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.Optional;

import static nnnmc.seanet.highrel.HighRelApp.APP_NAME;
import static nnnmc.seanet.highrel.util.HighRelCommon.*;

/**
 * @author fany
 * @since 2024/01/17
 **/
@RunWith(EasyMockRunner.class)
public class HighRelTest {

    @Test
    public void helloTest() {
        String deviceIdStr = "pof:0000000000000001";
        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
    }

    /*public static String deviceIdStr = "pof:0000000000000001";
    public static long port = 6643L;
    public static long hrlReceiveIns = 6111124677469891292L;
    public static long hrlSendIns = -2999137495447993013L;

    public static byte[] dstip = new byte[] {0x70, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x40, 0x00, 0x01};
    public static byte[] rsip = new byte[] {0x70, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x3f, 0x00, 0x02};

    @Mock(type = MockType.NICE)
    protected FlowRuleService flowRuleService;
    @Mock(type = MockType.NICE)
    protected DeviceService deviceService;
    @Mock(type = MockType.NICE)
    protected ApplicationAlarmService appAlarmService;

    protected AppContext appContext;
    protected HighRelEntryService highRelEntryService;
    private HighRelProcessor highRelProcessor;
    private HighRelFlowRuleListener highRelFlowRuleListener;

    @Before
    public void before() {
        appContext = new AppContext();
        highRelEntryService = new HighRelEntryService(flowRuleService, appContext);

        highRelProcessor = new HighRelProcessor(appContext, flowRuleService);

        highRelFlowRuleListener = new HighRelFlowRuleListener(appAlarmService);
    }

    *//**
     * 测试高可靠指令块下发情况
     * 下发指令块前已经存在指令块
     *//*
    @Test
    public void testHighRelInsBlock() {
        // 8550542361588435191
        appContext.setHrlReceiveInsBlockMod(getTestInstructionBlockModTreatment("00", "11"));
        // 8684956480125852155
        appContext.setHrlSendInsBlockMod(getTestInstructionBlockModTreatment("22", "33"));

        initMock();

        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        highRelEntryService.applyHighRelBlock(deviceId);
    }

    *//**
     * 测试高可靠指令块下发情况
     * 下发指令块前不存在指令块
     *//*
    @Test
    public void testHighRelInsBlock2() {
        initMock();

        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        // Send cookies -2456137495447993013
        // Receive cookies 6510124677469891292
        highRelEntryService.applyHighRelBlock(deviceId);
    }

    *//**
     * 测试从13或58表pktin高可靠包的处理
     *//*
    @Test
    public void testHighRelEntry() {
        InboundPacket inboundPacket = getInboundPacket(deviceIdStr, HRL_RECEIVE_TABLE_ID, PacketInfo.highRelPacketBytes);
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));

        Class<?> highRelProcessorClass = highRelProcessor.getClass();
        try {
            Method privateMethod = highRelProcessorClass.getDeclaredMethod("processPkt", InboundPacket.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelProcessor, inboundPacket);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    *//**
     * 测试从13或58表pktin高可靠包的处理（含VLAN和PPPoE）
     *//*
    @Test
    public void testHighRelEntryVlan() {
        InboundPacket inboundPacket = getInboundPacket(deviceIdStr, HRL_SEND_TABLE_ID, PacketInfo.highRelPacketBytesVlan);
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));

        Class<?> highRelProcessorClass = highRelProcessor.getClass();
        try {
            Method privateMethod = highRelProcessorClass.getDeclaredMethod("processPkt", InboundPacket.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelProcessor, inboundPacket);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    *//**
     * 测试不是从13、58表pktin高可靠包的处理
     *//*
    @Test
    public void testHighRelEntryErrorTable() {
        InboundPacket inboundPacket = getInboundPacket(deviceIdStr, 10, PacketInfo.highRelPacketBytes);
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));

        Class<?> highRelProcessorClass = highRelProcessor.getClass();
        try {
            Method privateMethod = highRelProcessorClass.getDeclaredMethod("processPkt", InboundPacket.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelProcessor, inboundPacket);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    *//**
     * 测试从13、58 pktin的非v6包的处理
     *//*
    @Test
    public void testNotV6Packet() {
        InboundPacket inboundPacket = getInboundPacket(deviceIdStr, HRL_RECEIVE_TABLE_ID, PacketInfo.highRelPacketBytesErr1);
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));

        Class<?> highRelProcessorClass = highRelProcessor.getClass();
        try {
            Method privateMethod = highRelProcessorClass.getDeclaredMethod("processPkt", InboundPacket.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelProcessor, inboundPacket);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    *//**
     * 测试从13、58 pktin的非idp包的处理
     *//*
    @Test
    public void testNotIdpPacket() {
        InboundPacket inboundPacket = getInboundPacket(deviceIdStr, HRL_RECEIVE_TABLE_ID, PacketInfo.highRelPacketBytesErr2);
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));

        Class<?> highRelProcessorClass = highRelProcessor.getClass();
        try {
            Method privateMethod = highRelProcessorClass.getDeclaredMethod("processPkt", InboundPacket.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelProcessor, inboundPacket);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    *//**
     * 测试从13、58 pktin的非SEADP, SEAUP, SEASP包的处理
     *//*
    @Test
    public void testNotSeaPacket() {
        InboundPacket inboundPacket = getInboundPacket(deviceIdStr, HRL_RECEIVE_TABLE_ID, PacketInfo.highRelPacketBytesErr3);
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));

        Class<?> highRelProcessorClass = highRelProcessor.getClass();
        try {
            Method privateMethod = highRelProcessorClass.getDeclaredMethod("processPkt", InboundPacket.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelProcessor, inboundPacket);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    *//**
     * 测试从13、58 pktin的非高可靠包的处理
     *//*
    @Test
    public void testNotRflag() {
        InboundPacket inboundPacket = getInboundPacket(deviceIdStr, HRL_RECEIVE_TABLE_ID, PacketInfo.highRelPacketBytesErr4);
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));

        Class<?> highRelProcessorClass = highRelProcessor.getClass();
        try {
            Method privateMethod = highRelProcessorClass.getDeclaredMethod("processPkt", InboundPacket.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelProcessor, inboundPacket);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    *//**
     * 测试表项下发失败
     *//*
    @Test
    public void testEntryFailed() {
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));
        AppConfig.setHighRelIdleTime(10);
        AppContextUtil.setAppId(new DefaultApplicationId(2, APP_NAME), NodeId.nodeId("aaa"));

        FlowRule flowRule = getFlowRule(HRL_RECEIVE_TABLE_ID, DeviceId.deviceId(deviceIdStr), rsip, dstip);
        assert flowRule != null;
        DefaultFlowEntry defaultFlowEntry = new DefaultFlowEntry(flowRule, OFFlowFailed.FlowModFailedCode.UNKNOWN.ordinal(), 1);
        FlowRuleEvent flowRuleEvent = new FlowRuleEvent(FlowRuleEvent.Type.RULE_FAILED, defaultFlowEntry);

        Class<?> highRelFlowRuleListenerClass = highRelFlowRuleListener.getClass();
        try {
            Method privateMethod = highRelFlowRuleListenerClass.getDeclaredMethod("processFlowRuleEvent", FlowRuleEvent.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelFlowRuleListener, flowRuleEvent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    *//**
     * 测试表满
     *//*
    @Test
    public void testEntryFull() {
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));
        AppConfig.setHighRelIdleTime(10);
        AppContextUtil.setAppId(new DefaultApplicationId(2, APP_NAME), NodeId.nodeId("aaa"));

        FlowRule flowRule = getFlowRule(HRL_RECEIVE_TABLE_ID, DeviceId.deviceId(deviceIdStr), rsip, dstip);
        assert flowRule != null;
        DefaultFlowEntry defaultFlowEntry = new DefaultFlowEntry(flowRule, OFFlowFailed.FlowModFailedCode.TABLE_FULL.ordinal(), 1);
        FlowRuleEvent flowRuleEvent = new FlowRuleEvent(FlowRuleEvent.Type.RULE_FAILED, defaultFlowEntry);

        Class<?> highRelFlowRuleListenerClass = highRelFlowRuleListener.getClass();
        try {
            Method privateMethod = highRelFlowRuleListenerClass.getDeclaredMethod("processFlowRuleEvent", FlowRuleEvent.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelFlowRuleListener, flowRuleEvent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    *//**
     * 测试高可靠表项删除
     *//*
    @Test
    public void testEntryRemove() {
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));
        AppConfig.setHighRelIdleTime(10);
        AppContextUtil.setAppId(new DefaultApplicationId(2, APP_NAME), NodeId.nodeId("aaa"));

        FlowRule flowRule = getFlowRule(HRL_SEND_TABLE_ID, DeviceId.deviceId(deviceIdStr), rsip, dstip);
        assert flowRule != null;
        DefaultFlowEntry defaultFlowEntry = new DefaultFlowEntry(flowRule, OFFlowFailed.FlowModFailedCode.UNKNOWN.ordinal(), 1);
        FlowRuleEvent flowRuleEvent = new FlowRuleEvent(FlowRuleEvent.Type.RULE_REMOVED, defaultFlowEntry);

        Class<?> highRelFlowRuleListenerClass = highRelFlowRuleListener.getClass();
        try {
            Method privateMethod = highRelFlowRuleListenerClass.getDeclaredMethod("processFlowRuleEvent", FlowRuleEvent.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelFlowRuleListener, flowRuleEvent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    *//**
     * 测试非高可靠表项删除
     *//*
    @Test
    public void testEntryRemoveNotHighRel() {
        appContext.setHrlReceiveIns(FlowId.valueOf(hrlReceiveIns));
        appContext.setHrlSendIns(FlowId.valueOf(hrlSendIns));
        AppConfig.setHighRelIdleTime(10);
        AppContextUtil.setAppId(new DefaultApplicationId(2, APP_NAME), NodeId.nodeId("aaa"));

        FlowRule flowRule = getFlowRule(45, DeviceId.deviceId(deviceIdStr), rsip, dstip);
        assert flowRule != null;
        DefaultFlowEntry defaultFlowEntry = new DefaultFlowEntry(flowRule, OFFlowFailed.FlowModFailedCode.UNKNOWN.ordinal(), 1);
        FlowRuleEvent flowRuleEvent = new FlowRuleEvent(FlowRuleEvent.Type.RULE_REMOVED, defaultFlowEntry);

        Class<?> highRelFlowRuleListenerClass = highRelFlowRuleListener.getClass();
        try {
            Method privateMethod = highRelFlowRuleListenerClass.getDeclaredMethod("processFlowRuleEvent", FlowRuleEvent.class);
            privateMethod.setAccessible(true);
            privateMethod.invoke(highRelFlowRuleListener, flowRuleEvent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initMock() {
        EasyMock.expect(appAlarmService.sendAlarm(EasyMock.anyObject())).andAnswer(() -> true).anyTimes();
        flowRuleService.applyFlowRules(EasyMock.anyObject());

        EasyMock.verify();
        EasyMock.replay(deviceService, flowRuleService);
    }

    private InboundPacket getInboundPacket(String deviceId, int tableId, byte[] highRelPacketBytes) {
        ConnectPoint receivedFrom = new ConnectPoint(DeviceId.deviceId(deviceId), PortNumber.portNumber(port));
        Ethernet ethernet = new Ethernet();
        ByteBuffer byteBuffer = ByteBuffer.wrap(highRelPacketBytes);
        Optional<Long> cookie = Optional.of(111L);
        Optional<TableId> table = Optional.of(IndexTableId.of(tableId));
        Optional<byte[]> metadata = Optional.of(new byte[]{1,2,3});
        return new DefaultInboundPacket(receivedFrom, ethernet, byteBuffer, cookie, table, metadata);
    }

    *//**
     * 仅仅生成测试指令块，无实际含义
     *//*
    private InstructionBlockModTreatment getTestInstructionBlockModTreatment(String value, String value2) {
        InstructionBlockModTreatment insBlockMod = new InstructionBlockModTreatment();
        insBlockMod.addInstruction(new OFInstructionMovePacketOffset(0, V6_HEADER_LEN));
        insBlockMod.addInstruction(new OFInstructionMovePacketOffset(0, new OFMatch20(FieldId.PACKET_METADATA, HRL_PACKET_METADATA_IDP_OFFSET, HRL_PACKET_METADATA_IDP_OFFSET_LEN)));
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, HRL_AFTER_IDP_RST_OFFSET, HRL_PACKET_RST_LEN), value));
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, HRL_PACKET_METADATA_R_FLAG_TABLE_FLAG_OFFSET, HRL_PACKET_METADATA_R_FLAG_TABLE_FLAG_LEN), value2));
        insBlockMod.addInstruction(new OFInstructionOutput(OutPutType.OUTM, HE_SHM));
        insBlockMod.addInstruction(new OFInstructionOutput(OutPutType.OUTP, new OFMatch20(FieldId.PACKET_METADATA, HRL_PACKET_METADATA_OUT_PORT_OFFSET, HRL_PACKET_METADATA_OUT_PORT_LEN)));
        return insBlockMod;
    }

    *//**
     * 仅仅生成测试表项，无实际含义
     *//*
    private FlowRule getFlowRule(int tableId, DeviceId deviceId, byte[] rsip, byte[] dstip) {
        OFMatchXSelector selector = new OFMatchXSelector();
        int flowMetaDataLenTmp;

        FlowId hrlIns;
        if(tableId == HRL_SEND_TABLE_ID) {
            hrlIns = appContext.getHrlSendIns();
            flowMetaDataLenTmp = HRL_SEND_FLOW_META_DATA_LEN;

            selector.addOFMatchX("RSIP", FieldId.PACKET_METADATA, HRL_PACKET_METADATA_LOCAL_IP, HRL_IPV6_BIT_LEN, GetHexStr.bytesToHex(rsip), V6_FULL_MASK);
            selector.addOFMatchX("dstIp", FieldId.PACKET_METADATA, HRL_PACKET_METADATA_NEXT_IP, HRL_IPV6_BIT_LEN, GetHexStr.bytesToHex(dstip), V6_FULL_MASK);
        } else if (tableId == HRL_RECEIVE_TABLE_ID) {
            hrlIns = appContext.getHrlReceiveIns();
            flowMetaDataLenTmp = HRL_RECEIVE_FLOW_META_DATA_LEN;

            selector.addOFMatchX("RSIP", FieldId.PACKET_METADATA, HRL_PACKET_METADATA_LOCAL_IP, HRL_IPV6_BIT_LEN, GetHexStr.bytesToHex(rsip), V6_FULL_MASK);
            selector.addOFMatchX("dstIp", FieldId.PACKET, HRL_DST_IP_OFFSET, HRL_IPV6_BIT_LEN, GetHexStr.bytesToHex(dstip), V6_FULL_MASK);
        } else {
            hrlIns = appContext.getHrlReceiveIns();
            flowMetaDataLenTmp = HRL_RECEIVE_FLOW_META_DATA_LEN;

            selector.addOFMatchX("RSIP", FieldId.PACKET_METADATA, HRL_PACKET_METADATA_LOCAL_IP, HRL_IPV6_BIT_LEN, GetHexStr.bytesToHex(rsip), V6_FULL_MASK);
        }

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector, deviceId);

        // construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(hrlIns.value());
        flowModTreatment.setFlowmetadaLen(flowMetaDataLenTmp);
        byte[] flowMetaDataTmp = new byte[flowMetaDataLenTmp];
        flowModTreatment.putBytes2FlowMetadata(0, flowMetaDataTmp);
        trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

        int idleTime = AppConfig.getHighRelIdleTime();

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .withIdleTimeout(idleTime)
                .withPriority(3000)
                .build();

        return flowRule;
    }*/

}
