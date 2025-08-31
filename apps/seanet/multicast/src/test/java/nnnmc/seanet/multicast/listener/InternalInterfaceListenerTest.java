package nnnmc.seanet.multicast.listener;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.processor.MulticastCtlMsgProcessor;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import nnnmc.seanet.multicast.tool.TestHelper;
import nnnmc.seanet.multicast.utils.ClusterHelper;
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
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.db.IDatabase;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.MastershipRole;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.task.TaskExecuteService;

import java.nio.ByteBuffer;
import java.util.Set;

import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class InternalInterfaceListenerTest {
    @TestSubject
    InternalInterfaceListener interfaceListener;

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

    @Mock(type = MockType.NICE)
    private MastershipService mastershipService;

    @Mock(type = MockType.NICE)
    private ClusterService clusterService;

    // @Mock(MockType.NICE)
    private MulticastService multicastService;// = MulticastServiceImpl.getInstance();

    private MulticastCacheDaoImpl multicastDao;
    private TestHelper testHelper = new TestHelper();

    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address littleNodeIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:21");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");
    Ip6Address middleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:4");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");
    SeaId littleNodeSeaId = AppConfig.getLittleProviderSeaId();
    byte[] url = {1, 2, 3, 4, 5, 6, 7, 8, 9};
    byte defaultIsp = (byte) Device.ISPType.CHINA_TELECOM.ordinal();


    @Before
    public void setUp() {
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.BASE_ROUTING.ordinal());
        AppConfig.parseSourcePeIp(sourceDevice.toString());

        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.addLittleNode(littleNodeIp, littleNodeDevice);
        // testHelper.addLittleNode(littleNodeIp2, littleNodeDevice);
        testHelper.addSourceNode(sourceIp, sourceDevice);

        // MulticastCacheDaoImpl.init(database, taskExecuteService);
        multicastDao = MulticastCacheDaoImpl.getInstance();
        MulticastServiceImpl.init(deviceService, interfaceService, packetService, flowRuleService, flowTableIndexService,
                multicastDao, seaepService, taskExecuteService, applicationAlarmService, portStatisticsService);
        multicastService = MulticastServiceImpl.getInstance();
        interfaceListener = new InternalInterfaceListener(multicastService);

        for (MulticastCtlMsgProcessor processor : MulticastCtlMsgProcessorFactory.getAllProcessor()) {
            processor.setMulticastService(MulticastServiceImpl.getInstance());
        }

        testHelper.initDeviceLoad(AppConfig.LoadLevel.DIRECT);
        ClusterHelper.init(mastershipService, clusterService);
    }

    private void initMock() {
        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject())).andAnswer(() -> {
            DeviceId deviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getDevice(deviceId);
        }).anyTimes();
        EasyMock.expect(seaepService.getIpsFromCache(EasyMock.anyObject(),EasyMock.anyObject())).andAnswer(() -> {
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
        EasyMock.expect(mastershipService.getLocalRole(EasyMock.anyObject())).andReturn(MastershipRole.MASTER).anyTimes();
        EasyMock.expect(mastershipService.isLocalMaster(EasyMock.anyObject())).andReturn(true).anyTimes();

        EasyMock.verify();
        EasyMock.replay(deviceService, seaepService, interfaceService, packetService, database, flowTableIndexService,
                mastershipService);
    }

    @Test
    public void process_update_when_dont_exist_seaId() {
        Set<Interface> oriInterface = testHelper.getInterfaces(littleNodeIp);
        Set<Interface> newInterface = testHelper.getInterfaces(sourceIp);
        interfaceListener.event(new InterfaceEvent(InterfaceEvent.Type.INTERFACE_UPDATED,
                (Interface) newInterface.toArray()[0], (Interface) oriInterface.toArray()[0]));
    }

    @Test
    public void process_update_when_exist_seaId() {
        MulticastNode downStreamNode = MulticastNode.valueOf(edgeIp);
        Ip6Address oriIp = littleNodeIp;
        Ip6Address newIp = sourceIp;

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(testHelper.getDevice(newIp), seaId);
        MulticastDownStream downStream = MulticastDownStream.valueOf(downStreamNode, MulticastState.DownStreamState.IDLE);
        downStream.setLocalIp(oriIp);

        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .setUrl(url)
                .addDownStream(downStream);

        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);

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
                TestHelper.checkGraft(msg);
            }else if (msg.getMsgType().isJoin()) {
                TestHelper.checkJoin(msg);
            }
            else if (msg.getMsgType().getMsgFlag()== MulticastCtlMsgType.UPDATE_IP.getMsgFlag()){
                TestHelper.checkUpdate(msg);
                //download:edge ip
                assertTrue(Ip6Address.valueOf(((IPv6)ip).getDestinationAddress()).equals(edgeIp));
            }
            return null;
        }).times(1,1);
        initMock();

        Set<Interface> oriInterface = testHelper.getInterfaces(oriIp);
        Set<Interface> newInterface = testHelper.getInterfaces(newIp);
        interfaceListener.event(new InterfaceEvent(InterfaceEvent.Type.INTERFACE_UPDATED,
                (Interface) newInterface.toArray()[0], (Interface) oriInterface.toArray()[0]));

        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertNull(seaIdInfo.getUpStreamNode());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(downStream.getDownStreamNode(), seaIdInfo.getDownStream(downStreamNode).getDownStreamNode());
        assertEquals(newIp, seaIdInfo.getDownStream(downStreamNode).getLocalIp());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStreamNode).getDownStreamState());

        testHelper.initSeaIdInfo(null);
    }

    @Test
    public void process_update_when_exist_seaId_Successful() {
        MulticastNode downStreamNode = MulticastNode.valueOf(edgeIp);
        Ip6Address oriIp = littleNodeIp;
        Ip6Address newIp = sourceIp;

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(testHelper.getDevice(newIp), seaId);
        MulticastDownStream downStream = MulticastDownStream.valueOf(downStreamNode, MulticastState.DownStreamState.IDLE);
        downStream.setLocalIp(oriIp);

        seaIdInfo.setMulticastState(MulticastState.SUCCESSFUL)
                .setUrl(url)
                .addDownStream(downStream);

        seaIdInfo.setUpStreamNode(MulticastNode.valueOf(sourceIp));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);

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
                TestHelper.checkGraft(msg);
            }else if (msg.getMsgType().isJoin()) {
                TestHelper.checkJoin(msg);
            }
            else if (msg.getMsgType().getMsgFlag()== MulticastCtlMsgType.UPDATE_IP.getMsgFlag()){
                TestHelper.checkUpdate(msg);
                //upstream:sourceip,download:littleip
                assertTrue(Ip6Address.valueOf(((IPv6)ip).getDestinationAddress()).equals(sourceIp)||
                        Ip6Address.valueOf(((IPv6)ip).getDestinationAddress()).equals(edgeIp));
            }
            return null;
        }).times(2,2);
        initMock();

        Set<Interface> oriInterface = testHelper.getInterfaces(oriIp);
        Set<Interface> newInterface = testHelper.getInterfaces(newIp);
        interfaceListener.event(new InterfaceEvent(InterfaceEvent.Type.INTERFACE_UPDATED,
                (Interface) newInterface.toArray()[0], (Interface) oriInterface.toArray()[0]));

        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(downStream.getDownStreamNode(), seaIdInfo.getDownStream(downStreamNode).getDownStreamNode());
        assertEquals(newIp, seaIdInfo.getDownStream(downStreamNode).getLocalIp());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStreamNode).getDownStreamState());

        testHelper.initSeaIdInfo(null);
    }
}