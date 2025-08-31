package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import nnnmc.seanet.multicast.tool.TestHelper;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.easymock.TestSubject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.db.IDatabase;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.task.TaskExecuteService;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(EasyMockRunner.class)
public class MultiIspTest {
    Ip6Address edgeIpDx = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address edgeIpYd = Ip6Address.valueOf("240e:e9:b804:4::22:1");
    Ip6Address edgeIpLt = Ip6Address.valueOf("240e:e9:b804:4::33:1");

    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address littleNodeIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:4");
    Ip6Address sourceIpDx = Ip6Address.valueOf("240e:e9:b804:4::11:3");
    Ip6Address sourceIpYd = Ip6Address.valueOf("240e:e9:b804:4::22:3");
    Ip6Address sourceIpLt = Ip6Address.valueOf("240e:e9:b804:4::33:3");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
    DeviceId littleNodeDevice2 = DeviceId.deviceId("pof:0000000000000012");
    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");
    SeaId littleNodeSeaId = AppConfig.getLittleProviderSeaId();
    byte[] url = {1, 2, 3, 4, 5, 6, 7, 8, 9};
    byte defaultIsp = (byte) Device.ISPType.CHINA_TELECOM.ordinal();

    @TestSubject
    MulticastCtlMsgProcessor processor = new RequestMsgProcessor();

    @Mock(type = MockType.NICE)
    private DeviceService deviceService;

    @Mock(type = MockType.NICE)
    private InterfaceService interfaceService;

    @Mock(type = MockType.NICE)
    private PacketService packetService;

    @Mock(type = MockType.NICE)
    private IDatabase database;

    @Mock(type = MockType.NICE)
    private SeaepService seaepService;

    @Mock(type = MockType.NICE)
    private TaskExecuteService taskExecuteService;

    @Mock(type = MockType.NICE)
    private ApplicationAlarmService applicationAlarmService;

    @Mock(type = MockType.NICE)
    private FlowRuleService flowRuleService;

    @Mock(type = MockType.NICE)
    FlowTableIndexService flowTableIndexService;

    @Mock(type = MockType.NICE)
    PortStatisticsService portStatisticsService;

    // @Mock(MockType.NICE)
    private MulticastService multicastService;// = MulticastServiceImpl.getInstance();

    private MulticastCacheDaoImpl multicastDao;
    private TestHelper testHelper = new TestHelper();

    Map<Ip6Address, DeviceId> deviceIdMap = new HashMap<>();

    @Before
    public void setUp() {
        // 初始化配置
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.BASE_ROUTING.ordinal());
        AppConfig.parseSourcePeIp(sourceDevice.toString());
        AppConfig.setCheckSeqNum(false);


        // 初始化IP deviceID isp
        testHelper.addEdgeNode(edgeIpDx, Device.ISPType.CHINA_TELECOM, edgeDevice);
        testHelper.addEdgeNode(edgeIpYd, Device.ISPType.CHINA_MOBILE, edgeDevice);
        testHelper.addEdgeNode(edgeIpLt, Device.ISPType.CHINA_UNICOM, edgeDevice);

        testHelper.addLittleNode(littleNodeIp, littleNodeDevice);
        testHelper.addLittleNode(littleNodeIp2, littleNodeDevice2);
        testHelper.setLittleNodeIsp(littleNodeDevice, Device.ISPType.CHINA_TELECOM);

        testHelper.addSourceNode(sourceIpDx, Device.ISPType.CHINA_TELECOM, sourceDevice);
        testHelper.addSourceNode(sourceIpYd, Device.ISPType.CHINA_MOBILE, sourceDevice);
        testHelper.addSourceNode(sourceIpLt, Device.ISPType.CHINA_UNICOM, sourceDevice);

        // 初始化Service
        // MulticastCacheDaoImpl.init(database, taskExecuteService);
        multicastDao = MulticastCacheDaoImpl.getInstance();
        MulticastServiceImpl.init(deviceService, interfaceService, packetService, flowRuleService, flowTableIndexService,
                multicastDao, seaepService, taskExecuteService, applicationAlarmService, portStatisticsService);
        multicastService = MulticastServiceImpl.getInstance();

