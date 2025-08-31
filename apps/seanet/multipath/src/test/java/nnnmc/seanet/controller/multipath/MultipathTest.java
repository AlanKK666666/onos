//package nnnmc.seanet.controller.multipath;
//
//import com.fasterxml.jackson.databind.JsonNode;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.fasterxml.jackson.databind.node.ObjectNode;
//import com.mongodb.client.MongoClient;
//import com.mongodb.client.MongoDatabase;
//import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
//import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
//import nnnmc.seanet.controller.multipath.util.AppContextUtil;
//import nnnmc.seanet.controller.multipath.util.BeanUtil;
//import nnnmc.seanet.controller.multipath.util.MongoDBUtil;
//import nnnmc.seanet.controller.multipath.util.TestHelper;
//import org.apache.commons.lang3.tuple.Pair;
//import org.easymock.*;
//import org.junit.AfterClass;
//import org.junit.Before;
//import org.junit.BeforeClass;
//import org.junit.Test;
//import org.junit.runner.RunWith;
//import org.onlab.packet.Ip6Address;
//import org.onlab.packet.IpAddress;
//import org.onosproject.alarm.ApplicationAlarmService;
//import org.onosproject.cfg.ComponentConfigService;
//import org.onosproject.cfg.ConfigProperty;
//import org.onosproject.cfg.ConfigService;
//import org.onosproject.cluster.ClusterService;
//import org.onosproject.cluster.DefaultControllerNode;
//import org.onosproject.cluster.NodeId;
//import org.onosproject.core.CoreService;
//import org.onosproject.core.DefaultApplicationId;
//import org.onosproject.db.IDatabase;
//import org.onosproject.mastership.MastershipService;
//import org.onosproject.net.DeviceId;
//import org.onosproject.net.device.DeviceService;
//import org.onosproject.net.flow.DeviceFlowTableService;
//import org.onosproject.net.flow.FlowRuleService;
//import org.onosproject.net.intf.InterfaceService;
//import org.onosproject.net.socket.SocketService;
//import org.onosproject.task.TaskExecuteService;
//import org.osgi.service.component.ComponentContext;
//
//import java.util.*;
//import java.util.concurrent.ConcurrentHashMap;
//import java.util.concurrent.ConcurrentLinkedQueue;
//import java.util.concurrent.atomic.AtomicInteger;
//
///**
// * @author fany
// * @since 2024/04/02
// **/
//@RunWith(EasyMockRunner.class)
//public class MultipathTest {
//    @Mock(type = MockType.NICE)
//    private FlowRuleService flowRuleService;
//    @Mock(type = MockType.NICE)
//    private CoreService coreService;
//    @Mock(type = MockType.NICE)
//    private ClusterService clusterService;
//    @Mock(type = MockType.NICE)
//    private MastershipService mastershipService;
//    @Mock(type = MockType.NICE)
//    private DeviceService deviceService;
//    @Mock(type = MockType.NICE)
//    private DeviceFlowTableService deviceFlowTableService;
//    @Mock(type = MockType.NICE)
//    private IDatabase database;
//    @Mock(type = MockType.NICE)
//    private TaskExecuteService taskExecuteService;
//    @Mock(type = MockType.NICE)
//    private ConfigService configService;
//    @Mock(type = MockType.NICE)
//    private ComponentConfigService componentConfigService;
//    @Mock(type = MockType.NICE)
//    private SocketService socketService;
//    @Mock(type = MockType.NICE)
//    private static ApplicationAlarmService applicationAlarmService;
//    @Mock(type = MockType.NICE)
//    private InterfaceService interfaceService;
//    @Mock(type = MockType.NICE)
//    private ComponentContext componentContext;
//
//    @TestSubject
//    private MultipathApp multipathApp = new MultipathApp();
//
//    private TestHelper testHelper = new TestHelper();
//
//    private static final String APP_NAME = "testMultipath";
//
//    private static final DefaultApplicationId APP_ID = new DefaultApplicationId((int) 1000, APP_NAME);
//    private static final NodeId nodeId = NodeId.nodeId("aaa");
//
//    protected static IDatabase iDatabase;
//    protected static MongoClient mongoClient;
//    protected static MultipathDbService multipathDbService;
//
//    List<Integer> topoIdList = new ArrayList<>();
//    List<Integer> topoWeight = new ArrayList<>(Collections.nCopies(16, 4));
//    List<Ip6Address> relayNodeIpList = new ArrayList<>();
//    int relayTopo = 16;
//    Map<Ip6Address, Integer> relayIpAndWeight = new ConcurrentHashMap<>();
//
//    Ip6Address ip11 = Ip6Address.valueOf("2001:1001:200:beef::2");
//    Ip6Address ip12 = Ip6Address.valueOf("2001:a001:200:beef::2");
//
//    Ip6Address ip21 = Ip6Address.valueOf("2001:1002:200:beef::2");
//    Ip6Address ip22 = Ip6Address.valueOf("2001:2002:200:beef::2");
//    Ip6Address ip23 = Ip6Address.valueOf("2001:3002:200:beef::2");
//    Ip6Address ip24 = Ip6Address.valueOf("2001:a002:200:beef::2");
//
//    DeviceId device1 = DeviceId.deviceId("pof:00000000000003e9");
//    DeviceId device2 = DeviceId.deviceId("pof:00000000000003ea");
//
//    private void initMock() {
//        EasyMock.expect(coreService.registerApplication(EasyMock.anyString())).andAnswer(() -> APP_ID).anyTimes();
//        EasyMock.expect(clusterService.getLocalNode()).andAnswer(() -> new DefaultControllerNode(nodeId, IpAddress.valueOf(0))).anyTimes();
//        componentConfigService.registerProperties(EasyMock.anyObject());
//
//        EasyMock.expect(componentConfigService.getProperties(EasyMock.anyString())).andAnswer(() -> {
//            Set<ConfigProperty> configProperties = new HashSet<>();
//            ConfigProperty configProperty = ConfigProperty.defineProperty(OsgiPropertyConstants.CHECK_SEAEP_TIMEOUT_INTERVAL, ConfigProperty.Type.INTEGER, String.valueOf(OsgiPropertyConstants.CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT), "test");
//            configProperties.add(configProperty);
//            configProperty = ConfigProperty.defineProperty(OsgiPropertyConstants.SEAEP_TIMEOUT, ConfigProperty.Type.INTEGER, String.valueOf(OsgiPropertyConstants.SEAEP_TIMEOUT_DEFAULT), "test");
//            configProperties.add(configProperty);
//            configProperty = ConfigProperty.defineProperty(OsgiPropertyConstants.SEAEP_RETRY_TIMES, ConfigProperty.Type.INTEGER, String.valueOf(OsgiPropertyConstants.SEAEP_RETRY_TIMES_DEFAULT), "test");
//            configProperties.add(configProperty);
//            configProperty = ConfigProperty.defineProperty(OsgiPropertyConstants.SEAEP_LEVEL, ConfigProperty.Type.STRING, OsgiPropertyConstants.SEAEP_LEVEL_DEFAULT, "test");
//            configProperties.add(configProperty);
//            configProperty = ConfigProperty.defineProperty(OsgiPropertyConstants.QUERY_RELAY_NODE_INTERVAL, ConfigProperty.Type.INTEGER, String.valueOf(OsgiPropertyConstants.QUERY_RELAY_NODE_INTERVAL_DEFAULT), "test");
//            configProperties.add(configProperty);
//            return configProperties;
//        }).anyTimes();
//
//        EasyMock.expect(deviceService.getAvailableDevices()).andAnswer(() -> {
//            return testHelper.getDevices();
//        }).anyTimes();
//
//        EasyMock.expect(mastershipService.getMasterFor(EasyMock.anyObject())).andAnswer(() -> nodeId).anyTimes();
//
//        flowRuleService.removeFlowRules(EasyMock.anyObject());
//        flowRuleService.applyFlowRules(EasyMock.anyObject());
//
//        EasyMock.expect(applicationAlarmService.sendAlarm(EasyMock.anyObject())).andAnswer(() -> true).anyTimes();
//
//        EasyMock.expect(configService.getConfig(MultipathConsts.MULTIPATH_CONFIG_KEY)).andAnswer(() -> {
//            ObjectMapper objectMapper = new ObjectMapper();
//            JsonNode jsonNode = objectMapper.readTree(testHelper.jsonString);
//            return (ObjectNode) jsonNode;
//        }).anyTimes();
//
//        EasyMock.expect(database.delete(EasyMock.anyString(), EasyMock.anyObject())).andAnswer(() -> 1L).anyTimes();
//
//        EasyMock.verify();
//        EasyMock.replay(flowRuleService, coreService, clusterService, mastershipService,
//                deviceService, deviceFlowTableService, database, taskExecuteService,
//                configService, componentConfigService, socketService,
//                applicationAlarmService, interfaceService, componentContext);
//    }
//
//    @BeforeClass
//    public static void init() {
//        Pair<MongoClient, IDatabase> clientAndDataBase = MongoDBUtil.initVirtualDataBase();
//        iDatabase = clientAndDataBase.getRight();
//        mongoClient = clientAndDataBase.getLeft();
//
//        multipathDbService = MultipathDbService.instance(iDatabase, applicationAlarmService);
//    }
//
//    @Before
//    public void setup() {
//        topoIdList.add(2);
//        topoIdList.add(3);
//        topoIdList.add(relayTopo);
//
//        relayNodeIpList.add(ip21);
//        relayNodeIpList.add(ip22);
//        relayNodeIpList.add(ip23);
//        relayNodeIpList.add(ip24);
//
//        relayIpAndWeight.put(ip21, 1);
//        relayIpAndWeight.put(ip22, 1);
//        relayIpAndWeight.put(ip23, 1);
//        relayIpAndWeight.put(ip24, 1);
//
//        testHelper.addDevice(ip11, device1);
//        testHelper.addDevice(ip12, device1);
//
//        testHelper.addDevice(ip21, device2);
//        testHelper.addDevice(ip22, device2);
//        testHelper.addDevice(ip23, device2);
//        testHelper.addDevice(ip24, device2);
//
//        AppContextUtil.setAppId(new DefaultApplicationId(100, APP_NAME), nodeId);
//    }
//
//    @AfterClass
//    public static void finalized() {
//        clearOperations();
//
//        if (Objects.nonNull(mongoClient)) {
//            MongoDatabase mongoDatabase = mongoClient.getDatabase(MongoDBUtil.DB_NAME_ONOS);
//            mongoDatabase.drop();
//            mongoClient.close();
//        }
//        MongoDBUtil.clearVirtualDataBase();
//    }
//
//    @Test
//    public void testActivate() {
//        initMock();
//
//        multipathApp.activate(componentContext);
//    }
//
//    private static void clearOperations() {
//        try {
//            ConcurrentLinkedQueue writeModels = BeanUtil.getValue(multipathDbService, "writeModels", ConcurrentLinkedQueue.class);
//            if (writeModels != null) {
//                writeModels.clear();
//            }
//            AtomicInteger writeModelSize = BeanUtil.getValue(multipathDbService, "writeModelSize", AtomicInteger.class);
//            if (writeModelSize != null) {
//                writeModelSize.set(0);
//            }
//        } catch (Exception ignored) {
//        }
//    }
//
//}
