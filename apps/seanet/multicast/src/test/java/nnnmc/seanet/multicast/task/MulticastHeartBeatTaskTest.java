package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.processor.MulticastCtlMsgProcessor;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import nnnmc.seanet.multicast.tool.BeanTools;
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
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.db.IDatabase;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.MastershipRole;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.task.TaskExecuteService;

import java.nio.ByteBuffer;
import java.util.Date;
import java.util.Optional;

import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class MulticastHeartBeatTaskTest {
    MulticastService multicastService = MulticastServiceImpl.getInstance();

    @TestSubject
    MulticastHeartBeatTask heartBeatTask = MulticastHeartBeatTask.valueOf(multicastService);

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
    @Mock(type = MockType.NICE)
    MastershipService mastershipService;
    @Mock(type = MockType.NICE)
    ClusterService clusterService;

    private MulticastCacheDaoImpl multicastDao;

    private TestHelper testHelper = new TestHelper();

    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");
    Ip6Address middleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:4");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");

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

        ClusterHelper.init(mastershipService, clusterService);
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

        EasyMock.expect(applicationAlarmService.sendAlarm(EasyMock.anyObject()))
                .andReturn(true);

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

                assertEquals((Integer) 1, num.orElse(0));
            }
            return null;
        }).anyTimes();

        EasyMock.expect(mastershipService.getLocalRole(EasyMock.anyObject())).andReturn(MastershipRole.MASTER).anyTimes();

        EasyMock.verify();
        EasyMock.replay(deviceService, seaepService, interfaceService, packetService, database, flowTableIndexService,
                applicationAlarmService, mastershipService);
    }

    @Test
    public void test_downStream_not_timeout() {
        MulticastNode downStream = MulticastNode.valueOf(edgeIp);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .setUpStreamNode(MulticastNode.valueOf(sourceIp))
                .addDownStream(MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.IDLE));
        testHelper.initSeaIdInfo(seaIdInfo);

        initMock();

        heartBeatTask.run();

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(MulticastNode.valueOf(sourceIp), seaIdInfo.getUpStreamNode());

        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream).getDownStreamState());

        testHelper.initSeaIdInfo(null);
    }

    @Test
    public void test_downStream_timeout() {
        MulticastNode downStream = MulticastNode.valueOf(edgeIp);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .setUpStreamNode(MulticastNode.valueOf(sourceIp))
                .addDownStream(MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.IDLE));

        BeanTools.setValue(seaIdInfo.getDownStream(downStream), "timeout",
                new Date(System.currentTimeMillis() - AppConfig.getHeartbeatTimeout() - 1));

        testHelper.initSeaIdInfo(seaIdInfo);

        initMock();

        heartBeatTask.run();

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        testHelper.initSeaIdInfo(null);
    }

    @Test
    public void test_multi_downStream_timeout() {
        AppConfig.setHeartbeatTimeout(1);
        MulticastNode downStream = MulticastNode.valueOf(edgeIp);
        MulticastNode downStream2 = MulticastNode.valueOf(AppConfig.getCltManagerPort());

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .setUpStreamNode(MulticastNode.valueOf(sourceIp))
                .addDownStream(MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.IDLE));

        seaIdInfo.addDownStream(MulticastDownStream.valueOf(downStream2));

        BeanTools.setValue(seaIdInfo.getDownStream(downStream), "timeout",
                new Date(System.currentTimeMillis() - AppConfig.getHeartbeatTimeout() - 1));
        BeanTools.setValue(seaIdInfo.getDownStream(downStream2), "timeout",
                new Date(System.currentTimeMillis() - AppConfig.getHeartbeatTimeout() - 1));

        testHelper.initSeaIdInfo(seaIdInfo);

        initMock();

        heartBeatTask.run();

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        testHelper.initSeaIdInfo(null);

        AppConfig.setHeartbeatTimeout(OsgiPropertyConstants.HEARTBEAT_TIMEOUT);
    }
}