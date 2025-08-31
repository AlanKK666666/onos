package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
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
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.task.TaskExecuteService;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

@RunWith(EasyMockRunner.class)
public class JoinDirectMsgProcessorTest {

    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");
    SeaId littleNodeSeaId = AppConfig.getLittleProviderSeaId();
    byte[] url = {1, 2, 3, 4, 5, 6, 7, 8, 9};

    // @TestSubject
    MulticastCtlMsgProcessor processor = new JoinMsgProcessor();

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

    Map<Ip6Address, DeviceId> deviceIdMap = new HashMap<>();
    TestHelper testHelper = new TestHelper();

    @Before
    public void setUp() {
        AppConfig.setCheckSeqNum(false);

        deviceIdMap.put(edgeIp, edgeDevice);
        deviceIdMap.put(littleNodeIp, littleNodeDevice);
        deviceIdMap.put(sourceIp, sourceDevice);
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.addLittleNode(littleNodeIp, littleNodeDevice);
        testHelper.addSourceNode(sourceIp, sourceDevice);

        // MulticastCacheDaoImpl.init(database, taskExecuteService);
        multicastDao = MulticastCacheDaoImpl.getInstance();
        MulticastServiceImpl.init(deviceService, interfaceService, packetService, flowRuleService, flowTableIndexService,
                multicastDao, seaepService, taskExecuteService, applicationAlarmService, portStatisticsService);
        multicastService = MulticastServiceImpl.getInstance();
        processor.setMulticastService(MulticastServiceImpl.getInstance());

        AppConfig.parseSourcePeIp(sourceDevice.toString());
        testHelper.initDeviceLoad(AppConfig.LoadLevel.DIRECT);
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

    @Test
    public void test_littleNode_process_join_and_join_ack() {
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_INDIRECT, seaId, edgeIp, littleNodeIp, sourceIp)
                .addCustomInfo(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal())
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.ISP, (byte) 1);

        MulticastNode receiveFrom = MulticastNode.valueOf(edgeIp);
        MsgContext context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        initMock();
        multicastService.removeSeaIdInfo(littleNodeDevice, seaId);

