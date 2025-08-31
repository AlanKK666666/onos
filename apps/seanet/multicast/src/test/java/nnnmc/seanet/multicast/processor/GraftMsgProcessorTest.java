package nnnmc.seanet.multicast.processor;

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
import nnnmc.seanet.multicast.tool.TestHelper;
import org.easymock.*;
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
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.task.TaskExecuteService;

import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.Assert.*;
import static org.junit.Assert.assertEquals;

@RunWith(EasyMockRunner.class)
public class GraftMsgProcessorTest{
    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address littleNodeIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:21");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
    DeviceId littleNodeDevice2 = DeviceId.deviceId("pof:0000000000000021");
    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");
    SeaId littleNodeSeaId = AppConfig.getLittleProviderSeaId();
    byte[] url = {1, 2, 3, 4, 5, 6, 7, 8, 9};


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

    @TestSubject
    MulticastCtlMsgProcessor processor = new RequestMsgProcessor();


    @Before
    public void setUp() {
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
    public void test_ErrGraftOKMsg() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice,seaId);
        GraftOKMsgProcessor graftOKProcessor = new GraftOKMsgProcessor();
        graftOKProcessor.setMulticastService(MulticastServiceImpl.getInstance());

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, sourceIp, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.TREE_LEVEL, (byte) 2)
                .addCustomInfo(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal());

        MulticastNode receiveFrom = MulticastNode.valueOf(sourceIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        //no seaidinfo
        List<MsgContext> retMsgs =  graftOKProcessor.whenSendJoin(context,null);
        assertEquals(retMsgs.isEmpty(),true);

        //error msg-no cluster
        msg.removeCustomInfo(CustomInfoType.CLUSTER_FLAG);
        context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);
        retMsgs =  graftOKProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);

        //error msg-no join src ip
        msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));
        context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);
        retMsgs =  graftOKProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);

        //error msg-error join src ip
        msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, edgeIp.toOctets()));
        context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);
        retMsgs =  graftOKProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);

        //correct msg,no download
        msg.removeCustomInfo(CustomInfoType.JOIN_SRC_IP);
        msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, sourceIp.toOctets()));
        context = MsgContext.createContext(edgeDevice, receiveFrom, msg);
        retMsgs =  graftOKProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);

        //add downloadnode
        MulticastNode downStream = MulticastNode.valueOf(edgeIp);
        MulticastDownStream multicastDownStream = MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.IDLE);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .addDownStream(multicastDownStream);

        //correct msg,when null/idle
        retMsgs =  graftOKProcessor.whenNull(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  graftOKProcessor.whenIdle(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
    }

    @Test
    public void test_Edge_GraftFailedMsg() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        //add downloadnode
        MulticastNode downStream = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MulticastDownStream multicastDownStream = MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.IDLE);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .addDownStream(multicastDownStream);

        testHelper.initSeaIdInfo(seaIdInfo);

        initMock();

        seaIdInfo = multicastService.querySeaIdInfo(edgeDevice, seaId);
        assertNotNull(seaIdInfo);

        GraftFailedMsgProcessor graftFailedProcessor = new GraftFailedMsgProcessor();
        graftFailedProcessor.setMulticastService(MulticastServiceImpl.getInstance());

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, littleNodeIp, edgeIp, sourceIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.FAILED.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, edgeIp.toOctets()));

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        List<MsgContext> retMsgs = graftFailedProcessor.whenSendJoin(context, seaIdInfo);
        assertEquals(retMsgs.isEmpty(), true);

        MulticastServiceImpl.getInstance().updateMulticastState(littleNodeDevice, seaId, MulticastState.SUCCESSFUL, MulticastState.SEND_JOIN);
        retMsgs = graftFailedProcessor.whenSuccessful(context, seaIdInfo);
        assertEquals(retMsgs.isEmpty(), false);
        assertEquals(1, retMsgs.size());
        for (MsgContext retMsg : retMsgs) {
            assertEquals(downStream, retMsg.sendTo());
        }
        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);
    }

    @Test
    public void test_NOTEdge_GraftFailedMsg() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        //add downloadnode
        MulticastNode downStream = MulticastNode.valueOf(edgeIp);
        MulticastDownStream multicastDownStream = MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.IDLE);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .addDownStream(multicastDownStream);

        testHelper.initSeaIdInfo(seaIdInfo);

        initMock();

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        GraftFailedMsgProcessor graftFailedProcessor = new GraftFailedMsgProcessor();
        graftFailedProcessor.setMulticastService(MulticastServiceImpl.getInstance());

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, sourceIp, littleNodeIp, littleNodeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.FAILED.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, littleNodeIp.toOctets()));

        MulticastNode receiveFrom = MulticastNode.valueOf(sourceIp);
        MsgContext context = MsgContext.createContext(littleNodeDevice, receiveFrom, msg);

        List<MsgContext> retMsgs =  graftFailedProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),false);
        MsgContext retMsgContext = retMsgs.get(0);
        assertEquals(retMsgContext.sendTo().getIpValue().equals(edgeIp),true);
        MulticastCtlMsg retMsg = retMsgContext.getMsg();
        assertEquals(retMsg.getMsgType().equals(MulticastCtlMsgType.GRAFT_FAILED),true);
        assertTrue(retMsg.checkCustomInfo(CustomInfoType.GRAFT_FLAG));
        assertEquals(retMsg.getCustomInfo(CustomInfoType.GRAFT_FLAG).get().getValue()[0],(byte)CustomInfoType.GraftFlagType.FAILED.ordinal());
        assertTrue(retMsg.checkCustomInfo(CustomInfoType.JOIN_SRC_IP));
        byte[] joinSrcIP = retMsg.getCustomInfo(CustomInfoType.JOIN_SRC_IP).get().getValue();
        assertArrayEquals(joinSrcIP,edgeIp.toOctets());

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);
    }

    @Test
    public void test_ErrGraftFailedMsg() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice,seaId);
        GraftFailedMsgProcessor graftFailedProcessor = new GraftFailedMsgProcessor();
        graftFailedProcessor.setMulticastService(MulticastServiceImpl.getInstance());

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, littleNodeIp, edgeIp, sourceIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.FAILED.ordinal()));

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        //no seaidinfo
        List<MsgContext> retMsgs =  graftFailedProcessor.whenSendJoin(context,null);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  graftFailedProcessor.whenSuccessful(context,null);
        assertEquals(retMsgs.isEmpty(),true);

        //error msg-no cluster
        msg.removeCustomInfo(CustomInfoType.CLUSTER_FLAG);
        context = MsgContext.createContext(edgeDevice, receiveFrom, msg);
        retMsgs =  graftFailedProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  graftFailedProcessor.whenSuccessful(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);

        //error msg-no join src ip
        msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));
        context = MsgContext.createContext(edgeDevice, receiveFrom, msg);
        retMsgs =  graftFailedProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  graftFailedProcessor.whenSuccessful(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);

        //error msg-error join src ip
        msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, sourceIp.toOctets()));
        context = MsgContext.createContext(edgeDevice, receiveFrom, msg);
        retMsgs =  graftFailedProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  graftFailedProcessor.whenSuccessful(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);

        //correct msg,no download
        msg.removeCustomInfo(CustomInfoType.JOIN_SRC_IP);
        msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, edgeIp.toOctets()));
        context = MsgContext.createContext(edgeDevice, receiveFrom, msg);
        retMsgs =  graftFailedProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  graftFailedProcessor.whenSuccessful(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
    }

    @Test
    public void test_GraftMsgProcessor() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice,seaId);
        GraftMsgProcessor graftMsgProcessor = new GraftMsgProcessor();
        graftMsgProcessor.setMulticastService(MulticastServiceImpl.getInstance());

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_INDIRECT, seaId, littleNodeIp, edgeIp, sourceIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.INDIRECT.ordinal()));

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        //no seaidinfo
        List<MsgContext> retMsgs =  graftMsgProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  graftMsgProcessor.whenSuccessful(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  graftMsgProcessor.whenNull(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  graftMsgProcessor.whenIdle(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);

    }

    @Test
    public void test_GraftOK_When_SEAIDNULL() {
        testHelper.initSeaIdInfo(null);
        initMock();

        processGraftOkMsg();
        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(edgeDevice,seaId);
        assertNull(seaIdInfo);
    }

    private MsgContext processGraftOkMsg() {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, littleNodeIp, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, edgeIp.toOctets()));

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(littleNodeIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        processor.process(context);
        return context;
    }

}