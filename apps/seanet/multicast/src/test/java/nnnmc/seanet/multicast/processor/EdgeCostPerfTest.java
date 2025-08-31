package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.bean.*;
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
import nnnmc.seanet.multicast.task.MulticastCtlTaskEle;
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.tool.BeanTools;
import nnnmc.seanet.multicast.tool.TestHelper;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.easymock.*;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv6;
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

import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class EdgeCostPerfTest {
    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address edgeIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:12");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId edgeDevice2 = DeviceId.deviceId("pof:0000000000000012");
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
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());
        AppConfig.parseSourcePeIp(sourceDevice.toString());
        AppConfig.parseSelectNodeStrategies("");
        AppConfig.setCheckSeqNum(true);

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
        AppConfig.parseSelectNodeStrategies("1:2,2:2,3:2,4:1");
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);

        testHelper.disableLittleNode();
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());

        initMock();

        MsgContext context = processRequestMsg();

        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
        assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
        assertTrue(seaIdInfo.getIsp().equals(Device.ISPType.CHINA_TELECOM));
        assertEquals(url, seaIdInfo.getUrl());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(context.receiveFrom());
        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        //重复request，不处理
        processRequestMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
        assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
        assertTrue(seaIdInfo.getIsp().equals(Device.ISPType.CHINA_TELECOM));
        assertEquals(url, seaIdInfo.getUrl());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        multicastDownStream = seaIdInfo.getDownStreamInfos().get(context.receiveFrom());
        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        multicastService.removeSeaIdInfo(edgeDevice, seaId);
        testHelper.enableLittleNode();
        AppConfig.parseSelectNodeStrategies(OsgiPropertyConstants.SELECTNODES_STRATEGY_DEFAULT);
    }

    @Test
    public void test_edge_process_request_leave_when_state_querying() {
        AppConfig.parseSelectNodeStrategies("1:2,2:2,3:2,4:1");
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Querying)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(Device.ISPType.CHINA_DEFAULT)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);

        testHelper.disableLittleNode();
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());

        initMock();

        MsgContext context = processRequestMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(context.receiveFrom());
        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        processLeaveMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNull(seaIdInfo);

        multicastService.removeSeaIdInfo(edgeDevice, seaId);
        testHelper.enableLittleNode();
        AppConfig.parseSelectNodeStrategies(OsgiPropertyConstants.SELECTNODES_STRATEGY_DEFAULT);
    }

    @Test
    public void test_edge_process_join_when_state_querying() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Querying)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(Device.ISPType.CHINA_DEFAULT)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        testHelper.initSeaIdInfo(seaIdInfo);

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, littleNodeIp, edgeIp, sourceIp)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal())
                .addCustomInfo(CustomInfoType.ISP, (byte) 1);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;
    }

    @Test
    public void test_edge_process_notrequest_when_state_querying() {
        AppConfig.parseSelectNodeStrategies("1:2,2:2,3:2,4:1");
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Querying)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(Device.ISPType.CHINA_DEFAULT)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);

        testHelper.disableLittleNode();
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());

        initMock();

        //test graft ok
        processGraftOkMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        Field ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assert ctlMsgTaskMap.size() == 0;
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        //test graft failed
        processGraftFailedMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assert ctlMsgTaskMap.size() == 0;
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        //test leave
        processLeaveMsg();
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNull(seaIdInfo);
        AppConfig.parseSelectNodeStrategies(OsgiPropertyConstants.SELECTNODES_STRATEGY_DEFAULT);
    }

    @Test
    public void test_edge_process_request_when_state_queried_and_resolve_empty() {
        AppConfig.parseSelectNodeStrategies("1:2,2:2,3:2,4:1");
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Queried)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(1)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);

        testHelper.disableLittleNode();
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());

        initMock();

        MsgContext context = processRequestMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(MulticastNode.valueOf(sourceIp), seaIdInfo.getUpStreamNode());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(context.receiveFrom());
        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        Field ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map<TaskKey, MulticastCtlTaskEle> ctlMsgTaskMap = (Map<TaskKey, MulticastCtlTaskEle>) ctlMsgTaskMapField.get(multicastService);
            assert ctlMsgTaskMap.size() == 1;
            Optional<CustomInfo> seqNumOpt = context.getMsg().getCustomInfo(CustomInfoType.SEQ);
            int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());

            TaskKey taskKey = TaskKey.valueOf(MulticastCtlMsgType.JOIN_DIRECT, edgeDevice, seaId, MulticastNode.valueOf(sourceIp), seqNum);
            MulticastCtlTaskEle taskEle = ctlMsgTaskMap.get(taskKey);
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        multicastService.removeSeaIdInfo(edgeDevice, seaId);
        testHelper.enableLittleNode();
        AppConfig.parseSelectNodeStrategies(OsgiPropertyConstants.SELECTNODES_STRATEGY_DEFAULT);
    }

    @Test
    public void test_edge_process_leave_when_state_queried() {
        AppConfig.parseSelectNodeStrategies("1:2,2:2,3:2,4:1");
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Queried)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(1)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);

        testHelper.disableLittleNode();
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());

        initMock();

        MsgContext context = processLeaveMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNull(seaIdInfo);

        multicastService.removeSeaIdInfo(edgeDevice, seaId);
        testHelper.enableLittleNode();
        AppConfig.parseSelectNodeStrategies(OsgiPropertyConstants.SELECTNODES_STRATEGY_DEFAULT);
    }

    @Test
    public void test_edge_process_join_when_state_queried() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Queried)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(Device.ISPType.CHINA_DEFAULT)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        testHelper.initSeaIdInfo(seaIdInfo);

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, littleNodeIp, edgeIp, sourceIp)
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
        assertEquals(MulticastState.Queried, seaIdInfo.getMulticastState());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;
    }

    @Test
    public void test_edge_process_notrequest_when_state_queried() {
        AppConfig.parseSelectNodeStrategies("1:2,2:2,3:2,4:1");
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Queried)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(Device.ISPType.CHINA_DEFAULT)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);

        testHelper.disableLittleNode();
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());

        initMock();

        //test graft ok
        processGraftOkMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.Queried, seaIdInfo.getMulticastState());

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        Field ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assert ctlMsgTaskMap.size() == 0;
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        //test graft failed
        processGraftFailedMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.Queried, seaIdInfo.getMulticastState());

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assert ctlMsgTaskMap.size() == 0;
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        //test leave
        processLeaveMsg();
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNull(seaIdInfo);
        AppConfig.parseSelectNodeStrategies(OsgiPropertyConstants.SELECTNODES_STRATEGY_DEFAULT);
    }

    @Test
    public void test_edge_process_request_when_state_idle_and_resolve_empty() {
        AppConfig.parseSelectNodeStrategies("1:2,2:2,3:2,4:1");
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.IDLE)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(1);
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);

        testHelper.disableLittleNode();
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());

        initMock();

        MsgContext context = processRequestMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(context.receiveFrom());
        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        multicastService.removeSeaIdInfo(edgeDevice, seaId);
        testHelper.enableLittleNode();
        AppConfig.parseSelectNodeStrategies(OsgiPropertyConstants.SELECTNODES_STRATEGY_DEFAULT);
    }


    private MsgContext processRequestMsg() {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.REQUEST, seaId, Ip6Address.ZERO, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets()));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        processor.process(context);
        return context;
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
            Ip6Address dstIP = Ip6Address.valueOf(((IPv6)ip).getDestinationAddress());
            System.out.println("msg = " + msg.getMsgType().getMsgFlag());
            if (msg.getMsgType().isGraft()) {
                TestHelper.checkGraft(msg,dstIP.equals(edgeIp));
            } else if (msg.getMsgType().isJoin()) {
                TestHelper.checkJoin(msg);
            } else if (msg.getMsgType().isPrune()) {
                TestHelper.checkSEQ(msg);
            } else if (msg.getMsgType().isAckMsg()&&!dstIP.equals(edgeIp)) {
                TestHelper.checkSEQ(msg);
            }
            return null;
        }).anyTimes();

        EasyMock.verify();
        EasyMock.replay(deviceService, seaepService, interfaceService, packetService, database);
    }

    private MsgContext processJoinAckMsg() {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_ACK, seaId, littleNodeIp, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(MsgUtil.getLastSeq())));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        processor.process(context);
        return context;
    }

    private MsgContext processGraftAckMsg() {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_ACK, seaId, Ip6Address.ZERO, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(MsgUtil.getLastSeq())));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        processor.process(context);
        return context;
    }

    private MsgContext processGraftOkMsg() {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, littleNodeIp, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, edgeIp.toOctets()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(MsgUtil.getLastSeq())));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        processor.process(context);
        return context;
    }

    private MsgContext processGraftFailedMsg() {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, littleNodeIp, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.FAILED.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, edgeIp.toOctets()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(MsgUtil.getLastSeq())));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        processor.process(context);
        return context;
    }

    private MsgContext processLeaveMsg(){
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.PRUNE, seaId, Ip6Address.ZERO, edgeIp, edgeIp);
        msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, MsgUtil.getNewSeqBytes()));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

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
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets()));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(MulticastNode.valueOf(littleNodeIp), seaIdInfo.getUpStreamNode());

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(receiveFrom);
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        Field ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assert ctlMsgTaskMap.size() == 1;
            TaskKey taskKey = TaskKey.valueOf(MulticastCtlMsgType.JOIN_DIRECT, edgeDevice, seaId, MulticastNode.valueOf(littleNodeIp), MsgUtil.getLastSeq());
            TestHelper.assertConsumer(taskKey, 3);
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

    }

    @Test
    public void test_edge_process_notrequest_when_state_null() {
        testHelper.clearSeaIdIp(seaId);
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.NULL)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()),MulticastState.DownStreamState.IDLE);
        testHelper.initSeaIdInfo(seaIdInfo);

        initMock();

        //test graft ok
        processGraftOkMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.NULL, seaIdInfo.getMulticastState());

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        Field ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assert ctlMsgTaskMap.size() == 0;
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        //test graft failed
        processGraftFailedMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.NULL, seaIdInfo.getMulticastState());

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        ctlMsgTaskMapField = BeanTools.getField(multicastService.getClass(), "ctlMsgTaskMap");
        try {
            Map ctlMsgTaskMap = (Map) ctlMsgTaskMapField.get(multicastService);
            assert ctlMsgTaskMap.size() == 0;
            ctlMsgTaskMapField.set(multicastService, new ConcurrentHashMap<>());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        //test leave
        processLeaveMsg();
        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNull(seaIdInfo);
    }

    @Test
    public void test_edge_process_joinDirect_when_state_null() {
        testHelper.initSeaIdInfo(null);
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, littleNodeIp, edgeIp, sourceIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();
        multicastService.removeSeaIdInfo(edgeDevice, seaId);

        processor.process(context);

        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNull(seaIdInfo);
        TestHelper.clearConsumer();
    }

    @Test
    public void test_edge_process_graft_when_state_null_and_not_process() {
        testHelper.initSeaIdInfo(null);
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, littleNodeIp, edgeIp, sourceIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();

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
    public void test_edge_process_join_when_state_idle() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.IDLE);
        testHelper.initSeaIdInfo(seaIdInfo);

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, littleNodeIp, edgeIp, sourceIp)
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
        assertEquals(MulticastState.IDLE, seaIdInfo.getMulticastState());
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
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, MsgUtil.getNewSeqBytes()));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        initMock();

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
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
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Queried)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(1)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);

        testHelper.addSeaIdIp(seaId, littleNodeIp);
        initMock();
        processRequestMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        TaskKey taskKey = TaskKey.valueOf(MulticastCtlMsgType.JOIN_DIRECT, edgeDevice, seaId, MulticastNode.valueOf(littleNodeIp), MsgUtil.getLastSeq());

        TestHelper.assertConsumer(taskKey, 3);

        processJoinAckMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        TestHelper.assertConsumer(taskKey, 2);

        processGraftOkMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SUCCESSFUL);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, multicastDownStream.getDownStreamState());

        processGraftAckMsg();

        assertEquals(MulticastState.DownStreamState.SUCCESSFUL, multicastDownStream.getDownStreamState());

        TestHelper.assertConsumer(taskKey, 0);
        taskKey = TaskKey.valueOf(MulticastCtlMsgType.GRAFT_OK, edgeDevice, seaId,
                MulticastNode.valueOf(AppConfig.getCltManagerPort()), MsgUtil.getLastSeq());
        TestHelper.assertConsumer(taskKey, 0);


        TestHelper.clearConsumer();
    }

    @Test
    public void test_edge_process_graftfailed_when_state_send_join() {
        TestHelper.clearConsumer();
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Queried)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(1)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.addSeaIdIp(seaId, littleNodeIp);
        initMock();
        processRequestMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        TaskKey taskKey = TaskKey.valueOf(MulticastCtlMsgType.JOIN_INDIRECT, edgeDevice, seaId, MulticastNode.valueOf(littleNodeIp), MsgUtil.getLastSeq());

        TestHelper.assertConsumer(taskKey, 3);

        processJoinAckMsg();
        TestHelper.assertConsumer(taskKey, 2);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        //failed后，在当前策略再尝试一次
        processGraftFailedMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        TestHelper.assertConsumer(taskKey, 2);
        taskKey = TaskKey.valueOf(MulticastCtlMsgType.GRAFT_FAILED, edgeDevice, seaId,
                MulticastNode.valueOf(AppConfig.getCltManagerPort()), MsgUtil.getLastSeq());
        TestHelper.assertConsumer(taskKey, 0);
    }


    @Test
    public void test_edge_process_graftok_when_state_send_join() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Queried)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(1)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.addSeaIdIp(seaId, littleNodeIp);
        initMock();
        processRequestMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        TaskKey taskKey = TaskKey.valueOf(MulticastCtlMsgType.JOIN_INDIRECT, edgeDevice, seaId, MulticastNode.valueOf(littleNodeIp), MsgUtil.getLastSeq());

        TestHelper.assertConsumer(taskKey, 3);

        processJoinAckMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        TestHelper.assertConsumer(taskKey, 2);

        processGraftOkMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SUCCESSFUL);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        processGraftAckMsg();
        assertEquals(MulticastState.DownStreamState.SUCCESSFUL, multicastDownStream.getDownStreamState());

        TestHelper.assertConsumer(taskKey, 0);
        taskKey = TaskKey.valueOf(MulticastCtlMsgType.GRAFT_OK, edgeDevice, seaId,
                MulticastNode.valueOf(AppConfig.getCltManagerPort()), MsgUtil.getLastSeq());
        TestHelper.assertConsumer(taskKey, 0);
    }

    @Test
    public void test_edge_process_when_state_sussess() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.Queried)
                .setSourcePeIp(sourceIp)
                .setUrl(url)
                .setIsp(1)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.addSeaIdIp(seaId, littleNodeIp);
        initMock();
        processRequestMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        TaskKey taskKey = TaskKey.valueOf(MulticastCtlMsgType.JOIN_INDIRECT, edgeDevice, seaId, MulticastNode.valueOf(littleNodeIp), MsgUtil.getLastSeq());

        TestHelper.assertConsumer(taskKey, 3);

        processJoinAckMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        assertEquals(MulticastState.DownStreamState.IDLE, multicastDownStream.getDownStreamState());

        TestHelper.assertConsumer(taskKey, 2);

        processGraftOkMsg();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SUCCESSFUL);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));

        processGraftAckMsg();
        assertEquals(MulticastState.DownStreamState.SUCCESSFUL, multicastDownStream.getDownStreamState());

        //<successful,null>
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, edgeIp2, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets()));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(edgeIp2);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);
        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SUCCESSFUL);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(littleNodeIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos()
                .get(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        assert Objects.nonNull(multicastDownStream);
        assert multicastDownStream.getDownStreamState().equals(MulticastState.DownStreamState.SUCCESSFUL);

    }

}
