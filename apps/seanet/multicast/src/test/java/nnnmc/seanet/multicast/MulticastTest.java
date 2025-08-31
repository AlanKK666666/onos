package nnnmc.seanet.multicast;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.benmanes.caffeine.cache.Cache;
import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.multicast.bean.*;
import nnnmc.seanet.multicast.constant.*;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.processor.MulticastCtlMsgProcessor;
import nnnmc.seanet.multicast.processor.MulticastPacketProcessor;
import nnnmc.seanet.multicast.seaep.*;
import nnnmc.seanet.multicast.service.MulticastFlowService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastFlowServiceImpl;
import nnnmc.seanet.multicast.task.MulticastCtlTask;
import nnnmc.seanet.multicast.task.MulticastCtlTaskEle;
import nnnmc.seanet.multicast.task.SeaepFailedMsgTask;
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.tool.BeanTools;
import nnnmc.seanet.multicast.tool.TestHelper;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.easymock.*;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.contrib.java.lang.system.SystemOutRule;
import org.junit.runner.RunWith;
import org.onlab.packet.*;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cfg.ConfigProperty;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.DefaultControllerNode;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.CoreService;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.db.IDatabase;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.*;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.*;
import org.onosproject.net.socket.SocketService;
import org.onosproject.net.statistic.DefaultLoad;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.task.ScheduleTask;
import org.onosproject.task.TaskExecuteService;
import org.osgi.service.component.ComponentContext;
import org.quartz.JobKey;
import org.quartz.impl.RemoteScheduler;

