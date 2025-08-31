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
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.task.consumer.CtlMsgTaskConsumer;
import nnnmc.seanet.multicast.tool.BeanTools;
import nnnmc.seanet.multicast.tool.TestHelper;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.easymock.TestSubject;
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

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(EasyMockRunner.class)
public class EdgeBaseRoutingTest {
    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");
    SeaId littleNodeSeaId = AppConfig.getLittleProviderSeaId();
    byte[] url = {1, 2, 3, 4, 5, 6, 7, 8, 9};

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

    // @Mock(type = MockType.NICE)
    // private MulticastFlowEntry multicastFlowEntry;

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
        // AppConfig.parseSelectNodeStrategies(SELECTNODES_STRATEGY_DEFAULT);
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.BASE_ROUTING.ordinal());
        AppConfig.parseSourcePeIp(sourceDevice.toString());
        AppConfig.setCheckSeqNum(false);

        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.addLittleNode(littleNodeIp, littleNodeDevice);
        testHelper.addSourceNode(sourceIp, sourceDevice);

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

    @Test
    public void test_edge_process_request_when_state_null() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        MsgContext context = processRequestMsg(Ip6Address.ZERO, edgeIp, edgeIp);

        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
        assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
        assertTrue(seaIdInfo.getIsp().equals(Device.ISPType.CHINA_TELECOM));
        assertEquals(url, seaIdInfo.getUrl());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(context.receiveFrom());
        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        multicastService.removeSeaIdInfo(edgeDevice, seaId);
    }

    @Test
    public void test_edge_process_request_when_state_quering() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Querying)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(Device.ISPType.CHINA_TELECOM)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        MsgContext context = processRequestMsg(Ip6Address.ZERO, edgeIp, edgeIp);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
        assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
        assertTrue(seaIdInfo.getIsp().equals(Device.ISPType.CHINA_TELECOM));
        assertEquals(url, seaIdInfo.getUrl());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(context.receiveFrom());
        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        multicastService.removeSeaIdInfo(edgeDevice, seaId);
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
            System.out.println("msg = " + msg.getMsgType().getMsgFlag());
            if (msg.getMsgType().isGraft()) {
                TestHelper.checkGraft(msg);
            }else if (msg.getMsgType().isJoin()) {
                TestHelper.checkJoin(msg);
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
                .addCustomInfo(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets());


        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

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
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.ISP, (byte) 1);

        if (Objects.equals(joinType, MulticastCtlMsgType.REQUEST)) {
            msg.addCustomInfo(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets());
        } else {
            msg.addCustomInfo(CustomInfoType.DIRECT_FLAG, joinFlag);
        }
        return MsgContext.createContext(edgeDevice, receiveFrom, msg);
    }

    private MsgContext processAckMsg(MulticastCtlMsgType ackType, MulticastNode receiveFrom, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(ackType, seaId, receiveFrom.getIpValue(), dstIp, extAddr)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal());


        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftOkMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.TREE_LEVEL, (byte) 2)
                .addCustomInfo(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal());


        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftFailedMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.TREE_LEVEL, (byte) 2)
                .addCustomInfo(CustomInfoType.GRAFT_FLAG,
                        (byte) CustomInfoType.GraftFlagType.FAILED.ordinal())
                .addCustomInfo(CustomInfoType.JOIN_SRC_IP, dstIp.toOctets());


        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processPruneMsg(MulticastNode receiveFrom, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.PRUNE, seaId, receiveFrom.getIpValue(), dstIp, extAddr)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal());


        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }


    @Test
    public void test_edge_process_request_when_state_queried_and_resolve_not_empty() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Queried)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(1)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);
        testHelper.addSeaIdIp(seaId, littleNodeIp);
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.REQUEST, seaId, Ip6Address.ZERO, edgeIp, edgeIp)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.ISP, (byte) 1)
                .addCustomInfo(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets());


        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(MulticastNode.valueOf(littleNodeIp), seaIdInfo.getUpStreamNode());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(receiveFrom);
        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        Field ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assertEquals(1, ctlMsgTaskMap.size());
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

    }

    @Test
    public void test_edge_process_joinDirect_when_state_null() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, littleNodeIp, edgeIp, sourceIp)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal())
                .addCustomInfo(CustomInfoType.ISP, (byte) 1);


        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();
        multicastService.removeSeaIdInfo(edgeDevice, seaId);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);

        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(sourceIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(receiveFrom);
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        Field ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assert ctlMsgTaskMap.size() == 1;
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);

        }
    }

    @Test
    public void test_edge_process_joinDirect_when_state_querying() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Querying)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(Device.ISPType.CHINA_TELECOM)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, littleNodeIp, edgeIp, sourceIp)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal())
                .addCustomInfo(CustomInfoType.ISP, (byte) 1);


        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
        assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
        assertTrue(seaIdInfo.getIsp().equals(Device.ISPType.CHINA_TELECOM));
        assertEquals(url, seaIdInfo.getUrl());

        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());
        multicastDownStream = seaIdInfo.getDownStreamInfos().get(receiveFrom);
        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        multicastService.removeSeaIdInfo(edgeDevice, seaId);
    }

    @Test
    public void test_edge_process_graft_when_state_null_and_not_process() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, littleNodeIp, edgeIp, sourceIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));


        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);

        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.isNull(seaIdInfo);

        Field ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assert ctlMsgTaskMap.size() == 0;
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void test_edge_process_join_when_state_send_join() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN);
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);

        // MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, littleNodeIp, edgeIp, sourceIp)
        //         .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
        //         .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
        //         .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal()))
        //         .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));
        //
        // processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        //
        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        // MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();

        // processor.process(context);
        processRequestMsg(edgeIp, edgeIp, edgeIp);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(receiveFrom);
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        Field ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assertEquals(0, ctlMsgTaskMap.size());
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void test_edge_not_process_otherMsg_when_state_send_join() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN);
        testHelper.initSeaIdInfo(seaIdInfo);

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_INDIRECT, seaId, littleNodeIp, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(null, seaIdInfo.getUpStreamNode());

        assertEquals(0, seaIdInfo.getDownStreamInfos().size());

        Optional<CustomInfo> seqNumOpt = msg.getCustomInfo(CustomInfoType.SEQ);
        int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());

        TaskKey graftFailedTask = TaskKey.valueOf(MulticastCtlMsgType.GRAFT_FAILED.getMsgFlag(), edgeDevice, seaId, receiveFrom, seqNum);
        TestHelper.assertConsumer(graftFailedTask, 1);
        TestHelper.clearConsumer();
    }

    @Test
    public void test_edge_process_prune_when_state_send_join() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(littleNodeIp)));

        testHelper.initSeaIdInfo(seaIdInfo);

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.PRUNE, seaId, littleNodeIp, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.isNull(seaIdInfo);

        Field ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assertEquals(0, ctlMsgTaskMap.size());
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void test_edge_process_joinOk_when_state_send_join() {
        TestHelper.clearConsumer();
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Queried)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(1)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);
        testHelper.addSeaIdIp(seaId, sourceIp);
        initMock();
        MsgContext msgContext = processRequestMsg(Ip6Address.ZERO, edgeIp, edgeIp);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(sourceIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        Optional<CustomInfo> seqNumOpt = msgContext.getMsg().getCustomInfo(CustomInfoType.SEQ);
        int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());

        TaskKey taskKey = TaskKey.valueOf(MulticastCtlMsgType.JOIN_DIRECT, edgeDevice, seaId, MulticastNode.valueOf(sourceIp), seqNum);

        TestHelper.assertConsumer(taskKey, 3);

        processAckMsg(MulticastCtlMsgType.JOIN_ACK, MulticastNode.valueOf(sourceIp), edgeIp, edgeIp);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(sourceIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        TestHelper.assertConsumer(taskKey, 2);

        // 收graftok
/*        processGraftOkMsg(sourceIp, edgeIp, edgeIp);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SUCCESSFUL);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(sourceIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assertEquals(MulticastState.DownStreamState.SUCCESSFUL, multicastDownStream.getDownStreamState());

        TestHelper.assertConsumer(taskKey, 0);
        taskKey = TaskKey.valueOf(MulticastCtlMsgType.GRAFT_OK, edgeDevice, seaId,
                MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        TestHelper.assertConsumer(taskKey, 0);*/

        // consumer to resend
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, sourceIp, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal()));

        MulticastNode receiveFrom = MulticastNode.valueOf(sourceIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        /*// 场景1. join-direct and not exist other node
        multicastService.consumeWhenNotGraftOk(context);
        TestHelper.assertConsumer(taskKey, 2);
        // graft-failed
        multicastService.consumeWhenNotGraftOk(context);
        TestHelper.assertConsumer(taskKey, 2);
        multicastService.consumeWhenNotGraftOk(context);
        TestHelper.assertConsumer(taskKey, 2);
        multicastService.consumeWhenNotGraftOk(context);
        TestHelper.assertConsumer(taskKey, 1);
        // graft-failed-ack
        multicastService.consumeWhenNotGraftOk(context);
        TestHelper.assertConsumer(taskKey, 0);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNull(seaIdInfo);*/

        // 场景2. join-direct and exist another seaIdNode
        testHelper.addSeaIdIp(seaId, littleNodeIp);
        // 重选节点
        multicastService.consumeWhenNotGraftOk(context);
        TestHelper.assertConsumer(taskKey, 0);

        taskKey = TaskKey.valueOf(MulticastCtlMsgType.JOIN_DIRECT, edgeDevice, seaId, MulticastNode.valueOf(littleNodeIp), MsgUtil.getLastSeq());
        // resend graft-failed
        int resultNum = AppConfig.getRetryTimes(CtlMsgTaskConsumer.Type.JOIN_DIRECT) - 1 > 0 ? 3 : 2;
        TestHelper.assertConsumer(taskKey, resultNum);


        TestHelper.clearConsumer();
        multicastService.removeSeaIdInfo(edgeDevice, seaId);
    }

    @Test
    public void test_edge_process_when_state_success() {
        testHelper.clearSeaIdIp(seaId);

        Ip6Address downStreamIp = sourceIp; // 下游是IP或port 是一样的
        MulticastNode downStream = MulticastNode.valueOf(downStreamIp);
        MulticastState.DownStreamState downStreamState = MulticastState.DownStreamState.SEND_GRAFT_OK; // IDLE和send-graft-ok一样
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SUCCESSFUL)
                .addDownStream(MulticastDownStream.valueOf(downStream, downStreamState));

        testHelper.initSeaIdInfo(seaIdInfo);
        initMock();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);

        // 其余上游类消息 不处理
        processGraftOkMsg(downStreamIp, edgeIp, edgeIp);
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(downStreamState, seaIdInfo.getDownStream(downStream).getDownStreamState());

        // success 下游IDLE
        processGraftFailedMsg(downStreamIp, edgeIp, edgeIp);
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNull(seaIdInfo);
    }

    @Test
    public void test_edge_process_graftAck_when_state_success() {
        testHelper.clearSeaIdIp(seaId);

        Ip6Address downStreamIp = sourceIp;
        Ip6Address downStreamIp2 = Ip6Address.valueOf("240e::1");
        MulticastNode downStream1 = MulticastNode.valueOf(1);
        MulticastNode downStream2 = MulticastNode.valueOf(downStreamIp2);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SUCCESSFUL)
                .addDownStream(MulticastDownStream.valueOf(downStream1,
                        MulticastState.DownStreamState.SEND_GRAFT_OK));

        seaIdInfo.addDownStream(MulticastDownStream.valueOf(downStream2,
                MulticastState.DownStreamState.SEND_GRAFT_OK));

        testHelper.initSeaIdInfo(seaIdInfo);
        initMock();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);

        // 场景3.处理其余下游类消息
        MsgContext joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, edgeIp, edgeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);
        // assert
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK,
                seaIdInfo.getDownStream(downStream1).getDownStreamState());

        // 场景1.处理graft-ack。
        processAckMsg(MulticastCtlMsgType.GRAFT_ACK, downStream1, edgeIp, edgeIp);
        // assert
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(MulticastState.DownStreamState.SUCCESSFUL,
                seaIdInfo.getDownStream(downStream1).getDownStreamState());

        // 场景2.处理剪枝。
        processPruneMsg(downStream2, edgeIp, edgeIp);
        // assert
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertNull(seaIdInfo.getDownStream(downStream2));
        assertEquals(MulticastState.DownStreamState.SUCCESSFUL,
                seaIdInfo.getDownStream(downStream1).getDownStreamState());

        processPruneMsg(downStream1, edgeIp, edgeIp);
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNull(seaIdInfo);
    }

    @Test
    public void test_edge_process_prune_when_state_success() {
        testHelper.clearSeaIdIp(seaId);

        Ip6Address downStreamIp = sourceIp;
        Ip6Address downStreamIp2 = Ip6Address.valueOf("240e::1");
        MulticastNode downStream1 = MulticastNode.valueOf(1);
        MulticastNode downStream2 = MulticastNode.valueOf(downStreamIp2);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SUCCESSFUL)
                .addDownStream(MulticastDownStream.valueOf(downStream1,
                        MulticastState.DownStreamState.SUCCESSFUL));

        seaIdInfo.addDownStream(MulticastDownStream.valueOf(downStream2,
                MulticastState.DownStreamState.SEND_GRAFT_OK));

        testHelper.initSeaIdInfo(seaIdInfo);
        initMock();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());

        // 不其他下游消息
        MsgContext joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream1, edgeIp, edgeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK,
                seaIdInfo.getDownStream(downStream2).getDownStreamState());
        assertEquals(MulticastState.DownStreamState.SUCCESSFUL,
                seaIdInfo.getDownStream(downStream1).getDownStreamState());

        // 处理剪枝。
        processPruneMsg(downStream2, edgeIp, edgeIp);
        // assert
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertNull(seaIdInfo.getDownStream(downStream2));
        assertEquals(MulticastState.DownStreamState.SUCCESSFUL,
                seaIdInfo.getDownStream(downStream1).getDownStreamState());

        processPruneMsg(downStream1, edgeIp, edgeIp);
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNull(seaIdInfo);
    }

}