        processor.process(context);

        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(sourceIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(receiveFrom);
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        joinAckProcess(seaIdInfo);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(sourceIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos().get(receiveFrom);
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.IDLE;

        testHelper.initSeaIdInfo(null);

        // graftOkProcess(seaIdInfo);

        // multicastService.replayAck(context);
    }

    @Test
    public void test_littleNode_process_graftOk() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .setUrl(url)
                .setUpStreamNode(MulticastNode.valueOf(sourceIp))
                .setPrimary(MulticastConstant.StreamType.PRIMARY)
                .setSourcePeIp(Ip6Address.ZERO)
                .addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(edgeIp)));

        testHelper.initSeaIdInfo(seaIdInfo);
        graftOkProcess(seaIdInfo);
    }

    @Test
    public void test_little_node_process_join_when_treeLevel_invalid() {
        multicastService.removeSeaIdInfo(littleNodeDevice, seaId);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .setUrl(url)
                .setUpStreamNode(MulticastNode.valueOf(sourceIp))
                .setPrimary(MulticastConstant.StreamType.PRIMARY)
                .setSourcePeIp(Ip6Address.ZERO)
                .setTreeLevel(AppConfig.getMaxTreeLevel() - 1)
                .addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(edgeIp)));

        Ip6Address littleNodeIp1 = Ip6Address.valueOf("240e:e9:b804:4::11:12");

        testHelper.initSeaIdInfo(seaIdInfo);

        // treeLevel超了不处理, 间接嫁接join
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_INDIRECT, seaId, littleNodeIp1, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal())
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.ISP, (byte) 1);

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp1);
        MsgContext context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        initMock();
        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);

        assertNotNull(seaIdInfo);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertEquals(MulticastNode.valueOf(edgeIp), seaIdInfo.getDownStream(MulticastNode.valueOf(edgeIp)).getDownStreamNode());
        assertNull(seaIdInfo.getDownStream(receiveFrom));

        multicastService.removeSeaIdInfo(littleNodeDevice, seaId);
    }

    @Test
    public void test_little_node_process_joinIndirect_when_downstream_invalid() {
        multicastService.removeSeaIdInfo(littleNodeDevice, seaId);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .setUrl(url)
                .setUpStreamNode(MulticastNode.valueOf(sourceIp))
                .setPrimary(MulticastConstant.StreamType.PRIMARY)
                .setSourcePeIp(Ip6Address.ZERO)
                .setTreeLevel(2)
                .addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(edgeIp)));

        Ip6Address littleNodeIp1 = Ip6Address.valueOf("240e:e9:b804:4::11:12");
        Ip6Address littleNodeIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:22");
        Ip6Address littleNodeIp3 = Ip6Address.valueOf("240e:e9:b804:4::11:32");
        Ip6Address littleNodeIp4 = Ip6Address.valueOf("240e:e9:b804:4::11:42");
        // seaIdInfo.addDownStream(MulticastDownStream.valueOf())

        testHelper.initSeaIdInfo(seaIdInfo);
        initMock();

        // 处理间接嫁接join
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_INDIRECT, seaId, littleNodeIp1, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal())
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.ISP, (byte) 1);

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp1);
        MsgContext context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);

        assertNotNull(seaIdInfo);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream downStream = seaIdInfo.getDownStream(receiveFrom);
        assertEquals(receiveFrom, downStream.getDownStreamNode());
        assertEquals(MulticastDownStream.Type.INDIRECT, downStream.getType());

        // 两个间接下游
        MulticastDownStream multicastDownStream = MulticastDownStream.valueOf(littleNodeIp2, MulticastState.DownStreamState.SEND_GRAFT_OK).setType(MulticastDownStream.Type.INDIRECT);
        seaIdInfo.addDownStream(multicastDownStream);

        // 处理间接嫁接join
        msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_INDIRECT, seaId, littleNodeIp3, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));

        receiveFrom = MulticastNode.valueOf(littleNodeIp3);
        context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);

        assertNotNull(seaIdInfo);
        assertEquals(4, seaIdInfo.getDownStreamInfos().size());
        downStream = seaIdInfo.getDownStream(receiveFrom);
        assertEquals(receiveFrom, downStream.getDownStreamNode());
        assertEquals(MulticastDownStream.Type.INDIRECT, downStream.getType());

        long indirectDownstreamNum = seaIdInfo.getDownStreamInfos().values().stream()
                .filter(downStream1 -> Objects.equals(downStream1.getType(), MulticastDownStream.Type.INDIRECT))
                .count();
        assertEquals(3, indirectDownstreamNum);

        // 间接下游数量超了，不处理间接嫁接join
        msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_INDIRECT, seaId, littleNodeIp4, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));

        receiveFrom = MulticastNode.valueOf(littleNodeIp4);
        context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);

        assertNotNull(seaIdInfo);
        assertEquals(4, seaIdInfo.getDownStreamInfos().size());
        downStream = seaIdInfo.getDownStream(receiveFrom);
        assertNull(downStream);

        indirectDownstreamNum = seaIdInfo.getDownStreamInfos().values().stream()
                .filter(downStream1 -> Objects.equals(downStream1.getType(), MulticastDownStream.Type.INDIRECT))
                .count();
        assertEquals(3, indirectDownstreamNum);

        multicastService.removeSeaIdInfo(littleNodeDevice, seaId);
    }

    @Test
    public void test_little_node_process_request() {
        multicastService.removeSeaIdInfo(littleNodeDevice, seaId);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .setUrl(url)
                .setUpStreamNode(MulticastNode.valueOf(sourceIp))
                .setPrimary(MulticastConstant.StreamType.PRIMARY)
                .setSourcePeIp(Ip6Address.ZERO)
                .setTreeLevel(2)
                .addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(edgeIp)));

        Ip6Address littleNodeIp1 = Ip6Address.valueOf("240e:e9:b804:4::11:12");
        Ip6Address littleNodeIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:22");
        Ip6Address littleNodeIp3 = Ip6Address.valueOf("240e:e9:b804:4::11:32");
        Ip6Address littleNodeIp4 = Ip6Address.valueOf("240e:e9:b804:4::11:42");
        // seaIdInfo.addDownStream(MulticastDownStream.valueOf())

        testHelper.initSeaIdInfo(seaIdInfo);
        initMock();

        // 处理间接嫁接join
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_INDIRECT, seaId, littleNodeIp1, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp1);
        MsgContext context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);

        assertNotNull(seaIdInfo);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        MulticastDownStream downStream = seaIdInfo.getDownStream(receiveFrom);
        assertEquals(receiveFrom, downStream.getDownStreamNode());
        assertEquals(MulticastDownStream.Type.INDIRECT, downStream.getType());

        // 两个间接下游
        MulticastDownStream multicastDownStream = MulticastDownStream.valueOf(littleNodeIp2, MulticastState.DownStreamState.SEND_GRAFT_OK).setType(MulticastDownStream.Type.INDIRECT);
        seaIdInfo.addDownStream(multicastDownStream);

        // 处理间接嫁接join
        msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_INDIRECT, seaId, littleNodeIp3, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));

        receiveFrom = MulticastNode.valueOf(littleNodeIp3);
        context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);

        assertNotNull(seaIdInfo);
        assertEquals(4, seaIdInfo.getDownStreamInfos().size());
        downStream = seaIdInfo.getDownStream(receiveFrom);
        assertEquals(receiveFrom, downStream.getDownStreamNode());
        assertEquals(MulticastDownStream.Type.INDIRECT, downStream.getType());

        long indirectDownstreamNum = seaIdInfo.getDownStreamInfos().values().stream()
                .filter(downStream1 -> Objects.equals(downStream1.getType(), MulticastDownStream.Type.INDIRECT))
                .count();
        assertEquals(3, indirectDownstreamNum);

        // 间接下游数量超了，不处理间接嫁接join
        msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_INDIRECT, seaId, littleNodeIp4, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));

        receiveFrom = MulticastNode.valueOf(littleNodeIp4);
        context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);

        assertNotNull(seaIdInfo);
        assertEquals(4, seaIdInfo.getDownStreamInfos().size());
        downStream = seaIdInfo.getDownStream(receiveFrom);
        assertNull(downStream);

        indirectDownstreamNum = seaIdInfo.getDownStreamInfos().values().stream()
                .filter(downStream1 -> Objects.equals(downStream1.getType(), MulticastDownStream.Type.INDIRECT))
                .count();
        assertEquals(3, indirectDownstreamNum);

        multicastService.removeSeaIdInfo(littleNodeDevice, seaId);
    }

    @Test
    public void test_sourcePe_process_join_indirect() {
        processor = new JoinMsgProcessor();
        processor.setMulticastService(multicastService);

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_INDIRECT, seaId, littleNodeIp, sourceIp, sourceIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1));

        initMock();
        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(sourceDevice, receiveFrom, msg);

        processor.process(context);

        // assert
        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.IDLE);
        assert seaIdInfo.getTreeLevel() == 1;
        assert Arrays.equals(seaIdInfo.getUrl(), url);

        assertEquals(seaIdInfo.getUpStreamNode(), MulticastNode.valueOf(AppConfig.getSourcePort()));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(littleNodeIp));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.SEND_GRAFT_OK;


        // 处理graft-ack
        sourceGraftAckProcess();

        // assert
        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getTreeLevel() == 1;
        assert Arrays.equals(seaIdInfo.getUrl(), url);

        assert Objects.nonNull(seaIdInfo.getUpStreamNode());
        assert Objects.equals(seaIdInfo.getUpStreamNode(), MulticastNode.valueOf(AppConfig.getSourcePort()));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(littleNodeIp));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.SUCCESSFUL;

        sourceRequestAckProcess();

        // assert
        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SUCCESSFUL);
        assert seaIdInfo.getTreeLevel() == 1;
        assert Arrays.equals(seaIdInfo.getUrl(), url);

        assert Objects.nonNull(seaIdInfo.getUpStreamNode());
        assert Objects.equals(seaIdInfo.getUpStreamNode(), MulticastNode.valueOf(AppConfig.getSourcePort()));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(littleNodeIp));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.SUCCESSFUL;


    }

    @Test
    public void test_sourcePe_process_graft_ack() {
        testHelper.initSeaIdInfo(null);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(sourceDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.IDLE)
                .setUrl(url)
                .setTreeLevel(1)
                .setPrimary(MulticastConstant.StreamType.PRIMARY)
                .setSourcePeIp(Ip6Address.ZERO)
                .addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(littleNodeIp),
                        MulticastState.DownStreamState.SEND_GRAFT_OK));

        testHelper.initSeaIdInfo(seaIdInfo);

        initMock();

        // 处理graft-ack
        sourceGraftAckProcess();

        // assert
        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SEND_JOIN);
        assert seaIdInfo.getTreeLevel() == 1;
        assert Arrays.equals(seaIdInfo.getUrl(), url);

        assert Objects.nonNull(seaIdInfo.getUpStreamNode());
        assert Objects.equals(seaIdInfo.getUpStreamNode(), MulticastNode.valueOf(AppConfig.getSourcePort()));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(littleNodeIp));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.SUCCESSFUL;

        sourceRequestAckProcess();

        // assert
        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assert Objects.nonNull(seaIdInfo);
        assert seaIdInfo.getMulticastState().equals(MulticastState.SUCCESSFUL);
        assert seaIdInfo.getTreeLevel() == 1;
        assert Arrays.equals(seaIdInfo.getUrl(), url);

        assert Objects.nonNull(seaIdInfo.getUpStreamNode());
        assert Objects.equals(seaIdInfo.getUpStreamNode(), MulticastNode.valueOf(AppConfig.getSourcePort()));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(littleNodeIp));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.SUCCESSFUL;

    }

    private void sourceGraftAckProcess() {
        processor = new AckMsgProcessor();

        // MulticastCacheDaoImpl.init(database, taskExecuteService);
        multicastDao = MulticastCacheDaoImpl.getInstance();
        MulticastServiceImpl.init(deviceService, interfaceService, packetService, flowRuleService, flowTableIndexService,
                multicastDao, seaepService, taskExecuteService, applicationAlarmService, portStatisticsService);
        multicastService = MulticastServiceImpl.getInstance();
        processor.setMulticastService(MulticastServiceImpl.getInstance());

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_ACK, seaId, littleNodeIp, sourceIp, sourceIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(sourceDevice, receiveFrom, msg);

        processor.process(context);
    }

    private void sourceRequestAckProcess() {
        processor = new AckMsgProcessor();

        // MulticastCacheDaoImpl.init(database, taskExecuteService);
        multicastDao = MulticastCacheDaoImpl.getInstance();
        MulticastServiceImpl.init(deviceService, interfaceService, packetService, flowRuleService, flowTableIndexService,
                multicastDao, seaepService, taskExecuteService, applicationAlarmService, portStatisticsService);
        multicastService = MulticastServiceImpl.getInstance();
        processor.setMulticastService(MulticastServiceImpl.getInstance());

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_ACK, seaId, sourceIp, sourceIp, sourceIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));

        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getSourcePort());
        MsgContext context = MsgContext.createContext(sourceDevice, receiveFrom, msg);

        processor.process(context);
    }

    private void joinAckProcess(MulticastSeaIdInfo seaIdInfo) {
        processor = new AckMsgProcessor();

        // MulticastCacheDaoImpl.init(database, taskExecuteService);
        multicastDao = MulticastCacheDaoImpl.getInstance();
        MulticastServiceImpl.init(deviceService, interfaceService, packetService, flowRuleService, flowTableIndexService,
                multicastDao, seaepService, taskExecuteService, applicationAlarmService, portStatisticsService);
        multicastService = MulticastServiceImpl.getInstance();
        processor.setMulticastService(MulticastServiceImpl.getInstance());

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_ACK, seaId, sourceIp, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));

        MulticastNode receiveFrom = MulticastNode.valueOf(sourceIp);
        MsgContext context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        processor.process(context);
    }

    private void graftOkProcess(MulticastSeaIdInfo seaIdInfo) {
        processor = new GraftOKMsgProcessor();
        processor.setMulticastService(multicastService);

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, sourceIp, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, littleNodeIp.toOctets()));

        MulticastNode receiveFrom = MulticastNode.valueOf(sourceIp);
        MsgContext context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        initMock();

        processor.process(context);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(2, seaIdInfo.getTreeLevel());

        assert seaIdInfo.getUpStreamNode().equals(MulticastNode.valueOf(sourceIp));

        assert seaIdInfo.getDownStreamInfos().size() == 1;
        MulticastDownStream multicastDownStream = seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(edgeIp));
        assert multicastDownStream.getDownStreamState() == MulticastState.DownStreamState.SEND_GRAFT_OK;
    }


    private Set<Interface> getInterfaces() {
        Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
        return testHelper.getInterfaces(ipOrDeviceId);
    }

    @Test
    public void whenIdle() {
    }

    @Test
    public void whenSendJoin() {
    }

    @Test
    public void whenSendJoinIndirect() {
    }

    @Test
    public void whenSendJoinDtol() {
    }

    @Test
    public void whenSuccessful() {
    }
}