import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.core.StringContains.containsString;
import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class MulticastTest {
    @Mock(type = MockType.NICE)
    private MastershipService mastershipService;

    @Mock(type = MockType.NICE)
    private DeviceService deviceService;

    @Mock(type = MockType.NICE)
    private InterfaceService interfaceService;

    @Mock(type = MockType.NICE)
    private PacketService packetService;

    @Mock(type = MockType.NICE)
    private IDatabase database;

    @Mock(type = MockType.NICE)
    private TaskExecuteService taskExecuteService;

    @Mock(type = MockType.NICE)
    private SocketService socketService;

    @Mock(type = MockType.NICE)
    private ApplicationAlarmService applicationAlarmService;

    @Mock(type = MockType.NICE)
    private FlowRuleService flowRuleService;

    @Mock(type = MockType.NICE)
    FlowTableIndexService flowTableIndexService;

    @Mock(type = MockType.NICE)
    private ComponentContext componentContext;

    @Mock(type = MockType.NICE)
    private CoreService coreService;

    @Mock(type = MockType.NICE)
    private ClusterService clusterService;

    @Mock(type = MockType.NICE)
    private ComponentConfigService componentConfigService;

    @Mock(type = MockType.NICE)
    private ConfigService configService;

    @Mock(type = MockType.NICE)
    private SeaepService seaepService;
    @Mock(type = MockType.NICE)
    private PortStatisticsService portStatisticsService;

    @Rule
    public final SystemOutRule log = new SystemOutRule().enableLog();

    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address littleNodeIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:22");
    Ip6Address littleNodeIp3 = Ip6Address.valueOf("240e:e9:b804:4::11:23");
    Ip6Address littleNodeIp4 = Ip6Address.valueOf("240e:e9:b804:4::11:24");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
    DeviceId littleNodeDevice2 = DeviceId.deviceId("pof:0000000000000022");
    DeviceId littleNodeDevice3 = DeviceId.deviceId("pof:0000000000000023");
    DeviceId littleNodeDevice4 = DeviceId.deviceId("pof:0000000000000024");

    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");
    byte[] url = {1, 2, 3, 4, 5, 6, 7, 8, 9};
    Device.ISPType isp = Device.ISPType.CHINA_TELECOM;

    private static final DefaultApplicationId APP_ID =
            new DefaultApplicationId(1000, "testMulticast");

    private static final NodeId nodeId = NodeId.nodeId("a");

    private static final int joinCustominfoSize = 5;

    @TestSubject
    private Multicast multicast = new Multicast();

    private TestHelper testHelper = new TestHelper();
    final Map<ScheduleTask, SeaepMsgTask> seaepTaskMap = new HashMap<>();
    List<DeviceListener> deviceListeners = new ArrayList<>();

    private final Map<DeviceId, List<FlowRule>> flowRuleMap = new ConcurrentHashMap<>();

    @Before
    public void setUp() {
        // testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.addLittleNode(littleNodeIp, littleNodeDevice);
        testHelper.addSourceNode(sourceIp, sourceDevice);

        testHelper.initDeviceLoad(AppConfig.LoadLevel.DIRECT);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);

        seaepTaskMap.clear();
        deviceListeners.clear();
    }

    private void initMock() {
        EasyMock.expect(coreService.registerApplication(EasyMock.anyString())).andAnswer(() -> {
            return APP_ID;
        }).anyTimes();
        EasyMock.expect(coreService.getAppId(EasyMock.anyShort())).andAnswer(() -> {
            return APP_ID;
        }).anyTimes();
        EasyMock.expect(coreService.getAppId(EasyMock.anyString())).andAnswer(() -> {
            return APP_ID;
        }).anyTimes();

        EasyMock.expect(mastershipService.getMasterFor(EasyMock.anyObject())).andAnswer(() -> {
            return nodeId;
        }).anyTimes();

        EasyMock.expect(mastershipService.isLocalMaster(EasyMock.anyObject())).andAnswer(() -> {
            return true;
        }).anyTimes();

        EasyMock.expect(clusterService.getLocalNode()).andAnswer(() -> {
            return new DefaultControllerNode(nodeId, IpAddress.valueOf(0));
        }).anyTimes();

        EasyMock.expect(componentConfigService.getProperties(EasyMock.anyString())).andAnswer(() -> {
            Set<ConfigProperty> configProperties = new HashSet<>();
            ConfigProperty configProperty = ConfigProperty.defineProperty(OsgiPropertyConstants.littleProviderName, ConfigProperty.Type.STRING, "testLittleProviderName", "test");
            configProperties.add(configProperty);
            configProperty = ConfigProperty.defineProperty(OsgiPropertyConstants.indirectLoadRange, ConfigProperty.Type.STRING, "0.4,0.5", "test");
            configProperties.add(configProperty);
            configProperty = ConfigProperty.defineProperty(OsgiPropertyConstants.seaepRetryTimes, ConfigProperty.Type.INTEGER,"1","test");
            configProperties.add(configProperty);
            configProperty = ConfigProperty.defineProperty(OsgiPropertyConstants.checkSeqNum, ConfigProperty.Type.BOOLEAN,"true","checkSeqNum");
            configProperties.add(configProperty);
            return configProperties;
        }).anyTimes();

        EasyMock.expect(configService.getConfig(EasyMock.anyString())).andAnswer(() -> {
            return null;
        }).anyTimes();

        EasyMock.expect(taskExecuteService.scheduleAtFixedRate(EasyMock.anyObject(), EasyMock.anyLong(), EasyMock.anyLong(), EasyMock.anyObject())).andAnswer(() -> {
            return new ScheduleTask(new RemoteScheduler("testschedule","127.0.0.1",2222),new JobKey("Test"));
        }).anyTimes();
        EasyMock.expect(taskExecuteService.schedule(EasyMock.anyObject(), EasyMock.anyInt(), EasyMock.anyObject(TimeUnit.class))).andAnswer(() -> {
            Object[] arguments = EasyMock.getCurrentArguments();
            SeaepMsgTask seaepMsgTask = (SeaepMsgTask) arguments[0];
            ScheduleTask scheduleTask = new ScheduleTask(new RemoteScheduler("testschedule", "127.0.0.1", 2222), new JobKey("Test"));
            seaepTaskMap.put(scheduleTask, seaepMsgTask);
            return scheduleTask;
        }).anyTimes();

        EasyMock.expect(taskExecuteService.schedule(EasyMock.anyObject())).andAnswer(() -> {
            Runnable runnable = EasyMock.getCurrentArgument(0);
            runnable.run();
            return null;
        }).anyTimes();
        taskExecuteService.execute(EasyMock.anyObject(), EasyMock.anyObject());
        EasyMock.expectLastCall().andAnswer(() -> {
            Runnable runnable = EasyMock.getCurrentArgument(0);
            runnable.run();
            return null;
        }).anyTimes();

        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject())).andAnswer(() -> {
            DeviceId deviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getDevice(deviceId);
        }).anyTimes();
        EasyMock.expect(deviceService.getAvailableDevices()).andAnswer(() -> {
            return testHelper.getDevices();
        }).anyTimes();
        EasyMock.expect(deviceService.isAvailable(EasyMock.anyObject())).andAnswer(() -> {
            DeviceId deviceId = EasyMock.getCurrentArgument(0);
            return testHelper.isDeviceAvailable(deviceId);
        }).anyTimes();

        EasyMock.expect(applicationAlarmService.sendAlarm(EasyMock.anyObject())).andAnswer(() -> {
            AlarmInfo alarmInfo = EasyMock.getCurrentArgument(0);
            boolean isTypeCorrect = alarmInfo.getType().equals(MulticastAlarmType.SEAEPQUERY_NORESP) ||
                    alarmInfo.getType().equals(MulticastAlarmType.SEAEPREGISTER_ERROR) ||
                    alarmInfo.getType().equals(MulticastAlarmType.JOIN_ERROR) ||
                    alarmInfo.getType().equals(MulticastAlarmType.HB_ABNORMAL) ||
                    alarmInfo.getType().equals(MulticastAlarmType.PRUNE_ABNORMAL) ||
                    alarmInfo.getType().equals(MulticastAlarmType.FLOW_RESIDUAL_IP_ABNORMAL) ||
                    alarmInfo.getType().equals(MulticastAlarmType.FLOWRULE_ERROR);
            assertTrue(isTypeCorrect);
            return true;
        }).anyTimes();

        /*
        EasyMock.expect(deviceService.addListener(EasyMock.anyObject())).andAnswer(() -> {
            Object[] arguments = EasyMock.getCurrentArguments();
            DeviceListener deviceListener = (DeviceListener) arguments[0];
            deviceListeners.add(deviceListener);
            return ;
        }).anyTimes();*/

        EasyMock.expect(interfaceService.getInterfacesByIp(EasyMock.anyObject())).andAnswer(() -> {
            Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getInterfaces(ipOrDeviceId);
        }).anyTimes();
        EasyMock.expect(interfaceService.getInterfacesByDeviceId(EasyMock.anyObject())).andAnswer(() -> {
            Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getInterfaces(ipOrDeviceId);
        }).anyTimes();
        EasyMock.expect(database.query(EasyMock.anyString(), EasyMock.anyObject())).andReturn(null);

        //EasyMock.expect(socketService.registerListener(EasyMock.anyObject(), EasyMock.anyObject())).andReturn(null);
        //EasyMock.expect(socketService.unRegisterListener(EasyMock.anyObject(), EasyMock.anyObject())).andReturn(null);
        EasyMock.expect(socketService.send(EasyMock.anyInt(),EasyMock.anyObject(),EasyMock.anyInt(), EasyMock.anyObject())).andAnswer(() -> {
            return true;
        }).anyTimes();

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
            System.out.println("msg = " + msg.getMsgType().getMsgFlag()+";dstip = "+dstIP.toString());
            if (msg.getMsgType().isGraft()) {
                TestHelper.checkGraft(msg,dstIP.equals(edgeIp));
            } else if (msg.getMsgType().isJoin()) {
                TestHelper.checkJoin(msg);
            } else if (msg.getMsgType().isPrune()) {
                TestHelper.checkSEQ(msg);
            } else if (msg.getMsgType().isAckMsg()&&!dstIP.equals(edgeIp)) {
                TestHelper.checkSEQ(msg);
            } else if (msg.getMsgType().equals(MulticastCtlMsgType.BANDWIDTH_QUERY) ||
                    msg.getMsgType().equals(MulticastCtlMsgType.BANDWIDTH_QUERY_ACK)) {
                testHelper.addLittleNode(littleNodeIp2, littleNodeDevice2);
                packetinPkt(eth, Ip6Address.valueOf(((IPv6) ip).getDestinationAddress()));
            }
            // packetinPkt(eth,Ip6Address.valueOf(((IPv6)ip).getDestinationAddress()));
            return null;
        }).anyTimes();

        flowRuleService.applyFlowRules(EasyMock.anyObject());
        EasyMock.expectLastCall().andAnswer(() -> {
            Object[] flowRules = EasyMock.getCurrentArguments();
            DeviceId deviceId = ((FlowRule) flowRules[0]).deviceId();
            for (Object flowRule : flowRules) {
                flowRuleMap.computeIfAbsent(deviceId, key -> new ArrayList<>()).add((FlowRule) flowRule);
            }
            return null;
        }).anyTimes();

        flowRuleService.removeFlowRules(EasyMock.anyObject());
        EasyMock.expectLastCall().andAnswer(() -> {
            Object[] flowRules = EasyMock.getCurrentArguments();
            DeviceId deviceId = ((FlowRule) flowRules[0]).deviceId();
            for (Object flowRule : flowRules) {
                flowRuleMap.getOrDefault(deviceId, new ArrayList<>()).remove((FlowRule) flowRule);
            }
            return null;
        }).anyTimes();

        EasyMock.expect(flowRuleService.getFlowEntries(EasyMock.anyObject())).andAnswer(() -> {
            DeviceId deviceId = EasyMock.getCurrentArgument(0);
            return flowRuleMap.getOrDefault(deviceId, new ArrayList<>()).stream()
                    .map(DefaultFlowEntry::new)
                    .collect(Collectors.toList());
        });

        EasyMock.expect(seaepService.getIpsFromCache(EasyMock.anyObject(), EasyMock.anyObject())).andAnswer(() -> {
            Object[] flowRules = EasyMock.getCurrentArguments();
            SeaId seaId1 = ((SeaId) flowRules[1]);
            return testHelper.getAllIps(seaId1);
        }).anyTimes();

        EasyMock.expect(portStatisticsService.egressLoad(EasyMock.anyObject())).andAnswer(() -> {
            return new DefaultLoad(100, 50, 1, TimeUnit.SECONDS);
        }).anyTimes();
        EasyMock.expect(portStatisticsService.highRelLoad(EasyMock.anyObject())).andAnswer(() -> {
            return new DefaultLoad(100, 50, 100, 49);
        }).anyTimes();

        EasyMock.verify();
        EasyMock.replay(coreService, mastershipService, clusterService, componentContext,
                configService, componentConfigService, taskExecuteService, deviceService, flowRuleService,
                interfaceService, packetService, database, seaepService, socketService, applicationAlarmService,
                portStatisticsService);

    }

    private void test_config(){
        String jsonString = "{\n" +
                "    \"common\": {\n" +
                "        \"seaepLevel1Na\": {\n" +
                "            \"2002::2\": \"pof:0000000000000001,pof:0000000000000002,pof:0000000000000003\"\n" +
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

    @Test
    public void testOsgiPropertyConstants(){
        assertEquals(11, OsgiPropertyConstants.UDP_TABLE_ID_DEFAULT);
        assertEquals(3500, OsgiPropertyConstants.BASE_PRIORITY);
        assertEquals(",", OsgiPropertyConstants.COMMA);
        assertEquals("littleProviderName", OsgiPropertyConstants.littleProviderName);
        assertEquals("little-provider-service", OsgiPropertyConstants.LITTLE_NODE_PROVIDER_NAME);
        assertEquals("sourcePe", OsgiPropertyConstants.sourcePE);
        assertEquals("pof:0000000000000001", OsgiPropertyConstants.SOURCE_PE_DEFAULT);
        assertEquals("routingPolicy", OsgiPropertyConstants.routingPolicy);
        assertEquals(1, OsgiPropertyConstants.ROUTING_POLICY_DEFAULT);
        assertEquals("indirectLoadRange", OsgiPropertyConstants.indirectLoadRange);
        assertEquals("0.5,0.7", OsgiPropertyConstants.INDIRECT_LOAD_RANGE_DEFAULT);
        assertEquals("scmpResendTimes", OsgiPropertyConstants.scmpResendTimes);
        assertEquals(2, OsgiPropertyConstants.SCMP_RESEND_TIMES_DEFAULT);
        assertEquals(1, OsgiPropertyConstants.INDIRECT_RESEND_TIMES_DEFAULT);
        assertEquals("mongodbBulkSubmitSize", OsgiPropertyConstants.mongodbBulkSubmitSize);
        assertEquals(5000, OsgiPropertyConstants.MONGODB_BULK_SUBMIT_SIZE);
        assertEquals("mongodbBulkSubmitInterval", OsgiPropertyConstants.mongodbBulkSubmitInterval);
        assertEquals(3000, OsgiPropertyConstants.MONGODB_BULK_SUBMIT_INTERVAL);
        assertEquals(60000, OsgiPropertyConstants.QUERY_LITTLE_NODE_INTERVAL);

    }

    @Test
    public void testActivate() {
        initMock();

        //load config
        test_config();

        multicast.activate(componentContext);

        assertNotNull(multicast.multicastService);
        assertNotNull(multicast.multicastDao);
        assertNotNull(multicast.seaepService);
        /*
        testUpdateSeaepFailedMsg(multicast.seaepService);
        testSeaep(multicast.seaepService);
        testSeaepUnregisterFailed(multicast.seaepService);
        testDeviceListener(multicast);

         */

        //add little node
        multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),Collections.singletonList(littleNodeIp));
        System.out.println("test packetProcessor");

        testPacketProcessor(multicast);
        testPacketProcessor2(multicast);
        testPacketProcessor3(multicast);
        testPacketProcessor4(multicast);
        test_Msgs_While_Querying_NoSEAID(multicast);
        test_Msgs_While_Querying_StateIDLE_DownloadNull(multicast);
        test_Msgs_While_Querying_StateIDLE_DownloadIDLE(multicast);

        testPacketProcessor_changeSEAEPResult(multicast);
        testPacketProcessor_changeSEAEPResult2(multicast);
        test_Update(multicast);

        test_GetLittlenodeBandwidth(multicast);
        testJoinLittlNodeInOtherCtlFieild(multicast);

        System.out.println("test modify componetcontext");
        multicast.modified(componentContext);
        System.out.println("test deactivate");
        multicast.deactivate(componentContext);
    }

    private void testSeaep(SeaepService seaepService){
        assertEquals(MulticastConstant.MULTICAST_PORT,seaepService.getSrcPort());

        System.out.println("test register ");
        seaepService.registerSeaId(edgeDevice,seaId,littleNodeIp,null);
        try {
            Map<Integer, SeaepMsgCtx> seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            Cache<Integer, SeaepMsgCtx> seaepMsgCache;
            assertEquals(1, seaepMsgCacheMap.size());

            // get msgctx
            Iterator<Map.Entry<Integer, SeaepMsgCtx>> iterator = seaepMsgCacheMap.entrySet().iterator();
            if (iterator.hasNext()) {
                Map.Entry<Integer, SeaepMsgCtx> entry = iterator.next();
                Integer key = entry.getKey();
                SeaepMsgCtx value = entry.getValue();
                SeaepSocketListener listener = new SeaepSocketListener();
                listener.setSeaepService(seaepService);
                assertNotNull(listener.getSeaepService());

                ByteBuffer buffer = createRegisterACKPkt(key, SeaepAckStatus.regOrUnregSuccess, seaepService.getSrcPort(),(byte) SeaepMsgType.SEAEP_GLB_REG_ACK.getType());
                try {
                    listener.process(seaepService.getSrcPort()+1, InetAddress.getByName("2002::1"),10090,buffer);
                } catch (UnknownHostException e) {
                    System.out.println("e = " + e);
                    throw new RuntimeException(e);
                }
            }
            seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            assertEquals(0, seaepMsgCacheMap.size());

        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        System.out.println("test unregister ");
        seaepService.unregisterSeaId(edgeDevice,seaId,littleNodeIp,null);
        try {
            Map<Integer, SeaepMsgCtx> seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            Cache<Integer, SeaepMsgCtx> seaepMsgCache;
            assertEquals(1, seaepMsgCacheMap.size());

            // get msgctx
            Iterator<Map.Entry<Integer, SeaepMsgCtx>> iterator = seaepMsgCacheMap.entrySet().iterator();
            if (iterator.hasNext()) {
                Map.Entry<Integer, SeaepMsgCtx> entry = iterator.next();
                Integer key = entry.getKey();
                SeaepMsgCtx value = entry.getValue();
                SeaepSocketListener listener = new SeaepSocketListener();
                listener.setSeaepService(seaepService);

                ByteBuffer buffer = createRegisterACKPkt(key, SeaepAckStatus.regOrUnregSuccess, seaepService.getSrcPort(),(byte)SeaepMsgType.SEAEP_GLB_UNR_ACK.getType());
                try {
                    listener.process(seaepService.getSrcPort(), InetAddress.getByName("2002::1"),10090,buffer);
                } catch (UnknownHostException e) {
                    System.out.println("e = " + e);
                    throw new RuntimeException(e);
                }
            }
            seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            assertEquals(0, seaepMsgCacheMap.size());
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }

        System.out.println("test query ");
        seaepService.querySeaId(edgeDevice,seaId,null);
        try {
            Map<Integer, SeaepMsgCtx> seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            Cache<Integer, SeaepMsgCtx> seaepMsgCache;
            assertEquals(1, seaepMsgCacheMap.size());

            // get msgctx
            Iterator<Map.Entry<Integer, SeaepMsgCtx>> iterator = seaepMsgCacheMap.entrySet().iterator();
            if (iterator.hasNext()) {
                Map.Entry<Integer, SeaepMsgCtx> entry = iterator.next();
                Integer key = entry.getKey();
                SeaepMsgCtx value = entry.getValue();
                SeaepSocketListener listener = new SeaepSocketListener();
                listener.setSeaepService(seaepService);

                ByteBuffer buffer = createQryACKPkt(key, SeaepAckStatus.querySuccess, seaepService.getSrcPort(),(byte)SeaepMsgType.SEAEP_GLB_QRY_ACK.getType(),(short) 1,littleNodeIp.toOctets());
                try {
                    listener.process(seaepService.getSrcPort(), InetAddress.getByName("2002::1"),10090,buffer);
                } catch (UnknownHostException e) {
                    System.out.println("e = " + e);
                    throw new RuntimeException(e);
                }
            }
            seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            assertEquals(0, seaepMsgCacheMap.size());
            assertEquals(1,seaepService.getIpsFromCache(edgeDevice,seaId).size());
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }

        //test other api
        List<Ip6Address> ips = seaepService.getIpsFromCache(edgeDevice,seaId);
        ips.add(sourceIp);

        seaepService.addIpsToCache(edgeDevice, seaId, ips);
        assertEquals(2,seaepService.getIpsFromCache(edgeDevice,seaId).size());
        seaepService.removeIpsFromCache(edgeDevice, seaId);
        assertEquals(0,seaepService.getIpsFromCache(edgeDevice,seaId).size());

        //test timeout,resend
        System.out.println("test timeout ");
        seaepService.registerSeaId(edgeDevice,seaId,littleNodeIp,null);
        try {
            Map<Integer, SeaepMsgCtx> seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            assertEquals(1, seaepMsgCacheMap.size());

            //get msgctx
            Iterator<Map.Entry<Integer, SeaepMsgCtx>> iterator = seaepMsgCacheMap.entrySet().iterator();
            if (iterator.hasNext()) {
                Map.Entry<Integer, SeaepMsgCtx> entry = iterator.next();
                Integer key = entry.getKey();
                SeaepMsgCtx value = entry.getValue();
                SeaepSocketListener listener = new SeaepSocketListener();
                listener.setSeaepService(seaepService);

                assertEquals(2, value.getRemainSendTimes());

                processSeaepMsgTimeout(seaepService, value);

            }
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        //test timeout,delete
        try {
            Map<Integer, SeaepMsgCtx> seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            assertEquals(1, seaepMsgCacheMap.size());

            // get msgctx
            Iterator<Map.Entry<Integer, SeaepMsgCtx>> iterator = seaepMsgCacheMap.entrySet().iterator();
            if (iterator.hasNext()) {
                Map.Entry<Integer, SeaepMsgCtx> entry = iterator.next();
                Integer key = entry.getKey();
                SeaepMsgCtx value = entry.getValue();
                SeaepSocketListener listener = new SeaepSocketListener();
                listener.setSeaepService(seaepService);

                //test seaepmsgctx
                assertEquals(value.getDeviceId(), edgeDevice);
                assertNotEquals(0, value.getLastSentTime());

                assertEquals(2, value.getRemainSendTimes());

                processSeaepMsgTimeout(seaepService, value);

                //test seaepmsgctx
                SeaepMsg testSeaepMsg = SeaepMsg.createMsg(SeaepMsgType.SEAEP_EHN_QRY_REQ,seaId,edgeIp,(byte) 255);

                value.setMsg(testSeaepMsg);
                assertEquals(value.getMsg(), testSeaepMsg);
                value.setRemainSendTimes(1);
                assertEquals(1, value.getRemainSendTimes());
                value.remainSendTimesMinus1();
                assertEquals(0, value.getRemainSendTimes());
            }

        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        seaepService.stop();
    }

    private static void processSeaepMsgTimeout(SeaepService seaepService, SeaepMsgCtx value) {
        BeanTools.invokeMethod(seaepService, "processSeaepMsgTimeout", value.getMsg().getRequestId(), value);
    }

    private static Map<Integer, SeaepMsgCtx> getSeaepMsgCacheMap(SeaepService seaepService) throws IllegalAccessException {
        Cache<Integer, SeaepMsgCtx> seaepMsgCache = (Cache<Integer, SeaepMsgCtx>) BeanTools.getValue(seaepService,
                "seaepMsgCache", Cache.class);
        return seaepMsgCache.asMap();
    }

    private void testSeaepUnregisterFailed(SeaepService seaepService) {
        assertEquals(MulticastConstant.MULTICAST_PORT, seaepService.getSrcPort());

        // test timeout,resend
        System.out.println("test timeout ");
        seaepService.unregisterSeaId(edgeDevice, seaId, littleNodeIp, null);
        try {
            Map<Integer, SeaepMsgCtx> seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            assertEquals(1, seaepMsgCacheMap.size());

            // get msgctx
            Iterator<Map.Entry<Integer, SeaepMsgCtx>> iterator = seaepMsgCacheMap.entrySet().iterator();
            if (iterator.hasNext()) {
                Map.Entry<Integer, SeaepMsgCtx> entry = iterator.next();
                Integer key = entry.getKey();
                SeaepMsgCtx value = entry.getValue();
                SeaepSocketListener listener = new SeaepSocketListener();
                listener.setSeaepService(seaepService);

                assertEquals(1, value.getRemainSendTimes());

                processSeaepMsgTimeout(seaepService, value);

            }
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        //test timeout,加入失败队列
        try {
            Map<Integer, SeaepMsgCtx> seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            Cache<Integer, SeaepMsgCtx> seaepMsgCache;
            assertEquals(1, seaepMsgCacheMap.size());

            // get msgctx
            Iterator<Map.Entry<Integer, SeaepMsgCtx>> iterator = seaepMsgCacheMap.entrySet().iterator();
            if (iterator.hasNext()) {
                Map.Entry<Integer, SeaepMsgCtx> entry = iterator.next();
                Integer key = entry.getKey();
                SeaepMsgCtx value = entry.getValue();
                SeaepSocketListener listener = new SeaepSocketListener();
                listener.setSeaepService(seaepService);

                // test seaepmsgctx
                assertTrue(value.getDeviceId().equals(edgeDevice));
                assertNotEquals(0, value.getLastSentTime());

                assertEquals(0, value.getRemainSendTimes());

                try {
                    Thread.sleep(AppConfig.getSeaepTimeout() + 5);
                } catch (InterruptedException e) {
                }
                processSeaepMsgTimeout(seaepService, value);
                try {
                    Thread.sleep(AppConfig.getSeaepTimeout() + 5);
                } catch (InterruptedException e) {
                }
                processSeaepMsgTimeout(seaepService, value);
                assertNull(seaepService.getSeaepMsgCtx(key));
            }

            //监测失败队列
            Map<SeaIdNa, SeaepMsgCtx> failedMsgs = seaepService.getFailedMsgs();
            assertEquals(1, failedMsgs.size());
            SeaepMsgCtx failedMsgCtx = failedMsgs.values().iterator().next();
            assertTrue(failedMsgCtx.getMsg().getSeaId().equals(seaId));
            assertTrue(failedMsgCtx.getMsg().getNa().equals(littleNodeIp));
            assertTrue(failedMsgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_EHN_UNR_REQ) ||
                    failedMsgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_GLB_UNR_REQ));

            SeaepFailedMsgTask seaepFailedMsgTask = new SeaepFailedMsgTask(seaepService);
            seaepFailedMsgTask.run();
            failedMsgs = seaepService.getFailedMsgs();
            assertEquals(0, failedMsgs.size());

            seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);

            assertEquals(1, seaepMsgCacheMap.size());
            failedMsgCtx = seaepMsgCacheMap.values().iterator().next();
            assertTrue(failedMsgCtx.getMsg().getSeaId().equals(seaId));
            assertTrue(failedMsgCtx.getMsg().getNa().equals(littleNodeIp));
            assertTrue(failedMsgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_EHN_UNR_REQ) ||
                    failedMsgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_GLB_UNR_REQ));

            // 再次超时后重新入队
            try {
                seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
                assertEquals(1, seaepMsgCacheMap.size());

                //get msgctx
                iterator = seaepMsgCacheMap.entrySet().iterator();
                if (iterator.hasNext()) {
                    Map.Entry<Integer, SeaepMsgCtx> entry = iterator.next();
                    Integer key = entry.getKey();
                    SeaepMsgCtx value = entry.getValue();
                    SeaepSocketListener listener = new SeaepSocketListener();
                    listener.setSeaepService(seaepService);

                    // test seaepmsgctx
                    assertTrue(value.getDeviceId().equals(edgeDevice));
                    assertNotEquals(0, value.getLastSentTime());

                    assertEquals(2, value.getRemainSendTimes());


                    try {
                        Thread.sleep(AppConfig.getSeaepTimeout() + 5);
                    } catch (InterruptedException e) {
                    }
                    processSeaepMsgTimeout(seaepService, value);
                    try {
                        Thread.sleep(AppConfig.getSeaepTimeout() + 5);
                    } catch (InterruptedException e) {
                    }
                    processSeaepMsgTimeout(seaepService, value);
                    assertNull(seaepService.getSeaepMsgCtx(key));
                }
            } catch (IllegalAccessException e) {
                System.out.println("e = " + e);
                throw new RuntimeException(e);
            }
            failedMsgs = seaepService.getFailedMsgs();
            assertEquals(1, failedMsgs.size());
            failedMsgCtx = failedMsgs.values().iterator().next();
            assertTrue(failedMsgCtx.getMsg().getSeaId().equals(seaId));
            assertTrue(failedMsgCtx.getMsg().getNa().equals(littleNodeIp));
            assertTrue(failedMsgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_EHN_UNR_REQ)||
                   failedMsgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_GLB_UNR_REQ));

            //test addFailedMsgToCache
            seaepService.addFailedMsgToCache(failedMsgCtx);
            failedMsgs = seaepService.getFailedMsgs();
            assertEquals(1, failedMsgs.size());
            failedMsgCtx = failedMsgs.values().iterator().next();
            assertTrue(failedMsgCtx.getMsg().getSeaId().equals(seaId));
            assertTrue(failedMsgCtx.getMsg().getNa().equals(littleNodeIp));
            assertTrue(failedMsgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_EHN_UNR_REQ)||
                    failedMsgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_GLB_UNR_REQ));

            //test收到相同<seaid,ip> register后删除failedmsg
            seaepService.registerSeaId(edgeDevice,seaId, littleNodeIp, null);
            failedMsgs = seaepService.getFailedMsgs();
            assertEquals(0, failedMsgs.size());
            //注册再次超时后重新入队
            try {
                seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
                assertEquals(1, seaepMsgCacheMap.size());

                //get msgctx
                iterator = seaepMsgCacheMap.entrySet().iterator();
                if (iterator.hasNext()) {
                    Map.Entry<Integer, SeaepMsgCtx> entry = iterator.next();
                    Integer key = entry.getKey();
                    SeaepMsgCtx value = entry.getValue();
                    SeaepSocketListener listener = new SeaepSocketListener();
                    listener.setSeaepService(seaepService);

                    // test seaepmsgctx
                    assertTrue(value.getDeviceId().equals(edgeDevice));
                    assertNotEquals(0, value.getLastSentTime());

                    assertEquals(2, value.getRemainSendTimes());

                    try {
                        Thread.sleep(AppConfig.getSeaepTimeout() + 5);
                    } catch (InterruptedException e) {
                    }
                    processSeaepMsgTimeout(seaepService, value);
                    try {
                        Thread.sleep(AppConfig.getSeaepTimeout() + 5);
                    } catch (InterruptedException e) {
                    }
                    processSeaepMsgTimeout(seaepService, value);
                    assertNull(seaepService.getSeaepMsgCtx(key));
                }
            } catch (IllegalAccessException e) {
                System.out.println("e = " + e);
                throw new RuntimeException(e);
            }
            failedMsgs = seaepService.getFailedMsgs();
            assertEquals(1, failedMsgs.size());
            failedMsgCtx = failedMsgs.values().iterator().next();
            assertTrue(failedMsgCtx.getMsg().getSeaId().equals(seaId));
            assertTrue(failedMsgCtx.getMsg().getNa().equals(littleNodeIp));
            assertTrue(failedMsgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_EHN_REG_REQ)||
                    failedMsgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_GLB_REG_REQ));

            //test removeFailedMsgFromCache
            seaepService.removeFailedMsgFromCache(seaId,littleNodeIp);
            failedMsgs = seaepService.getFailedMsgs();
            assertEquals(0, failedMsgs.size());
            TestHelper.clearSEAEPMsg(multicast.seaepService);
            TestHelper.clearConsumer();
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }

        seaepService.stop();
    }

    private void testUpdateSeaepFailedMsg(SeaepService seaepService){
        //register
        SeaepMsg msg = SeaepMsg.createMsg(SeaepMsgType.SEAEP_GLB_REG_REQ, seaId, edgeIp, (byte) 1);
        SeaepMsgCtx msgCtx = SeaepMsgCtx.createContext(edgeDevice, msg, SeaepLevel.GLOBAL, Set.of(new SeaepInfo(IpAddress.valueOf("2001::1"),10090)));

        seaepService.addFailedMsgToCache(msgCtx);
        Map<SeaIdNa, SeaepMsgCtx> seaepMsgCtxMap = seaepService.getFailedMsgs();
        assertEquals(1, seaepMsgCtxMap.size());

        //repeat register
        seaepService.addFailedMsgToCache(msgCtx);
        seaepMsgCtxMap = seaepService.getFailedMsgs();
        assertEquals(1, seaepMsgCtxMap.size());

        //deregister ,delete register in fail msg
        msg = SeaepMsg.createMsg(SeaepMsgType.SEAEP_GLB_UNR_REQ, seaId, edgeIp, (byte) 1);
        msgCtx = SeaepMsgCtx.createContext(edgeDevice, msg, SeaepLevel.GLOBAL, Set.of(new SeaepInfo(IpAddress.valueOf("2001::1"),10090)));

        seaepService.addFailedMsgToCache(msgCtx);
        seaepMsgCtxMap = seaepService.getFailedMsgs();
        assertEquals(0, seaepMsgCtxMap.size());
    }

    private ByteBuffer createRegisterACKPkt(int requestId, byte status,int srcPort,byte type){
/*
        Ethernet eth = new Ethernet();
        eth.setDestinationMACAddress(MacAddress.ZERO);
        eth.setSourceMACAddress(MacAddress.ZERO);
        eth.setEtherType(Ethernet.TYPE_IPV6);

        IPv6 ipv6 = new IPv6();
        ipv6.setSourceAddress(Ip6Address.ZERO.toOctets());
        ipv6.setDestinationAddress(Ip6Address.ZERO.toOctets());
        ipv6.setHopLimit((byte) 255);
        ipv6.setNextHeader((byte) 17);

        UDP udp = new UDP();
        udp.setSourcePort(srcPort);
        udp.setDestinationPort(10090);

 */
        //create ack
        byte[] payloadData = new byte[5 + 1 + 4];
        ByteBuffer payloadBuffer = ByteBuffer.wrap(payloadData);
        payloadBuffer.put(type);
        payloadBuffer.putInt(requestId);
        payloadBuffer.put(status);
        payloadBuffer.putInt((int) System.currentTimeMillis() / 1000);
        payloadBuffer.position(0);

        //udp.setPayload(new Data(payloadData));
        //ipv6.setPayload(udp);
        //eth.setPayload(ipv6);

        //ByteBuffer data = ByteBuffer.wrap(eth.serialize());
        return payloadBuffer;
    }

    private ByteBuffer createQryACKPkt(int requestId, byte status,int srcPort,byte type,short naNum,byte[]... nas){
        //create ack
        byte[] payloadData = new byte[5+4+4+2+20+naNum*(16+20)];
        ByteBuffer payloadBuffer = ByteBuffer.wrap(payloadData);
        payloadBuffer.put(type);
        payloadBuffer.put(status);
        payloadBuffer.put((byte) 1);//quertType
        payloadBuffer.put((byte)2);//format
        payloadBuffer.put((byte)0);//more
        payloadBuffer.putInt(requestId);
        payloadBuffer.putInt((int) System.currentTimeMillis() / 1000);
        payloadBuffer.putShort((short) naNum);
        if(naNum>0) {
            for (byte[] na : nas) {
                byte[] seaid = new byte[20];
                payloadBuffer.put(seaid);
                payloadBuffer.put(na);
            }
        }
        payloadBuffer.position(0);

        return payloadBuffer;
    }

    private void checkSEAEPMsgCtx(SeaepService seaepService,int size){
        try {
            Map<Integer, SeaepMsgCtx> seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            assertEquals(size, seaepMsgCacheMap.size());

        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }

    }

    private void simulateSEAEPQueryACK(Multicast multicast,int size,byte[]... nas){
        SeaepService seaepService = multicast.seaepService;
        try {
            Map<Integer, SeaepMsgCtx> seaepMsgCacheMap = getSeaepMsgCacheMap(seaepService);
            assertEquals(size, seaepMsgCacheMap.size());

            //get msgctx
            Iterator<Map.Entry<Integer, SeaepMsgCtx>> iterator = seaepMsgCacheMap.entrySet().iterator();
            if (iterator.hasNext()) {
                Map.Entry<Integer, SeaepMsgCtx> entry = iterator.next();
                Integer key = entry.getKey();
                SeaepMsgCtx value = entry.getValue();
                SeaepSocketListener listener = new SeaepSocketListener();
                listener.setSeaepService(seaepService);

                int naNum = nas.length>0 ? nas.length:0;

                ByteBuffer buffer = createQryACKPkt(key, SeaepAckStatus.querySuccess, seaepService.getSrcPort(),(byte)SeaepMsgType.SEAEP_GLB_QRY_ACK.getType(),(short) naNum,nas);
                try {
                    listener.process(seaepService.getSrcPort(), InetAddress.getByName("2002::1"),10090,buffer);
                } catch (UnknownHostException e) {
                    System.out.println("e = " + e);
                    throw new RuntimeException(e);
                }
            }
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }

    }

    private void testDeviceListener(Multicast multicast){
        testHelper.addEdgeNode(edgeIp, edgeDevice);

        //add seaidinfo
        MulticastNode downStream = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MulticastDownStream multicastDownStream = MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.SUCCESSFUL);
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SUCCESSFUL)
                .addDownStream(multicastDownStream);
        multicast.multicastService.addSeaIdInfo(seaIdInfo);
        MulticastSeaIdInfo retSeaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice,seaId);
        assertNotNull(retSeaIdInfo);

        //test edgedevice online
        DeviceEvent deviceEvent = new DeviceEvent(DeviceEvent.Type.DEVICE_TABLE_READY, testHelper.getDevice(edgeDevice));
        Field deviceListenerField = BeanTools.getField(multicast.getClass(), "deviceListener");
        try {
            DeviceListener deviceListener = (DeviceListener) deviceListenerField.get(multicast);
            assertNotNull(deviceListener);
            deviceListener.event(deviceEvent);

            //judge flow entry not null
            assertEquals(2, flowRuleMap.getOrDefault(edgeDevice, new ArrayList<>()).size());

            //test flowrule listener
            FlowRule flowRule = flowRuleMap.get(edgeDevice).iterator().next();
            testFlowRuleListener(multicast, flowRule);
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }

        //test edgedevice offline
        testHelper.removeEdgeNode(edgeIp, edgeDevice);
        deviceEvent = new DeviceEvent(DeviceEvent.Type.DEVICE_AVAILABILITY_CHANGED, testHelper.getDevice(edgeDevice));
        deviceListenerField = BeanTools.getField(multicast.getClass(), "deviceListener");
        try {
            DeviceListener deviceListener = (DeviceListener) deviceListenerField.get(multicast);
            assertNotNull(deviceListener);
            deviceListener.event(deviceEvent);

            //judge flow entry not null
            assertEquals(2, flowRuleMap.getOrDefault(edgeDevice, new ArrayList<>()).size());
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        multicast.multicastService.removeSeaIdInfo(edgeDevice,seaId);
    }

    private FlowRuleCache getFlowEntryCache(MulticastService multicastService){
        Field multicastFlowEntryField = BeanTools.getField(multicastService.getClass(), "multicastFlowEntry");
        try {
            MulticastFlowServiceImpl multicastFlowEntry = (MulticastFlowServiceImpl) multicastFlowEntryField.get(multicastService);
            assertNotNull(multicastFlowEntry);

            Field flowEntrySentCacheField = BeanTools.getField(multicastFlowEntry.getClass(), "flowEntrySentCache");
            try {
                FlowRuleCache flowEntrySentCache = (FlowRuleCache) flowEntrySentCacheField.get(multicastFlowEntry);
                assertNotNull(flowEntrySentCache);
                return flowEntrySentCache;
            } catch (IllegalAccessException e) {
                System.out.println("e = " + e);
                throw new RuntimeException(e);
            }
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
    }

    private void testFlowRuleListener(Multicast multicast, FlowRule flowRule){
        //RULE_FAILED
        FlowRuleEvent flowRuleEvent = new FlowRuleEvent(FlowRuleEvent.Type.RULE_FAILED,flowRule);

        Field flowRuleListenerField = BeanTools.getField(multicast.getClass(), "flowRuleListener");
        try {
            FlowRuleListener flowRuleListener = (FlowRuleListener) flowRuleListenerField.get(multicast);
            assertNotNull(flowRuleListener);
            log.clearLog();

            //failed
            flowRuleListener.event(flowRuleEvent);
            assertThat(log.getLog(), containsString("rule Failed!"));

            //added
            flowRuleEvent = new FlowRuleEvent(FlowRuleEvent.Type.RULE_ADDED,flowRule);
            flowRuleListener.event(flowRuleEvent);
            assertThat(log.getLog(), containsString("rule Added!"));

            //removed
            flowRuleEvent = new FlowRuleEvent(FlowRuleEvent.Type.RULE_REMOVED,flowRule);
            flowRuleListener.event(flowRuleEvent);
            assertThat(log.getLog(), containsString("rule Removed!"));

            //added
            flowRuleEvent = new FlowRuleEvent(FlowRuleEvent.Type.RULE_STATS_READY,flowRule);
            flowRuleListener.event(flowRuleEvent);
            assertThat(log.getLog(), containsString("rule event:"));
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
    }

    //测试选点策略为"1:2,2:1,3:2,4:1"
    private void testPacketProcessor(Multicast multicast){
        AppConfig.parseSelectNodeStrategies("1:2,2:1,3:2,4:1");
        int strategy3Trynum = 1, strategy4Trynum = 0;//失败后的尝试次数，不包含第一次
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);

        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            System.out.println("test first request");
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            //第一次选择间接回源
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice,edgeIp,Ip6Address.ZERO, edgeIp, edgeIp));
            MulticastSeaIdInfo seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
            assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
            assertTrue(seaIdInfo.getIsp().equals(isp));
            assertArrayEquals(url, seaIdInfo.getUrl());

            simulateSEAEPQueryACK(multicast, 1);
            // check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            Map<TaskKey, MulticastCtlTaskEle> taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            MulticastCtlMsg indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(indirectJoinMsg);
            assertEquals(MulticastCtlMsgType.JOIN_INDIRECT, indirectJoinMsg.getMsgType());
            assertEquals(joinCustominfoSize, indirectJoinMsg.getCustomInfos().size());
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0], (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal());
            assertEquals(indirectJoinMsg.getDstIp(), littleNodeIp);
            assertEquals(indirectJoinMsg.getExtAddress(), sourceIp);
            Optional<CustomInfo> seqNumOpt = indirectJoinMsg.getCustomInfo(CustomInfoType.SEQ);
            int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
            int lastSeqNum = seqNum;
            assertNotEquals(-1, seqNum);

            // 测试同一网关来的request在已有解析情况下是否还会发解析
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            assertEquals(1, seaIdInfo.getDownStreamInfos().size());
            assertNotNull(seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort())));

            System.out.println("timeout,call consumer");
            // 超时，重新发起解析
            // test reselect consumer
            TaskKey taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            MulticastCtlTaskEle taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            assertEquals(seqNum, taskKey.getSeqNum());

            // 第二次选择间接回源尝试strategy3Trynum次
            for (int i = 0; i < strategy3Trynum; i++) {
                TestHelper.assertConsumer(taskKey, 3);

                // RESEND第一次重发
                taskEle.consume(multicast.multicastService);
                try {
                    Thread.sleep(AppConfig.getScmpResendInterval() + 5);
                } catch (InterruptedException e) {
                }
                // RESEND第二次重发
                taskEle.consume(multicast.multicastService);
                try {
                    Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
                } catch (InterruptedException e) {
                }
                //第一次在当前策略重新选点，重新解析
                taskEle.consume(multicast.multicastService);
                System.out.println("timeout,query seaid again");
                //失败后的重新查询解析
                simulateSEAEPQueryACK(multicast, 1);

                seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
                assertNotNull(seaIdInfo);
                assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
                assertEquals(1, seaIdInfo.getDownStreamInfos().size());
                assertNotNull(seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort())));
                //check，头铁
                taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
                assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
                indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
                assertNotNull(indirectJoinMsg);
                assertTrue(indirectJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
                assertEquals(joinCustominfoSize, indirectJoinMsg.getCustomInfos().size());
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
                assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0], (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal());
                assertTrue(indirectJoinMsg.getDstIp().equals(littleNodeIp));
                assertTrue(indirectJoinMsg.getExtAddress().equals(sourceIp));
                seqNumOpt = indirectJoinMsg.getCustomInfo(CustomInfoType.SEQ);
                seqNum = seqNumOpt.isEmpty()? CustomInfoType.SEQ_DEFAULT_VALUE : CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
                assertNotEquals(-1, seqNum);
                assertNotEquals(lastSeqNum, seqNum);
                lastSeqNum = seqNum;
                taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
                assertEquals(seqNum, taskKey.getSeqNum());
            }

            System.out.println("change strategy,join source");
            //超时,test reselect consumer
            taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            TestHelper.assertConsumer(taskKey,3);
            processJoinAckMsg(edgeDevice,littleNodeIp,edgeIp);
            //graftfailed 重新选策略，第一次直接回源
            System.out.println("graftfailed,query seaid again");
            processGraftFailedMsg(edgeDevice,littleNodeIp,edgeIp);

            processJoinAckMsg(edgeDevice,littleNodeIp,edgeIp,seqNum);
            //graftfailed 错误seq，不处理
            processGraftFailedMsg(edgeDevice,littleNodeIp,edgeIp,1000);
            processGraftFailedMsg(edgeDevice,littleNodeIp,edgeIp,seqNum);

            //失败后的重新查询解析
            //simulateSEAEPQueryACK(multicast, 1);

            //check,回源
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            assertEquals(1,seaIdInfo.getDownStreamInfos().size());
            assertNotNull(seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort())));
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            MulticastCtlMsg sourceJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(sourceJoinMsg);
            assertTrue(sourceJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_DIRECT));
            assertEquals(joinCustominfoSize,sourceJoinMsg.getCustomInfos().size());
            assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(sourceJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0],(byte)CustomInfoType.JoinFlagType.DIRECT.ordinal());
            assertTrue(sourceJoinMsg.getDstIp().equals(sourceIp));
            assertTrue(sourceJoinMsg.getExtAddress().equals(sourceIp));
            taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            TestHelper.assertConsumer(taskEle.getTaskKey(),3);
            seqNumOpt = sourceJoinMsg.getCustomInfo(CustomInfoType.SEQ);
            seqNum = seqNumOpt.isEmpty()? CustomInfoType.SEQ_DEFAULT_VALUE : CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
            assertNotEquals(-1, seqNum);
            assertNotEquals(lastSeqNum, seqNum);
            lastSeqNum = seqNum;

            taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            assertEquals(seqNum, taskEle.getTaskKey().getSeqNum());
            //回源失败,再次尝试strategy4Trynum次
            for(int i=0;i<strategy4Trynum;i++) {
                //RESEND第一次重发
                taskEle.consume(multicast.multicastService);
                try {
                    Thread.sleep(AppConfig.getScmpResendInterval() + 5);
                } catch (InterruptedException e) {
                }
                //RESEND第二次重发
                taskEle.consume(multicast.multicastService);
                try {
                    Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
                } catch (InterruptedException e) {
                }
                taskEle.consume(multicast.multicastService);

                //check
                seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
                assertNotNull(seaIdInfo);
                assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
                assertEquals(1, seaIdInfo.getDownStreamInfos().size());
                assertNotNull(seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort())));
                taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
                assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
                sourceJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
                assertNotNull(sourceJoinMsg);
                assertTrue(sourceJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_DIRECT));
                assertEquals(joinCustominfoSize,sourceJoinMsg.getCustomInfos().size());
                assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
                assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.URL));
                assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
                assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.ISP));
                assertEquals(sourceJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0],(byte)CustomInfoType.JoinFlagType.DIRECT.ordinal());
                assertTrue(sourceJoinMsg.getDstIp().equals(sourceIp));
                assertTrue(sourceJoinMsg.getExtAddress().equals(sourceIp));
                seqNumOpt = sourceJoinMsg.getCustomInfo(CustomInfoType.SEQ);
                seqNum = seqNumOpt.isEmpty()?  CustomInfoType.SEQ_DEFAULT_VALUE : CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
                assertNotEquals(-1, seqNum);
                assertNotEquals(lastSeqNum, seqNum);
                lastSeqNum = seqNum;

                taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
                assertEquals(seqNum, taskEle.getTaskKey().getSeqNum());

                TestHelper.assertConsumer(taskEle.getTaskKey(),3);

            }

            //回源失败,再次尝试
            //RESEND第一次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getScmpResendInterval() + 5);
            } catch (InterruptedException e) {
            }
            //RESEND第二次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
            } catch (InterruptedException e) {
            }
            taskEle.consume(multicast.multicastService);


            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(2, taskKeyMulticastCtlTaskEleMap.size());
            Iterator<Map.Entry<TaskKey, MulticastCtlTaskEle>> iterator = taskKeyMulticastCtlTaskEleMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<TaskKey, MulticastCtlTaskEle> entry = iterator.next();
                MulticastCtlMsg retMsg = entry.getValue().getMsg();
                assertNotNull(retMsg);
                assertTrue(retMsg.getMsgType().equals(MulticastCtlMsgType.GRAFT_FAILED)||retMsg.getMsgType().equals(MulticastCtlMsgType.PRUNE));
                assertTrue(entry.getKey().getDstNode().isPort() && (entry.getKey().getDstNode().getPortValue() == AppConfig.getCltManagerPort())||
                        entry.getKey().getDstNode().isIP() && entry.getKey().getDstNode().getIpValue().equals(sourceIp));
            }
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);

            TestHelper.clearSEAEPMsg(multicast.seaepService);
            TestHelper.clearConsumer();
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        System.out.println("test packetProcessor end");
    }

    //测试选点策略为"1:2,3:1"
    private void testPacketProcessor2(Multicast multicast){
        AppConfig.parseSelectNodeStrategies("1:2,3:1");
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);

        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            System.out.println("test first request");
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            //第一次选择间接回源
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice,edgeIp,Ip6Address.ZERO, edgeIp, edgeIp));
            MulticastSeaIdInfo seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
            assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
            assertTrue(seaIdInfo.getIsp().equals(isp));
            assertArrayEquals(url, seaIdInfo.getUrl());

            simulateSEAEPQueryACK(multicast, 1);
            //check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());

            //check
            Map<TaskKey, MulticastCtlTaskEle> taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            MulticastCtlMsg indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(indirectJoinMsg);
            assertTrue(indirectJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
            assertEquals(joinCustominfoSize,indirectJoinMsg.getCustomInfos().size());
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0],(byte)CustomInfoType.JoinFlagType.INDIRECT.ordinal());
            assertTrue(indirectJoinMsg.getDstIp().equals(littleNodeIp));
            assertTrue(indirectJoinMsg.getExtAddress().equals(sourceIp));
            Optional<CustomInfo> seqNumOpt = indirectJoinMsg.getCustomInfo(CustomInfoType.SEQ);
            int seqNum = seqNumOpt.isEmpty()? CustomInfoType.SEQ_DEFAULT_VALUE : CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
            int lastSeqNum = seqNum;
            assertNotEquals(-1, seqNum);

            //测试同一网关来的request在已有解析情况下是否还会发解析
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice,edgeIp,Ip6Address.ZERO, edgeIp, edgeIp));
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());

            System.out.println("timeout,call consumer");
            //超时，重新发起解析
            //test reselect consumer
            TaskKey taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            MulticastCtlTaskEle taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            TestHelper.assertConsumer(taskKey,3);
            assertEquals(seqNum, taskKey.getSeqNum());
            //RESEND第一次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getScmpResendInterval() + 5);
            } catch (InterruptedException e) {
            }
            //RESEND第二次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
            } catch (InterruptedException e) {
            }
            //reselect 最大次数
            taskEle.consume(multicast.multicastService);

            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(2, taskKeyMulticastCtlTaskEleMap.size());
            Iterator<Map.Entry<TaskKey, MulticastCtlTaskEle>> iterator = taskKeyMulticastCtlTaskEleMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<TaskKey, MulticastCtlTaskEle> entry = iterator.next();
                MulticastCtlMsg retMsg = entry.getValue().getMsg();
                assertNotNull(retMsg);
                assertTrue(retMsg.getMsgType().equals(MulticastCtlMsgType.GRAFT_FAILED)||retMsg.getMsgType().equals(MulticastCtlMsgType.PRUNE));
                assertTrue(entry.getKey().getDstNode().isPort() && (entry.getKey().getDstNode().getPortValue() == AppConfig.getCltManagerPort())||
                        entry.getKey().getDstNode().isIP() && entry.getKey().getDstNode().getIpValue().equals(littleNodeIp));
            }

            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);

            TestHelper.clearSEAEPMsg(multicast.seaepService);
            TestHelper.clearConsumer();
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        System.out.println("test packetProcessor end");
    }

    //测试选点策略2有多个可直接加入小节点时重试的切换，"1:2,2:2,3:2,4:1"
    private void testPacketProcessor3(Multicast multicast){
        AppConfig.parseSelectNodeStrategies("1:3,2:3,3:1,4:1");
        int strategy2Trynum = 2,strategy3Trynum = 0, strategy4Trynum = 1;
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.addLittleNode(littleNodeIp2,littleNodeDevice2);
        testHelper.addLittleNode(littleNodeIp3,littleNodeDevice3);
        testHelper.addLittleNode(littleNodeIp4,littleNodeDevice4);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        testHelper.initDeviceLoad(littleNodeDevice2, AppConfig.LoadLevel.DIRECT);
        testHelper.initDeviceLoad(littleNodeDevice3, AppConfig.LoadLevel.DIRECT);
        testHelper.initDeviceLoad(littleNodeDevice4, AppConfig.LoadLevel.DIRECT);
        testHelper.addSeaIdIp(seaId, littleNodeIp3);
        testHelper.addSeaIdIp(seaId, littleNodeIp2);
        multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),Collections.singletonList(littleNodeIp2));
        multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),Collections.singletonList(littleNodeIp3));
        multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),Collections.singletonList(littleNodeIp4));

        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            System.out.println("test first request");
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice,edgeIp,Ip6Address.ZERO, edgeIp, edgeIp));
            MulticastSeaIdInfo seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
            assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
            assertTrue(seaIdInfo.getIsp().equals(isp));
            assertArrayEquals(url, seaIdInfo.getUrl());

            //1:2
            simulateSEAEPQueryACK(multicast, 1, littleNodeIp2.toOctets(), littleNodeIp3.toOctets());
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            Map<TaskKey, MulticastCtlTaskEle> taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            MulticastCtlMsg directJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(directJoinMsg);
            assertEquals(MulticastCtlMsgType.JOIN_DIRECT, directJoinMsg.getMsgType());
            assertEquals(joinCustominfoSize, directJoinMsg.getCustomInfos().size());
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(directJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0], (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal());
            assertTrue(directJoinMsg.getDstIp().equals(littleNodeIp2)||directJoinMsg.getDstIp().equals(littleNodeIp3));
            assertTrue(directJoinMsg.getExtAddress().equals(littleNodeIp2)||directJoinMsg.getExtAddress().equals(littleNodeIp3));
            assertTrue(directJoinMsg.getDstIp().equals(directJoinMsg.getExtAddress()));
            Ip6Address dstAddr = directJoinMsg.getExtAddress();
            Optional<CustomInfo> seqNumOpt = directJoinMsg.getCustomInfo(CustomInfoType.SEQ);
            int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
            int lastSeqNum = seqNum;
            assertNotEquals(-1, seqNum);

            TaskKey taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            MulticastCtlTaskEle taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            assertEquals(seqNum, taskKey.getSeqNum());
            // 第二次直接加入组播树节点
            // RESEND第一次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getScmpResendInterval() + 5);
            } catch (InterruptedException e) {
            }
            // RESEND第二次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
            } catch (InterruptedException e) {
            }
            //第一次在当前策略重新选点，重新解析
            taskEle.consume(multicast.multicastService);
            System.out.println("timeout,query seaid again");
            //失败后的重新查询解析
            simulateSEAEPQueryACK(multicast, 1, littleNodeIp2.toOctets(), littleNodeIp3.toOctets());

            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            directJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(directJoinMsg);
            assertEquals(MulticastCtlMsgType.JOIN_DIRECT, directJoinMsg.getMsgType());
            assertEquals(joinCustominfoSize, directJoinMsg.getCustomInfos().size());
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(directJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0], (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal());
            assertTrue(directJoinMsg.getDstIp().equals(littleNodeIp2)||directJoinMsg.getDstIp().equals(littleNodeIp3));
            assertTrue(directJoinMsg.getExtAddress().equals(littleNodeIp2)||directJoinMsg.getExtAddress().equals(littleNodeIp3));
            assertTrue(directJoinMsg.getDstIp().equals(directJoinMsg.getExtAddress()));
            assertFalse(dstAddr.equals(directJoinMsg.getExtAddress()));
            taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            seqNumOpt = directJoinMsg.getCustomInfo(CustomInfoType.SEQ);
            seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
            assertNotEquals(lastSeqNum, seqNum);
            assertEquals(seqNum, taskKey.getSeqNum());
            lastSeqNum = seqNum;


            //直接加入的头铁
            // 第二次直接加入组播树节点
            // RESEND第一次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getScmpResendInterval() + 5);
            } catch (InterruptedException e) {
            }
            // RESEND第二次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
            } catch (InterruptedException e) {
            }
            //第一次在当前策略重新选点，重新解析
            taskEle.consume(multicast.multicastService);
            System.out.println("timeout,query seaid again");
            //失败后的重新查询解析
            simulateSEAEPQueryACK(multicast, 1, littleNodeIp2.toOctets(), littleNodeIp3.toOctets());

            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            directJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(directJoinMsg);
            assertEquals(MulticastCtlMsgType.JOIN_DIRECT, directJoinMsg.getMsgType());
            assertEquals(joinCustominfoSize, directJoinMsg.getCustomInfos().size());
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(directJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(directJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0], (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal());
            assertTrue(directJoinMsg.getDstIp().equals(littleNodeIp2)||directJoinMsg.getDstIp().equals(littleNodeIp3));
            assertTrue(directJoinMsg.getExtAddress().equals(littleNodeIp2)||directJoinMsg.getExtAddress().equals(littleNodeIp3));
            assertTrue(directJoinMsg.getDstIp().equals(directJoinMsg.getExtAddress()));
            taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            seqNumOpt = directJoinMsg.getCustomInfo(CustomInfoType.SEQ);
            seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
            assertNotEquals(lastSeqNum, seqNum);
            assertEquals(seqNum, taskKey.getSeqNum());
            lastSeqNum = seqNum;

            // 间接加入组播树节点,2：3
            // RESEND第一次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getScmpResendInterval() + 5);
            } catch (InterruptedException e) {
            }
            // RESEND第二次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
            } catch (InterruptedException e) {
            }
            //第一次在当前策略重新选点，重新解析
            taskEle.consume(multicast.multicastService);
            System.out.println("timeout,query seaid again");
            //失败后的重新查询解析
            simulateSEAEPQueryACK(multicast, 1, littleNodeIp2.toOctets(), littleNodeIp3.toOctets());

            MulticastCtlTask multicastCtlTask = MulticastCtlTask.valueOf(multicast.multicastService);
            multicastCtlTask.run();
            // check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            MulticastCtlMsg indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(indirectJoinMsg);
            assertEquals(MulticastCtlMsgType.JOIN_INDIRECT, indirectJoinMsg.getMsgType());
            assertEquals(joinCustominfoSize, indirectJoinMsg.getCustomInfos().size());
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0], (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal());
            assertTrue(indirectJoinMsg.getDstIp().equals(littleNodeIp)||indirectJoinMsg.getDstIp().equals(littleNodeIp4));
            assertTrue(indirectJoinMsg.getExtAddress().equals(littleNodeIp2)||indirectJoinMsg.getExtAddress().equals(littleNodeIp3));
            Ip6Address graftAddr = indirectJoinMsg.getDstIp();
            dstAddr = indirectJoinMsg.getExtAddress();
            taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            seqNumOpt = indirectJoinMsg.getCustomInfo(CustomInfoType.SEQ);
            seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
            assertNotEquals(lastSeqNum, seqNum);
            assertEquals(seqNum, taskKey.getSeqNum());
            lastSeqNum = seqNum;

            System.out.println("timeout,call consumer");
            // 超时，重新发起解析
            // test reselect consumer


            // 间接回组播树节点尝试strategy2Trynum次
            for (int i = 0; i < strategy2Trynum; i++) {
                TestHelper.assertConsumer(taskKey, 3);

                // RESEND第一次重发
                taskEle.consume(multicast.multicastService);
                try {
                    Thread.sleep(AppConfig.getScmpResendInterval() + 5);
                } catch (InterruptedException e) {
                }
                // RESEND第二次重发
                taskEle.consume(multicast.multicastService);
                try {
                    Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
                } catch (InterruptedException e) {
                }
                //第一次在当前策略重新选点，重新解析
                taskEle.consume(multicast.multicastService);
                System.out.println("timeout,query seaid again");
                //失败后的重新查询解析
                simulateSEAEPQueryACK(multicast, 1, littleNodeIp2.toOctets(), littleNodeIp3.toOctets());
                multicastCtlTask.run();
                seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
                assertNotNull(seaIdInfo);
                assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
                assertEquals(1, seaIdInfo.getDownStreamInfos().size());
                assertNotNull(seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort())));
                //check，头铁
                taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
                assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
                indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
                assertNotNull(indirectJoinMsg);
                assertTrue(indirectJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
                assertEquals(joinCustominfoSize, indirectJoinMsg.getCustomInfos().size());
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
                assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0], (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal());
                assertTrue(indirectJoinMsg.getDstIp().equals(littleNodeIp)||indirectJoinMsg.getDstIp().equals(littleNodeIp4));
                assertTrue(indirectJoinMsg.getExtAddress().equals(littleNodeIp2)||indirectJoinMsg.getExtAddress().equals(littleNodeIp3));
                if(i==0) {
                    assertNotEquals(dstAddr, indirectJoinMsg.getExtAddress());
                    assertNotEquals(graftAddr, indirectJoinMsg.getDstIp());
                }
                graftAddr = indirectJoinMsg.getDstIp();
                dstAddr = indirectJoinMsg.getExtAddress();

                taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
                taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
                seqNumOpt = indirectJoinMsg.getCustomInfo(CustomInfoType.SEQ);
                seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
                assertNotEquals(lastSeqNum, seqNum);
                assertEquals(seqNum, taskKey.getSeqNum());
                lastSeqNum = seqNum;
            }

            System.out.println("change strategy,indirect source");
            //超时,test reselect consumer
            taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            TestHelper.assertConsumer(taskKey,3);
            processJoinAckMsg(edgeDevice,graftAddr,edgeIp,seqNum);

            //graftfailed 重新选策略，第一次间接回源，3:1
            System.out.println("graftfailed,query seaid again");
            processGraftFailedMsg(edgeDevice,graftAddr,edgeIp,seqNum);
            //失败后的重新查询解析
            simulateSEAEPQueryACK(multicast, 1, littleNodeIp2.toOctets(), littleNodeIp3.toOctets());

            multicastCtlTask.run();

            //check,间接回源
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            assertEquals(1,seaIdInfo.getDownStreamInfos().size());
            assertNotNull(seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort())));
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            MulticastCtlMsg sourceJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(sourceJoinMsg);
            assertTrue(sourceJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
            assertEquals(joinCustominfoSize,sourceJoinMsg.getCustomInfos().size());
            assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(sourceJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0],(byte)CustomInfoType.JoinFlagType.INDIRECT.ordinal());
            assertTrue(sourceJoinMsg.getDstIp().equals(littleNodeIp)||sourceJoinMsg.getDstIp().equals(littleNodeIp4));
            assertTrue(sourceJoinMsg.getExtAddress().equals(sourceIp));
            taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            TestHelper.assertConsumer(taskEle.getTaskKey(),3);
            seqNumOpt = sourceJoinMsg.getCustomInfo(CustomInfoType.SEQ);
            seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
            assertNotEquals(lastSeqNum, seqNum);
            assertEquals(seqNum, taskKey.getSeqNum());
            lastSeqNum = seqNum;

            //回源失败,再次尝试strategy4Trynum次
            for(int i=0;i<strategy4Trynum;i++) {
                //RESEND第一次重发
                taskEle.consume(multicast.multicastService);
                try {
                    Thread.sleep(AppConfig.getScmpResendInterval() + 5);
                } catch (InterruptedException e) {
                }
                //RESEND第二次重发
                taskEle.consume(multicast.multicastService);
                try {
                    Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
                } catch (InterruptedException e) {
                }
                taskEle.consume(multicast.multicastService);

                //check
                seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
                assertNotNull(seaIdInfo);
                assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
                assertEquals(1, seaIdInfo.getDownStreamInfos().size());
                assertNotNull(seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort())));
                taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
                assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
                sourceJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
                assertNotNull(sourceJoinMsg);
                assertTrue(sourceJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_DIRECT));
                assertEquals(joinCustominfoSize,sourceJoinMsg.getCustomInfos().size());
                assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
                assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.URL));
                assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
                assertTrue(sourceJoinMsg.checkCustomInfo(CustomInfoType.ISP));
                assertEquals(sourceJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0],(byte)CustomInfoType.JoinFlagType.DIRECT.ordinal());
                assertTrue(sourceJoinMsg.getDstIp().equals(sourceIp));
                assertTrue(sourceJoinMsg.getExtAddress().equals(sourceIp));
                taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
                TestHelper.assertConsumer(taskEle.getTaskKey(),3);

            }

            //回源失败,再次尝试
            //RESEND第一次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getScmpResendInterval() + 5);
            } catch (InterruptedException e) {
            }
            //RESEND第二次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
            } catch (InterruptedException e) {
            }
            taskEle.consume(multicast.multicastService);
            multicastCtlTask.run();

            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(2, taskKeyMulticastCtlTaskEleMap.size());
            Iterator<Map.Entry<TaskKey, MulticastCtlTaskEle>> iterator = taskKeyMulticastCtlTaskEleMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<TaskKey, MulticastCtlTaskEle> entry = iterator.next();
                MulticastCtlMsg retMsg = entry.getValue().getMsg();
                assertNotNull(retMsg);
                assertTrue(retMsg.getMsgType().equals(MulticastCtlMsgType.GRAFT_FAILED)||retMsg.getMsgType().equals(MulticastCtlMsgType.PRUNE));
                assertTrue(entry.getKey().getDstNode().isPort() && (entry.getKey().getDstNode().getPortValue() == AppConfig.getCltManagerPort())||
                        entry.getKey().getDstNode().isIP() && entry.getKey().getDstNode().getIpValue().equals(sourceIp));
            }
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);

            testHelper.clearSeaIdIp(seaId);
            testHelper.removeLittleNode(littleNodeIp2,littleNodeDevice2);
            testHelper.removeLittleNode(littleNodeIp3,littleNodeDevice3);
            testHelper.removeLittleNode(littleNodeIp4,littleNodeDevice4);
            multicast.seaepService.removeIpsFromCache(edgeDevice);
            multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),Collections.singletonList(littleNodeIp));

            TestHelper.clearSEAEPMsg(multicast.seaepService);
            TestHelper.clearConsumer();
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        System.out.println("test packetProcessor end");
    }


    //测试选点策略为"1:2,2:1,3:2,4:1",多运营商小节点
    private void testPacketProcessor4(Multicast multicast){
        AppConfig.parseSelectNodeStrategies("1:2,2:1,3:2,4:1");
        int strategy3Trynum = 1, strategy4Trynum = 0;//失败后的尝试次数，不包含第一次
        testHelper.addEdgeNode(edgeIp, edgeDevice, Device.ISPType.CHINA_MOBILE);
        testHelper.addLittleNode(littleNodeIp, littleNodeDevice, Device.ISPType.CHINA_TELECOM);
        testHelper.addLittleNode(littleNodeIp2,littleNodeDevice2, Device.ISPType.CHINA_MOBILE);
        testHelper.addLittleNode(littleNodeIp3,littleNodeDevice3, Device.ISPType.CHINA_UNICOM);

        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        testHelper.initDeviceLoad(littleNodeDevice2, AppConfig.LoadLevel.DIRECT);
        testHelper.initDeviceLoad(littleNodeDevice3, AppConfig.LoadLevel.DIRECT);

        multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),Collections.singletonList(littleNodeIp2));
        multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),Collections.singletonList(littleNodeIp3));

        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            System.out.println("test first request");
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            //第一次选择间接回源
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice,edgeIp,Ip6Address.ZERO, edgeIp, edgeIp, Device.ISPType.CHINA_MOBILE));
            MulticastSeaIdInfo seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
            assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
            assertTrue(seaIdInfo.getIsp().equals(Device.ISPType.CHINA_MOBILE));
            assertArrayEquals(url, seaIdInfo.getUrl());

            simulateSEAEPQueryACK(multicast, 1);
            // check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getIsp().equals(Device.ISPType.CHINA_MOBILE));
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            Map<TaskKey, MulticastCtlTaskEle> taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            MulticastCtlMsg indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(indirectJoinMsg);
            assertEquals(MulticastCtlMsgType.JOIN_INDIRECT, indirectJoinMsg.getMsgType());
            assertEquals(joinCustominfoSize, indirectJoinMsg.getCustomInfos().size());
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0], (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal());
            assertEquals(indirectJoinMsg.getDstIp(), littleNodeIp2);
            assertEquals(indirectJoinMsg.getExtAddress(), sourceIp);

            // 测试同一网关来的request在已有解析情况下是否还会发解析
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            assertEquals(1, seaIdInfo.getDownStreamInfos().size());
            assertNotNull(seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort())));

            System.out.println("timeout,call consumer");
            // 超时，重新发起解析
            // test reselect consumer
            TaskKey taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            MulticastCtlTaskEle taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();

            // 第二次选择间接回源尝试strategy3Trynum次
            for (int i = 0; i < strategy3Trynum; i++) {
                TestHelper.assertConsumer(taskKey, 3);

                // RESEND第一次重发
                taskEle.consume(multicast.multicastService);
                try {
                    Thread.sleep(AppConfig.getScmpResendInterval() + 5);
                } catch (InterruptedException e) {
                }
                // RESEND第二次重发
                taskEle.consume(multicast.multicastService);
                try {
                    Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
                } catch (InterruptedException e) {
                }
                //第一次在当前策略重新选点，重新解析
                taskEle.consume(multicast.multicastService);
                System.out.println("timeout,query seaid again");
                //失败后的重新查询解析
                simulateSEAEPQueryACK(multicast, 1);

                seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
                assertNotNull(seaIdInfo);
                assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
                assertEquals(1, seaIdInfo.getDownStreamInfos().size());
                assertNotNull(seaIdInfo.getDownStreamInfos().get(MulticastNode.valueOf(AppConfig.getCltManagerPort())));
                //check，头铁
                taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
                assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
                indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
                assertNotNull(indirectJoinMsg);
                assertTrue(indirectJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
                assertEquals(joinCustominfoSize, indirectJoinMsg.getCustomInfos().size());
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
                assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
                assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0], (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal());
                assertTrue(indirectJoinMsg.getDstIp().equals(littleNodeIp2));
                assertTrue(indirectJoinMsg.getExtAddress().equals(sourceIp));
            }
            testHelper.clearSeaIdIp(seaId);
            testHelper.removeLittleNode(littleNodeIp2,littleNodeDevice2);
            testHelper.removeLittleNode(littleNodeIp3,littleNodeDevice3);
            testHelper.removeLittleNode(littleNodeIp4,littleNodeDevice4);
            testHelper.clearDeviceNodeLoad(littleNodeDevice2);
            testHelper.clearDeviceNodeLoad(littleNodeDevice3);
            testHelper.clearDeviceNodeLoad(littleNodeDevice4);

            testHelper.initSeaIdInfo(null);
            TestHelper.clearSEAEPMsg(multicast.seaepService);
            TestHelper.clearConsumer();
            multicast.seaepService.removeIpsFromCache(edgeDevice);
            multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),Collections.singletonList(littleNodeIp));
            testHelper.removeEdgeNode(edgeIp,edgeDevice);
            testHelper.addEdgeNode(edgeIp, edgeDevice);
            multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),testHelper.getLittleNodeIps());
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        System.out.println("test packetProcessor4 end");
    }


    //测试选点策略为"1:2,2:1,3:2,4:0",重试时更换解析
    private void testPacketProcessor_changeSEAEPResult(Multicast multicast){
        AppConfig.parseSelectNodeStrategies("1:2,2:1,3:2,4:0");
        testHelper.addLittleNode(littleNodeIp2, littleNodeDevice2);
        testHelper.initDeviceLoad(littleNodeDevice2, AppConfig.LoadLevel.DIRECT);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),Collections.singletonList(littleNodeIp));

        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            System.out.println("test first request");
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            //第一次选择间接回源
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice,edgeIp,Ip6Address.ZERO, edgeIp, edgeIp));
            MulticastSeaIdInfo seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
            assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
            assertTrue(seaIdInfo.getIsp().equals(isp));
            assertArrayEquals(url, seaIdInfo.getUrl());

            simulateSEAEPQueryACK(multicast, 1);
            //check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());

            //check
            Map<TaskKey, MulticastCtlTaskEle> taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            MulticastCtlMsg indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(indirectJoinMsg);
            assertTrue(indirectJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
            assertEquals(joinCustominfoSize,indirectJoinMsg.getCustomInfos().size());
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0],(byte)CustomInfoType.JoinFlagType.INDIRECT.ordinal());
            assertTrue(indirectJoinMsg.getDstIp().equals(littleNodeIp));
            assertTrue(indirectJoinMsg.getExtAddress().equals(sourceIp));

            //测试同一网关来的request在已有解析情况下是否还会发解析
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice,edgeIp,Ip6Address.ZERO, edgeIp, edgeIp));
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());

            System.out.println("timeout,call consumer");
            //超时，重新发起解析
            //test reselect consumer
            TaskKey taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            MulticastCtlTaskEle taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            TestHelper.assertConsumer(taskKey,3);
            //RESEND第一次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getScmpResendInterval() + 5);
            } catch (InterruptedException e) {
            }
            //RESEND第二次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
            } catch (InterruptedException e) {
            }
            //重新选点，再当前策略中重新解析
            taskEle.consume(multicast.multicastService);
            System.out.println("timeout,query seaid again,change seaid");

            testHelper.getLittleNodeIps().add(littleNodeIp2);
            multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),testHelper.getLittleNodeIps());

            testHelper.initDeviceLoad(littleNodeDevice2, AppConfig.LoadLevel.DIRECT);
            //失败后的重新查询解析
            simulateSEAEPQueryACK(multicast, 1);

            //check，切换点
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(indirectJoinMsg);
            assertTrue(indirectJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
            assertEquals(joinCustominfoSize,indirectJoinMsg.getCustomInfos().size());
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0],(byte)CustomInfoType.JoinFlagType.INDIRECT.ordinal());
            assertTrue(indirectJoinMsg.getDstIp().equals(littleNodeIp2));
            assertTrue(indirectJoinMsg.getExtAddress().equals(sourceIp));

            testHelper.initSeaIdInfo(null);
            TestHelper.clearSEAEPMsg(multicast.seaepService);
            TestHelper.clearConsumer();
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        System.out.println("test packetProcessor end");
    }


    //测试选点策略为"1:2,2:1,3:2,4:0",重试时更换解析为无可用点
    private void testPacketProcessor_changeSEAEPResult2(Multicast multicast){
        AppConfig.parseSelectNodeStrategies("1:2,2:1,3:2,4:0");
        testHelper.addLittleNode(littleNodeIp2, littleNodeDevice2);
        testHelper.initDeviceLoad(littleNodeDevice2, AppConfig.LoadLevel.DIRECT);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        TestHelper.clearConsumer();
        multicast.seaepService.removeIpsFromCache(edgeDevice);
        multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),Collections.singletonList(littleNodeIp));

        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            System.out.println("test first request");
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            //第一次选择间接回源
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice,edgeIp,Ip6Address.ZERO, edgeIp, edgeIp));
            MulticastSeaIdInfo seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
            assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
            assertTrue(seaIdInfo.getIsp().equals(isp));
            assertArrayEquals(url, seaIdInfo.getUrl());

            simulateSEAEPQueryACK(multicast, 1);
            //check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());

            //check
            Map<TaskKey, MulticastCtlTaskEle> taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            MulticastCtlMsg indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(indirectJoinMsg);
            assertTrue(indirectJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
            assertEquals(joinCustominfoSize,indirectJoinMsg.getCustomInfos().size());
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0],(byte)CustomInfoType.JoinFlagType.INDIRECT.ordinal());
            assertTrue(indirectJoinMsg.getDstIp().equals(littleNodeIp));
            assertTrue(indirectJoinMsg.getExtAddress().equals(sourceIp));

            //测试同一网关来的request在已有解析情况下是否还会发解析
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice,edgeIp,Ip6Address.ZERO, edgeIp, edgeIp));
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());

            System.out.println("timeout,call consumer");
            //超时，重新发起解析
            //test reselect consumer
            TaskKey taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            MulticastCtlTaskEle taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            TestHelper.assertConsumer(taskKey,3);
            //RESEND第一次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getScmpResendInterval() + 5);
            } catch (InterruptedException e) {
            }
            //RESEND第二次重发
            taskEle.consume(multicast.multicastService);
            try {
                Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
            } catch (InterruptedException e) {
            }
            // 重新选点，再当前策略中重新查解析
            taskEle.consume(multicast.multicastService);
            System.out.println("timeout,query seaid again,change seaid");

            multicast.seaepService.removeIpsFromCache(edgeDevice);

            // 失败后的重新查询解析，回调会重选节点，但是选不到
            simulateSEAEPQueryACK(multicast, 1);

            try {
                Thread.sleep(AppConfig.getReselectNodeInterval() + 5);
            } catch (InterruptedException e) {
            }

            // 执行graftFailed
            MulticastCtlTask multicastCtlTask = MulticastCtlTask.valueOf(multicast.multicastService);
            multicastCtlTask.run();

            // check
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            System.out.println("littleNode:" + AppConfig.getLittleProviderSeaId());
            List<Ip6Address> ipsFromCache = seaepService.getIpsFromCache(edgeDevice, AppConfig.getLittleProviderSeaId());
            System.out.println("littleNodes = " + ipsFromCache);


            assertEquals(2, taskKeyMulticastCtlTaskEleMap.size());
            Iterator<Map.Entry<TaskKey, MulticastCtlTaskEle>> iterator = taskKeyMulticastCtlTaskEleMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<TaskKey, MulticastCtlTaskEle> entry = iterator.next();
                MulticastCtlMsg retMsg = entry.getValue().getMsg();
                assertNotNull(retMsg);
                assertTrue(retMsg.getMsgType().equals(MulticastCtlMsgType.GRAFT_FAILED) || retMsg.getMsgType().equals(MulticastCtlMsgType.PRUNE));
                assertTrue(entry.getKey().getDstNode().isPort() && (entry.getKey().getDstNode().getPortValue() == AppConfig.getCltManagerPort()) ||
                        entry.getKey().getDstNode().isIP() && entry.getKey().getDstNode().getIpValue().equals(littleNodeIp));
            }

            testHelper.initSeaIdInfo(null);
            TestHelper.clearSEAEPMsg(multicast.seaepService);
            TestHelper.clearConsumer();
            multicast.seaepService.addIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(),testHelper.getLittleNodeIps());
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        System.out.println("test packetProcessor end");
    }


    private void test_Msgs_While_Querying_NoSEAID(Multicast multicast) {
        AppConfig.parseSelectNodeStrategies("1:2,2:1,3:2,4:1");
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);

        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            System.out.println("test leave while querying");
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //leave
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //不执行request processor
            simulateSEAEPQueryACK(multicast, 1);

            //check
            MulticastSeaIdInfo seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);
            Map<TaskKey, MulticastCtlTaskEle> taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(0, taskKeyMulticastCtlTaskEleMap.size());

            System.out.println("test request while querying");
            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //只有一个解析
            simulateSEAEPQueryACK(multicast, 1);
            //check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            //leave
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);
            TestHelper.clearSEAEPMsg(multicast.seaepService);

            System.out.println("test request while state is cancelled");
            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //leave
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,2);
            //执行request processor
            simulateSEAEPQueryACK(multicast, 2);
            simulateSEAEPQueryACK(multicast, 1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            //leave
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);
            TestHelper.clearSEAEPMsg(multicast.seaepService);

            System.out.println("test other msgs while querying");
            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //graft-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp,
                    MulticastCtlMsgType.GRAFT_ACK, MsgUtil.getLastSeq()));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());

            //heart
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp, MulticastCtlMsgType.HEARTBEAT));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
            //prune-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp, MulticastCtlMsgType.PRUNE_ACK));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
            //只有一个解析
            simulateSEAEPQueryACK(multicast, 1);
            //check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            //leave
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);
            TestHelper.clearSEAEPMsg(multicast.seaepService);
            TestHelper.clearConsumer();
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
    }

    private void test_Msgs_While_Querying_StateIDLE_DownloadNull(Multicast multicast){
        AppConfig.parseSelectNodeStrategies("1:2,2:1,3:2,4:1");
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.IDLE);
        testHelper.initSeaIdInfo(seaIdInfo);

        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            System.out.println("test leave if state==IDLE");
            //leave:执行leave processor
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            //check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            TestHelper.clearSEAEPMsg(multicast.seaepService);

            System.out.println("test repeat request and leave if state==IDLE");
            seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
            seaIdInfo.setMulticastState(MulticastState.IDLE);
            testHelper.initSeaIdInfo(seaIdInfo);
            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //leave
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            //check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);
            TestHelper.clearSEAEPMsg(multicast.seaepService);

            System.out.println("test other msgs while querying");
            seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
            seaIdInfo.setMulticastState(MulticastState.IDLE);
            testHelper.initSeaIdInfo(seaIdInfo);
            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //graft-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp,
                    MulticastCtlMsgType.GRAFT_ACK,MsgUtil.getLastSeq()));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.Querying));
            //heart
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp, MulticastCtlMsgType.HEARTBEAT));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.Querying));
            //prune-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp, MulticastCtlMsgType.PRUNE_ACK));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.Querying));
            TestHelper.clearSEAEPMsg(multicast.seaepService);

            System.out.println("test other msgs while idle");
            seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
            seaIdInfo.setMulticastState(MulticastState.IDLE)
                    .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
            testHelper.initSeaIdInfo(seaIdInfo);
            //graft-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp,
                    MulticastCtlMsgType.GRAFT_ACK,MsgUtil.getLastSeq()));
            checkSEAEPMsgCtx(multicast.seaepService,0);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.IDLE));
            //heart
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp, MulticastCtlMsgType.HEARTBEAT));
            checkSEAEPMsgCtx(multicast.seaepService,0);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.IDLE));
            //prune-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp, MulticastCtlMsgType.PRUNE_ACK));
            checkSEAEPMsgCtx(multicast.seaepService,0);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.IDLE));
            TestHelper.clearSEAEPMsg(multicast.seaepService);
            TestHelper.clearConsumer();
            testHelper.initSeaIdInfo(null);

        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
    }

    private void test_Msgs_While_Querying_StateIDLE_DownloadIDLE(Multicast multicast){
        AppConfig.parseSelectNodeStrategies("1:2,2:1,3:2,4:1");
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.IDLE)
                .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
        testHelper.initSeaIdInfo(seaIdInfo);

        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            System.out.println("test leave if state==IDLE");
            //leave:执行leave processor
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            //check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);
            TestHelper.clearSEAEPMsg(multicast.seaepService);

            System.out.println("test repeat request and leave if state==IDLE");
            seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
            seaIdInfo.setMulticastState(MulticastState.IDLE);
            testHelper.initSeaIdInfo(seaIdInfo);
            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //leave
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            //check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);
            TestHelper.clearSEAEPMsg(multicast.seaepService);

            System.out.println("test other msgs while querying");
            seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
            seaIdInfo.setMulticastState(MulticastState.IDLE)
                    .addDownStream(MulticastNode.valueOf(Ip6Address.ZERO));
            testHelper.initSeaIdInfo(seaIdInfo);
            //request
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            //graft-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp,
                    MulticastCtlMsgType.GRAFT_ACK,MsgUtil.getLastSeq()));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.Querying));
            //heart
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp, MulticastCtlMsgType.HEARTBEAT));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.Querying));
            //prune-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp, MulticastCtlMsgType.PRUNE_ACK));
            checkSEAEPMsgCtx(multicast.seaepService,1);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.Querying));
            //leave
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);
            TestHelper.clearSEAEPMsg(multicast.seaepService);

            System.out.println("test other msgs");
            seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
            seaIdInfo.setMulticastState(MulticastState.IDLE)
                    .addDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort()));
            testHelper.initSeaIdInfo(seaIdInfo);
            //graft-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp,
                    MulticastCtlMsgType.GRAFT_ACK,MsgUtil.getLastSeq()));
            checkSEAEPMsgCtx(multicast.seaepService,0);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.IDLE));
            //heart
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp, MulticastCtlMsgType.HEARTBEAT));
            checkSEAEPMsgCtx(multicast.seaepService,0);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.IDLE));
            //prune-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp, MulticastCtlMsgType.PRUNE_ACK));
            checkSEAEPMsgCtx(multicast.seaepService,0);
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertTrue(seaIdInfo.getMulticastState().equals(MulticastState.IDLE));
            //leave
            multicastPacketProcessor.process(createInboundPacket_Leave(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNull(seaIdInfo);
            TestHelper.clearSEAEPMsg(multicast.seaepService);
            TestHelper.clearConsumer();

        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
    }

    //测试选点策略为"1:2,2:1,3:2,4:1"
    private void testJoinLittlNodeInOtherCtlFieild(Multicast multicast) {
        AppConfig.parseSelectNodeStrategies("1:2,2:1,3:2,4:0");
        int strategy3Trynum = 1, strategy4Trynum = 0;// 失败后的尝试次数，不包含第一次
        testHelper.initSeaIdInfo(null);
        TestHelper.clearSEAEPMsg(multicast.seaepService);
        TestHelper.clearConsumer();

        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.initDeviceLoad(littleNodeDevice2, AppConfig.LoadLevel.DIRECT);
        multicast.seaepService.updateIpsToCache(edgeDevice, AppConfig.getLittleProviderSeaId(), Collections.singletonList(littleNodeIp2));

        DeviceNodeInfo nodeInfo = DeviceNodeInfo.infoBuilder()
                .ip6Address(littleNodeIp2)
                .ispType(Device.ISPType.typeOf(isp.typeCode().byteValue()))
                .upBandwidthLoadRate(0.01f)
                .downBandwidthLoadRate(0.02f)
                .packetLossRate(0)
                .build();
        multicast.multicastService.updateLittleNodeInfo(nodeInfo);

        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            System.out.println("test first request");
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            // 第一次选择间接回源
            multicastPacketProcessor.process(createInboundPacket_Request(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp));
            MulticastSeaIdInfo seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
            assertEquals(sourceIp, seaIdInfo.getSourcePeIp());
            assertTrue(seaIdInfo.getIsp().equals(isp));
            assertArrayEquals(url, seaIdInfo.getUrl());

            simulateSEAEPQueryACK(multicast, 1);
            //check
            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
            Map<TaskKey, MulticastCtlTaskEle> taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            MulticastCtlMsg indirectJoinMsg = taskKeyMulticastCtlTaskEleMap.values().iterator().next().getMsg();
            assertNotNull(indirectJoinMsg);
            assertTrue(indirectJoinMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
            assertEquals(joinCustominfoSize, indirectJoinMsg.getCustomInfos().size());
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.CLUSTER_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.URL));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.DIRECT_FLAG));
            assertTrue(indirectJoinMsg.checkCustomInfo(CustomInfoType.ISP));
            assertEquals(indirectJoinMsg.getCustomInfo(CustomInfoType.DIRECT_FLAG).get().getValue()[0], (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal());
            assertTrue(indirectJoinMsg.getDstIp().equals(littleNodeIp2));
            assertTrue(indirectJoinMsg.getExtAddress().equals(sourceIp));
            TaskKey taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            MulticastCtlTaskEle taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            TestHelper.assertConsumer(taskEle.getTaskKey(),3);
            Optional<CustomInfo> seqNumOpt = indirectJoinMsg.getCustomInfo(CustomInfoType.SEQ);
            int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
            int lastSeqNum = -1;
            assertNotEquals(lastSeqNum, seqNum);
            assertEquals(seqNum, taskKey.getSeqNum());
            lastSeqNum = seqNum;
            processJoinAckMsg(edgeDevice,littleNodeIp2,edgeIp,seqNum);

            //错误SEQ的graft-ok
            processGraftOKMsg(edgeDevice,littleNodeIp2,edgeIp,100);
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            assertEquals(seqNum, taskKey.getSeqNum());

            //正确的graft-ok
            processGraftOKMsg(edgeDevice,littleNodeIp2,edgeIp,seqNum);

            //检查graft-ack task,边缘无seq，因此是-1
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            assertEquals(-1, taskKey.getSeqNum());
/*
            //错误序列号graft-ack，不处理
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp,
                    MulticastCtlMsgType.GRAFT_ACK, 111));
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
            taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
            taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
            assertEquals(-1, taskKey.getSeqNum());

 */

            //无序列号的graft-ack
            multicastPacketProcessor.process(createInboundPacket_CtlMsg(edgeDevice, edgeIp, Ip6Address.ZERO, edgeIp, edgeIp,
                    MulticastCtlMsgType.GRAFT_ACK,-1));
            taskKeyMulticastCtlTaskEleMap = multicast.multicastService.getAllCtlMsgTask();
            assertEquals(0, taskKeyMulticastCtlTaskEleMap.size());

            seaIdInfo = multicast.multicastService.querySeaIdInfo(edgeDevice, seaId);
            assertNotNull(seaIdInfo);
            assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
            assertTrue(seaIdInfo.getUpStreamNode().getIpValue().equals(littleNodeIp2));
            assertNotNull(seaIdInfo.getDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort())));
            assertTrue(seaIdInfo.getDownStream(MulticastNode.valueOf(AppConfig.getCltManagerPort())).getDownStreamState().equals(MulticastState.DownStreamState.SUCCESSFUL));

            testHelper.initSeaIdInfo(null);
            TestHelper.clearSEAEPMsg(multicast.seaepService);
            testHelper.clearDeviceNodeLoad(littleNodeDevice2);
        } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }
        System.out.println("test packetProcessor end");
    }

    private void test_Update(Multicast multicast){
        Ip6Address oriIp = littleNodeIp;
        Ip6Address newIp = sourceIp;
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SUCCESSFUL)
                .setUpStreamNode(MulticastNode.valueOf(sourceIp))
                .addDownStream(MulticastNode.valueOf(edgeIp));
        testHelper.initSeaIdInfo(seaIdInfo);

        multicast.multicastService.processLocalIpUpdated(littleNodeDevice, newIp, oriIp);
        simulateSEAEPQueryACK(multicast, 2, newIp.toOctets());
        simulateSEAEPQueryACK(multicast, 1, newIp.toOctets());
        assertEquals(1, multicast.multicastService.getSEAIDNodes(littleNodeDevice, AppConfig.getLittleProviderSeaId()).size());
        assertTrue(multicast.seaepService.getIpsFromCache(littleNodeDevice, AppConfig.getLittleProviderSeaId()).get(0).equals(sourceIp));

        TestHelper.clearSEAEPMsg(multicast.seaepService);
    }

    private void test_GetLittlenodeBandwidth(Multicast multicast) {
        // 不在本控制域，发起带宽查询
        testHelper.clearDeviceNodeLoad(null);
        testHelper.addEdgeNode(edgeIp, edgeDevice);
        multicast.multicastService.calculateNodeLoad(edgeDevice, littleNodeIp2);

        DeviceNodeInfo nodeInfo = DeviceNodeInfo.infoBuilder()
                .ip6Address(littleNodeIp2)
                .ispType(Device.ISPType.typeOf(isp.typeCode().byteValue()))
                .upBandwidthLoadRate(0.01f)
                .downBandwidthLoadRate(0.02f)
                .packetLossRate(0)
                .build();

        multicast.multicastService.updateLittleNodeInfo(nodeInfo);

        // 在本控制域，更新带宽
        multicast.multicastService.calculateNodeLoad(edgeDevice, littleNodeIp);

        nodeInfo = DeviceNodeInfo.infoBuilder()
                .ip6Address(littleNodeIp)
                .deviceId(littleNodeDevice)
                .ispType(Device.ISPType.typeOf(isp.typeCode().byteValue()))
                .upBandwidthLoadRate(0.02f)
                .downBandwidthLoadRate(0.03f)
                .packetLossRate(0)
                .build();
        multicast.multicastService.updateLittleNodeInfo(nodeInfo);

        Cache<DeviceId, DeviceNodeInfo> littleNodeBandwidthCache = TestHelper.getDeviceIdInfoMap();
        assertNotNull(littleNodeBandwidthCache);
        System.out.println("littleNodeBandwidthCache.asMap() = " + littleNodeBandwidthCache.asMap());
        assertEquals(2, littleNodeBandwidthCache.asMap().size());

        Cache<Ip6Address, DeviceNodeInfo> ipNodeInfo = TestHelper.getIpNodeInfoMap();
        assertNotNull(ipNodeInfo);
        assertEquals(2, ipNodeInfo.asMap().size());
        testHelper.clearDeviceNodeLoad(edgeDevice);
    }

    private PacketContext createInboundPacket_Request(DeviceId deviceId,Ip6Address deviceIp,Ip6Address srcIp,
                                                      Ip6Address dstIp, Ip6Address extAddr,Device.ISPType... requestISP){
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.REQUEST, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets());

        if(requestISP.length>0) {
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) requestISP[0].ordinal()));
        } else {
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, (byte) isp.ordinal()));
        }


        return TestHelper.createInboundPacket(deviceId, dstIp, msg);
    }

    private PacketContext createInboundPacket_CtlMsg(DeviceId deviceId,Ip6Address deviceIp,Ip6Address srcIp,
                                                      Ip6Address dstIp, Ip6Address extAddr,MulticastCtlMsgType ctlMsgType,
                                                     int... seqNum){
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(ctlMsgType, seaId, srcIp, dstIp, extAddr);
        if(seqNum.length>0){
            int[] seqNumArray = Arrays.stream(seqNum).toArray();
            msg.removeCustomInfo(CustomInfoType.SEQ);
            if(seqNumArray[0]!=-1) {
                msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(seqNumArray[0])));
            }
        }

        return TestHelper.createInboundPacket(deviceId, dstIp, msg);
    }

    private PacketContext createInboundPacket_Leave(DeviceId deviceId,Ip6Address deviceIp,Ip6Address srcIp,
                                                    Ip6Address dstIp, Ip6Address extAddr){
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.PRUNE, seaId, srcIp, dstIp, extAddr);

        return TestHelper.createInboundPacket(deviceId, dstIp, msg);
    }

    private PacketContext createInboundPacket_Graft(DeviceId deviceId,Ip6Address deviceIp,Ip6Address srcIp,
                                                      Ip6Address dstIp, Ip6Address extAddr,MulticastCtlMsgType msgType){
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(msgType, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 5))
                //.addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, (byte) msgType.getCustomInfoFlag()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, srcIp.toOctets()));

        return TestHelper.createInboundPacket(deviceId, dstIp, msg);
    }

    private void packetinPkt(Ethernet eth,Ip6Address dstIp){
        DeviceId deviceId = testHelper.getDevice(dstIp);
        ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        InboundPacket inPacket = new DefaultInboundPacket(
                new ConnectPoint(deviceId, PortNumber.portNumber(2)),
                eth,
                byteBuffer,
                null,
                Optional.of(IndexTableId.of(MulticastFlowService.TABLE_0)),
                null);

        PacketContext context = new TestHelper.PktInPacketContext(127L, inPacket, null, false);
        Field multicastPacketProcessorField = BeanTools.getField(multicast.getClass(), "multicastPacketProcessor");
        try {
            MulticastPacketProcessor multicastPacketProcessor = (MulticastPacketProcessor) multicastPacketProcessorField.get(multicast);
            assertNotNull(multicastPacketProcessor);

            multicastPacketProcessor.process(context);

         } catch (IllegalAccessException e) {
            System.out.println("e = " + e);
            throw new RuntimeException(e);
        }

    }

    private PacketContext createInboundPacket_BandWidth(DeviceId deviceId,Ip6Address deviceIp,Ip6Address srcIp,
                                                    Ip6Address dstIp, Ip6Address extAddr){
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.PRUNE, seaId, srcIp, dstIp, extAddr);

        return TestHelper.createInboundPacket(deviceId, dstIp, msg);
    }

    private MsgContext processJoinAckMsg(DeviceId deviceId,Ip6Address srcIP,Ip6Address dstIP, int... seqNum) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_ACK, seaId, srcIP, dstIP, dstIP)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));

        if(seqNum.length>0){
            msg.removeCustomInfo(CustomInfoType.SEQ);
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(Arrays.stream(seqNum).findFirst().getAsInt())));
        }

        MulticastCtlMsgProcessor processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(srcIP);
        MsgContext context = MsgContext.createContext(deviceId, receiveFrom, msg);

        processor.process(context);
        return context;
    }

    private MsgContext processGraftFailedMsg(DeviceId deviceId,Ip6Address srcIP,Ip6Address dstIP, int... seqNum) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, srcIP, dstIP, dstIP)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.FAILED.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, dstIP.toOctets()));

        if(seqNum.length>0){
            msg.removeCustomInfo(CustomInfoType.SEQ);
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(Arrays.stream(seqNum).findFirst().getAsInt())));
        }
        MulticastCtlMsgProcessor processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(srcIP);
        MsgContext context = MsgContext.createContext(deviceId, receiveFrom, msg);

        processor.process(context);
        return context;
    }

    private MsgContext processGraftOKMsg(DeviceId deviceId,Ip6Address srcIP,Ip6Address dstIP, int... seqNum) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, srcIP, dstIP, dstIP)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, dstIP.toOctets()));

        if(seqNum.length>0){
            msg.removeCustomInfo(CustomInfoType.SEQ);
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(Arrays.stream(seqNum).findFirst().getAsInt())));
        }
        MulticastCtlMsgProcessor processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();

        MulticastNode receiveFrom = MulticastNode.valueOf(srcIP);
        MsgContext context = MsgContext.createContext(deviceId, receiveFrom, msg);

        processor.process(context);
        return context;
    }
}