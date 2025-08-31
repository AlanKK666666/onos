package nnnmc.seanet.multicast.cli;

import junit.framework.TestCase;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.processor.MulticastCtlMsgProcessor;
import nnnmc.seanet.multicast.processor.RequestMsgProcessor;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import nnnmc.seanet.multicast.tool.TestHelper;
import org.easymock.*;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.contrib.java.lang.system.SystemOutRule;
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
import java.util.Optional;

import static org.hamcrest.core.StringContains.*;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.assertEquals;

@RunWith(EasyMockRunner.class)
public class QuerySeaIdInfoCommandTest extends TestCase {
    private QuerySeaIdInfoCommand querySeaIdInfoCommand = new QuerySeaIdInfoCommand();
    @Rule
    public final SystemOutRule log = new SystemOutRule().enableLog();


    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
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


    @Override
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

    @Test
    public void testDoExecute() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        initMock();
        log.clearLog();
        querySeaIdInfoCommand.doExecute();
        assertThat(log.getLog(), containsString("dont exist seaIdInfo for"));
    }

    @Test
    public void testDoExecuteWhenSeaIdInfoNotEmpty() {
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(sourceDevice, seaId);
        seaIdInfo.setUrl(url)
                .setMulticastState(MulticastState.SUCCESSFUL)
                .setIsp(Device.ISPType.CHINA_TELECOM)
                .setPrimary(MulticastConstant.StreamType.PRIMARY)
                .setTreeLevel(1);

        seaIdInfo.addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(littleNodeIp),
                MulticastState.DownStreamState.SUCCESSFUL));
        seaIdInfo.addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(edgeIp)));
        seaIdInfo.addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(500), MulticastState.DownStreamState.SEND_GRAFT_OK));
        MulticastSeaIdInfo seaIdInfo2 = new MulticastSeaIdInfo(sourceDevice,
                SeaId.valueOf("223409d02a2b58fc29243b865c661c42ea7dae8e"));
        seaIdInfo2.setUrl(url)
                .setMulticastState(MulticastState.SEND_JOIN)
                .setIsp(Device.ISPType.CHINA_TELECOM)
                .setPrimary(MulticastConstant.StreamType.PRIMARY)
                .setTreeLevel(1);

        seaIdInfo2.addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(1), MulticastState.DownStreamState.SEND_GRAFT_OK));
        seaIdInfo2.addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(edgeIp)));

        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.addSeaIdInfo(seaIdInfo2);
        testHelper.clearSeaIdIp(seaId);
        initMock();
        log.clearLog();
        querySeaIdInfoCommand.doExecute();
        assertThat(log.getLog(), containsString("have seaId num: " + 2));
    }
}