        for (MulticastCtlMsgProcessor processor : MulticastCtlMsgProcessorFactory.getAllProcessor()) {
            processor.setMulticastService(MulticastServiceImpl.getInstance());
        }

        testHelper.initDeviceLoad(AppConfig.LoadLevel.DIRECT);
    }

    @After
    public void finalized() {
        testHelper.initSeaIdInfo(null);
    }


    @Test
    public void test_source_process_join_when_state_null() {
        MulticastSeaIdInfo seaIdInfo = null;
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        System.out.println("\r\n=======================处理 过路join-direct =======================");
        MulticastNode downStream = MulticastNode.valueOf(littleNodeIp);
        MulticastNode downStream2 = MulticastNode.valueOf(littleNodeIp);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        MsgContext joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream, sourceIpDx, sourceIpDx);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assertNotNull(seaIdInfo);
        System.out.println("seaIdInfo = " + seaIdInfo);


        assertEquals(MulticastState.IDLE, seaIdInfo.getMulticastState());
        assertEquals(seaIdInfo.getUpStreamNode(), MulticastNode.valueOf(AppConfig.getSourcePort()));
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, seaIdInfo.getDownStream(downStream).getDownStreamState());


        processAckMsg(MulticastCtlMsgType.GRAFT_ACK, downStream, sourceIpDx, sourceIpDx);
        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assertNotNull(seaIdInfo);
        System.out.println("seaIdInfo = " + seaIdInfo);

        MulticastCtlMsg ackMsg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, sourceIpDx,
                sourceIpDx, sourceIpDx);
        MsgContext context = MsgContext.createContext(sourceDevice, MulticastNode.valueOf(AppConfig.getSourcePort()), ackMsg);
        for (int i = 0; i < 6; i++) {
            System.out.print("=====");
            System.out.println("i = " + i);
            multicastService.consumeWhenNotGraftOk(context);
        }

        testHelper.initSeaIdInfo(null);
    }


    private void initMock() {
        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject())).andAnswer(() -> {
            DeviceId deviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getDevice(deviceId);
        }).anyTimes();
        EasyMock.expect(seaepService.getIpsFromCache(EasyMock.anyObject(), EasyMock.anyObject())).andAnswer(() -> {
            SeaId seaId = EasyMock.getCurrentArgument(1);
            return testHelper.getAllIps(seaId);
        }).anyTimes();

        EasyMock.expect(interfaceService.getInterfacesByIp(EasyMock.anyObject())).andAnswer(() -> {
            Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getInterfaces(ipOrDeviceId);
        }).anyTimes();
        EasyMock.expect(interfaceService.getInterfacesByDeviceId(EasyMock.anyObject())).andAnswer(() -> {
            Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getInterfaces(ipOrDeviceId);
        }).anyTimes();
        EasyMock.expect(database.query(EasyMock.anyString(), EasyMock.anyObject())).andReturn(null);

        packetService.emit(EasyMock.anyObject());
        EasyMock.expectLastCall().andAnswer(() -> {
            OutboundPacket pkt = EasyMock.getCurrentArgument(0);
            ByteBuffer data = pkt.data();
            Ethernet eth = Ethernet.deserializer().deserialize(data.array(), 0, data.array().length);
            IPacket ip = eth.getPayload();
            IPacket idp = ip.getPayload();
            byte[] idpData = idp.serialize();
            MulticastCtlMsg msg = MulticastCtlMsg.deserializer().deserialize(idpData, 0, idpData.length);
            System.out.println("msg = " + msg);
            if (msg.getMsgType().isGraft()) {
                assertTrue(msg.getCustomInfo(CustomInfoType.JOIN_SRC_IP).isPresent());
                Optional<Integer> num = msg.getCustomInfos().stream().map(customInfo -> {
                    if (customInfo.getType().equals(CustomInfoType.JOIN_SRC_IP)) {
                        return 1;
                    }
                    return 0;
                }).reduce(Integer::sum);

                assertEquals((Integer) 1 , num.orElse(0));
            }
            return null;
        }).anyTimes();

        EasyMock.verify();
        EasyMock.replay(deviceService, seaepService, interfaceService, packetService, database, flowTableIndexService);
    }

    private MsgContext processRequestMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.REQUEST, seaId, srcIp, dstIp, dstIp)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.ISP, (byte) 1)
                .addCustomInfo(CustomInfoType.SOURCE_PE_IP, sourceIpDx.toOctets());


        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext getJoinCtx(MulticastCtlMsgType joinType, MulticastNode receiveFrom, Ip6Address dstIp, Ip6Address extAddr) {
        byte joinFlag = (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal();
        if (Objects.equals(joinType, MulticastCtlMsgType.JOIN_INDIRECT)) {
            joinFlag = (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal();
        }
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(joinType, seaId, receiveFrom.getIpValue(), dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) testHelper.getIspType(dstIp).ordinal()));

        if (Objects.equals(joinType, MulticastCtlMsgType.REQUEST)) {
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SOURCE_PE_IP, sourceIpDx.toOctets()));
        } else {
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, joinFlag));
        }
        return MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);
    }

    private MsgContext processAckMsg(MulticastCtlMsgType ackType, MulticastNode receiveFrom, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(ackType, seaId, receiveFrom.getIpValue(), dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));


        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftOkMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal()));


        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftIndirectMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_INDIRECT, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.INDIRECT.ordinal()));


        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftFailedMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG,
                        (byte) CustomInfoType.GraftFlagType.FAILED.ordinal()));


        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processPruneMsg(MulticastNode receiveFrom, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.PRUNE, seaId, receiveFrom.getIpValue(), dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));


        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    @Test
    public void temp() {
        MulticastNode downStream = MulticastNode.valueOf(Ip6Address.valueOf("2400:dd01:1037:2023:1:6:0:3"));
        seaId = SeaId.valueOf("c9ee71ae33a3601baf7180295d8cd92b356116d4");
        byte[] url = new byte[] {104, 116, 116, 112, 58, 47, 47, 112, 117, 108, 108, 46, 116, 101, 115, 116, 46, 116, 114, 112, 99, 100, 110, 46, 110, 101, 116, 47, 108, 105, 118, 101, 47, 98, 115, 116, 101, 115, 116, 51, 46, 102, 108, 118, 35, 85, 115, 101, 114, 45, 65, 103, 101, 110, 116, 58, 99, 117, 114, 108, 47, 55, 46, 50, 57, 46, 48, 35, 65, 99, 99, 101, 112, 116, 58, 42, 47, 42, 35, 88, 45, 76, 105, 118, 101, 45, 85, 112, 115, 116, 114, 101, 97, 109, 45, 65, 100, 100, 114, 101, 115, 115, 58, 49, 56, 51, 46, 49, 51, 49, 46, 49, 56, 49, 46, 55, 51, 44, 56, 48, 35, 72, 111, 115, 116, 58, 112, 117, 108, 108, 46, 116, 101, 115, 116, 46, 116, 114, 112, 99, 100, 110, 46, 110, 101, 116, 58, 56, 48, 35, 88, 45, 76, 105, 118, 101, 45, 85, 112, 115, 116, 114, 101, 97, 109, 45, 78, 111, 100, 101, 58, 100, 120, 45, 108, 116, 45, 121, 100, 45, 106, 105, 97, 110, 103, 115, 117, 45, 116, 97, 105, 122, 104, 111, 117, 45, 52};
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(sourceDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.IDLE)
                // .setUrl(url)
                // .setIsp(Device.ISPType.CHINA_TELECOM)
                .addDownStream(MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.SEND_GRAFT_OK));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        processAckMsg(MulticastCtlMsgType.GRAFT_ACK, downStream, sourceIpDx, sourceIpDx);

        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assertNotNull(seaIdInfo);

        // assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        // assertEquals(url, seaIdInfo.getUrl());
        // assertEquals(upStream, seaIdInfo.getUpStreamNode());
        // assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        // assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, seaIdInfo.getDownStream(downStream3).getDownStreamState());
        // TestHelper.assertConsumer(seaIdInfo, MulticastCtlMsgType.GRAFT_OK, downStream3, 3);
    }
}
