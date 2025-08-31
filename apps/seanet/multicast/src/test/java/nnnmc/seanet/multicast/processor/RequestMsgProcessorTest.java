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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(EasyMockRunner.class)
public class RequestMsgProcessorTest{
    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address edgeIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:12");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address littleNodeIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:21");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId edgeDevice2 = DeviceId.deviceId("pof:0000000000000012");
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
    public void test_RequestMsg_WhenNull() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());
        AppConfig.parseSelectNodeStrategies("1:2,2:2,3:2,4:1");
        initMock();

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId)
                .setMulticastState(MulticastState.NULL)
                .setUpStreamNode(MulticastNode.valueOf(littleNodeIp));
        RequestMsgProcessor requestMsgProcessor = new RequestMsgProcessor();
        requestMsgProcessor.setMulticastService(MulticastServiceImpl.getInstance());

        //create request msg
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.REQUEST, seaId, Ip6Address.ZERO, edgeIp, edgeIp)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.ISP, (byte) 1)
                .addCustomInfo(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets());
        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        //no source pe
        msg.removeCustomInfo(CustomInfoType.SOURCE_PE_IP);
        context = MsgContext.createContext(edgeDevice, receiveFrom, msg);
        List<MsgContext> retMsgs =  requestMsgProcessor.whenIdle(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  requestMsgProcessor.whenNull(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        retMsgs =  requestMsgProcessor.whenSendJoin(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);

        //ack test
        AckMsgProcessor ackMsgProcessor = new AckMsgProcessor();
        ackMsgProcessor.setMulticastService(MulticastServiceImpl.getInstance());
        MulticastCtlMsg joinACKMsg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_ACK, seaId, littleNodeIp, edgeIp, edgeIp)
                        .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));
        MsgContext joinACKContext = MsgContext.createContext(edgeDevice, receiveFrom, joinACKMsg);
        retMsgs =  ackMsgProcessor.whenNull(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
        seaIdInfo.setMulticastState(MulticastState.IDLE);
        retMsgs =  ackMsgProcessor.whenIdle(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);

        testHelper.initSeaIdInfo(null);
    }

    @Test
    public void test_RequestMsg_WhenSuccess() {
        MulticastNode downStream = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MulticastDownStream multicastDownStream = MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.SUCCESSFUL);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId)
                .setMulticastState(MulticastState.SUCCESSFUL)
                .setUpStreamNode(MulticastNode.valueOf(littleNodeIp));
        seaIdInfo.addDownStream(multicastDownStream);

        testHelper.initSeaIdInfo(seaIdInfo);

        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());
        initMock();

        RequestMsgProcessor requestMsgProcessor = new RequestMsgProcessor();
        requestMsgProcessor.setMulticastService(MulticastServiceImpl.getInstance());

        //create request msg
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.REQUEST, seaId, Ip6Address.ZERO, edgeIp, edgeIp)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) 1))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets()));
        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);

        //correct msg
        List<MsgContext> retMsgs =  requestMsgProcessor.whenSuccessful(context,seaIdInfo);
        assertEquals(retMsgs.isEmpty(),true);
    }

}