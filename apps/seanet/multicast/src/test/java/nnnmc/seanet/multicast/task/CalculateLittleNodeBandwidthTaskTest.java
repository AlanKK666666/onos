package nnnmc.seanet.multicast.task;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.bean.*;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.seaep.SeaepLevel;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import nnnmc.seanet.multicast.tool.TestHelper;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DefaultPortStatistics;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.statistic.DefaultLoad;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.task.TaskExecuteService;

import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class CalculateLittleNodeBandwidthTaskTest {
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
    private FlowTableIndexService flowTableIndexService;

    @Mock(type = MockType.NICE)
    PortStatisticsService portStatisticsService;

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
    private final int QUERY_INTERNAL = OsgiPropertyConstants.CALCULATE_LITTLE_NODE_BANDWIDTH_INTERVAL;

    private CalculateLittleNodeBandwidthTask calculateLittleNodeBandwidthTask;
    private MulticastService multicastService;
    private static AppConfig.LoadLevel loadLevel = AppConfig.LoadLevel.DIRECT;
    private static final AtomicBoolean firstAdd = new AtomicBoolean(true);

    @Before
    public void setUp() {
        initConfig();
        // MulticastDaoImpl.init(database, taskExecuteService);
        multicastDao = MulticastCacheDaoImpl.getInstance();
        MulticastServiceImpl.init(deviceService, interfaceService, packetService, flowRuleService, flowTableIndexService,
                multicastDao, seaepService, taskExecuteService, applicationAlarmService, portStatisticsService);
        multicastService = MulticastServiceImpl.getInstance();

        calculateLittleNodeBandwidthTask = new CalculateLittleNodeBandwidthTask(multicastService, seaepService);
    }

    private void initConfig(){
        String jsonString = "{\n" +
                "    \"common\": {\n" +
                "        \"seaepLevel1Na\": {\n" +
                "            \"2002::2\": \"pof:0000000000000001\"\n" +
                "        },\n" +
                "        \"seaepLevel1Port\": 10061\n" +
                "    },\n" +
                "    \"multicast\": {\n" +
                "        \"sourcePe\": \"pof:0000000000000003\"\n" +
                "    }\n" +
                "}";

        try {
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(jsonString);

            if (jsonNode.isObject()) {
                ObjectNode config = (ObjectNode) jsonNode;
                AppConfig.parseRemoteConfig(config);
                assertTrue(AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_C1).iterator().next().getIp().equals(IpAddress.valueOf("2002::2")));
                assertEquals(AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_C1).iterator().next().getPort(),10061);
                assertTrue(AppConfig.isSourcePe(DeviceId.deviceId("pof:0000000000000003")));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @After
    public void tearDown() {
        multicastService.removeNodeInfo();
    }

    @Test
    public void test_add_littleNode_bandwidth() {
        firstAdd.set(true);
        testHelper.addLittleNode(littleNodeIp, littleNodeDevice);
        // testHelper.initDeviceLoad(littleNodeDevice, );

        initMock();

        calculateLittleNodeBandwidthTask.run();
    }

    @Test
    public void test_update_littleNode_bandwidth() {
        firstAdd.set(true);

        initMock();
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.addLittleNode(littleNodeIp, littleNodeDevice);
        testHelper.addSourceNode(sourceIp, sourceDevice);
        multicastService.updateDevice(edgeDevice,true);
        multicastService.updateDevice(littleNodeDevice,true);
        multicastService.updateDevice(sourceDevice,true);

        calculateLittleNodeBandwidthTask.run();

        try {
            Thread.sleep(QUERY_INTERNAL);
        } catch (InterruptedException e) {
        }

        firstAdd.set(false);
        calculateLittleNodeBandwidthTask.run();
        System.out.println("multicastService.getLoadValue:"+multicastService.getLoadLevel(littleNodeDevice).get());

        //add seaidinfo
        MulticastNode downStream = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MulticastNode downStream2 = MulticastNode.valueOf(edgeIp);
        MulticastDownStream multicastDownStream = MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.IDLE);
        MulticastDownStream multicastDownStream2 = MulticastDownStream.valueOf(downStream2, MulticastState.DownStreamState.IDLE);
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SUCCESSFUL)
                .addDownStream(multicastDownStream);

        calculateLittleNodeBandwidthTask.run();
        multicastService.addSeaIdInfo(seaIdInfo);

        System.out.println("test one idle download node");
        multicastService.calculateCurrentInfo(littleNodeDevice, littleNodeIp);
        System.out.println("multicastService.getLoadValue:" + multicastService.getLoadLevel(littleNodeDevice).get());

        System.out.println("test three idle download nodes");
        seaIdInfo.addDownStream(multicastDownStream2);
        seaIdInfo.addDownStream(MulticastNode.valueOf(sourceIp));
        multicastService.calculateCurrentInfo(littleNodeDevice, littleNodeIp);
        System.out.println("multicastService.getLoadValue:" + multicastService.getLoadLevel(littleNodeDevice).get());

        multicastService.removeSeaIdInfo(littleNodeDevice, seaId);
    }

    private void initMock() {
        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject())).andAnswer(() -> {
            DeviceId deviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getDevice(deviceId);
        }).anyTimes();
        EasyMock.expect(deviceService.getPortStatistics(EasyMock.anyObject())).andAnswer(() -> {
            DeviceId deviceId = EasyMock.getCurrentArgument(0);
            DefaultPortStatistics portStatistics = getDefaultPortStatistics(deviceId);
            return Collections.singletonList(portStatistics);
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

        EasyMock.expect(portStatisticsService.egressLoad(EasyMock.anyObject())).andAnswer(() -> {
            return new DefaultLoad(100, 50, 1, TimeUnit.SECONDS);
        }).anyTimes();
        EasyMock.expect(portStatisticsService.highRelLoad(EasyMock.anyObject())).andAnswer(() -> {
            return new DefaultLoad(100, 50, 100, 49);
        }).anyTimes();

        EasyMock.verify();
        EasyMock.replay(deviceService, seaepService, interfaceService, packetService, database, flowTableIndexService,
                applicationAlarmService, portStatisticsService);
    }

    private static DefaultPortStatistics getDefaultPortStatistics(DeviceId deviceId) {
        DefaultPortStatistics.Builder builder = DefaultPortStatistics.builder()
                .setDeviceId(deviceId)
                .setPort(PortNumber.P0);

        if (!firstAdd.get()) {
            builder.setBytesSent(100)
                    .setBytesReceived(100)
                    .setPacketsReceived(20)
                    .setPacketsSent(20);
        }
        return builder.build();

    }
}