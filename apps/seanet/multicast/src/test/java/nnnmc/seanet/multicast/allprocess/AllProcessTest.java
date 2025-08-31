package nnnmc.seanet.multicast.allprocess;

import nnnmc.seanet.multicast.Multicast;
import nnnmc.seanet.multicast.constant.MulticastAlarmType;
import nnnmc.seanet.multicast.tool.ComponentContextUtil;
import nnnmc.seanet.multicast.tool.service.FieldInterceptor;
import nnnmc.seanet.multicast.tool.service.ServiceUtil;
import nnnmc.seanet.multicast.tool.TestHelper;
import nnnmc.seanet.multicast.tool.service.annotation.InjectService;
import org.easymock.EasyMock;
import org.easymock.Mock;
import org.easymock.MockType;
import org.easymock.TestSubject;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cfg.impl.ConfigManager;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.DefaultControllerNode;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.CoreService;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.db.IDatabase;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.task.impl.TaskExecuteManager;
import org.osgi.service.component.ComponentContext;

import static org.junit.Assert.assertTrue;

public class AllProcessTest {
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

    @TestSubject
    private Multicast multicast = new Multicast();

    @InjectService(implClazz = ConfigManager.class, order = 1)
    private static ConfigService configService;

    @InjectService(implClazz = TaskExecuteManager.class, order = 2)
    private static TaskExecuteService taskExecuteService;

    private final DefaultApplicationId APP_ID =
            new DefaultApplicationId(1000, Multicast.APP_NAME);

    private static final NodeId nodeId = NodeId.nodeId("a");

    private TestHelper testHelper = new TestHelper();

    @BeforeClass
    public static void beforeClass() {
        // TaskExecuteServiceUtil.closeTaskExecuteService();
        FieldInterceptor.initField(AllProcessTest.class);
    }

    @AfterClass
    public static void afterClass() {
        ServiceUtil.deactivateService();
    }

    @Before
    public void setUp() {
        // 给Manager注入需要的Mock对象
        FieldInterceptor.injectFieldFrom(this);
        ServiceUtil.activateService();
        // 给主类multicast注入Manager类
        FieldInterceptor.injectFieldInto(multicast);
    }

    // @Test
    public void test_all_process() {
        initMock();

        multicast.activate(ComponentContextUtil.getComponentContext(Multicast.class));
        multicast.deactivate(ComponentContextUtil.getComponentContext(Multicast.class));
    }

    private void initMock() {
        EasyMock.expect(coreService.registerApplication(EasyMock.anyString())).andAnswer(() -> {
            return APP_ID;
        }).anyTimes();
        EasyMock.expect(coreService.getAppId(EasyMock.anyShort())).andAnswer(() -> {
            return APP_ID;
        }).anyTimes();

        EasyMock.expect(mastershipService.getMasterFor(EasyMock.anyObject())).andAnswer(() -> {
            return nodeId;
        }).anyTimes();

        EasyMock.expect(clusterService.getLocalNode()).andAnswer(() -> {
            return new DefaultControllerNode(nodeId, IpAddress.valueOf(0));
        }).anyTimes();

        EasyMock.expect(componentConfigService.getProperties(EasyMock.anyString())).andAnswer(() -> {
            return ComponentContextUtil.getProperties(Multicast.class);
        }).anyTimes();

        // EasyMock.expect(configService.getConfig(EasyMock.anyString())).andAnswer(() -> {
        //     // new ObjectNode()
        //     return null;
        // }).anyTimes();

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


        EasyMock.verify();
        EasyMock.replay(coreService, mastershipService, clusterService, componentContext, componentConfigService,
                deviceService, interfaceService, packetService, database,socketService);

    }
}
