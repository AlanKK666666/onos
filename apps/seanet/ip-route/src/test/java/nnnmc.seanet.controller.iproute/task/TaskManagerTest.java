package nnnmc.seanet.controller.iproute.task;

import com.google.common.collect.Lists;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.dao.DeviceRibDao;
import nnnmc.seanet.controller.iproute.dao.SystemEnvDao;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostAdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class TaskManagerTest extends IpRouteBaseTest {
    private Logger logger;

    private TaskManager taskManager;
    @Mock
    private HostAdminService hostAdminService;
    @Mock
    private DeviceService deviceService;
    @Mock
    private DeviceRibDao deviceRibDAO;
    @Mock
    private SystemEnvDao systemEnvDao;
    @Mock
    private SystemService systemService;
    @Mock
    private MastershipService mastershipService;


    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(TaskManagerTest.class);
        taskManager = new TaskManager();
        taskManager.hostAdminService = hostAdminService;
        taskManager.deviceService = deviceService;
        taskManager.deviceRibDAO = deviceRibDAO;
        taskManager.systemEnvDao = systemEnvDao;
        taskManager.systemService = systemService;
        taskManager.mastershipService = mastershipService;
    }

    @Test
    public void gatewayTimerCheckTest1() {
        ArrayList<Device> devices = Lists.newArrayList(mockDevice());
        expect(deviceService.getDevices()).andReturn(devices).anyTimes();
        replay(deviceService);

        taskManager.gatewayTimerCheck();
    }

    @Test
    public void gatewayTimerCheckTest2() {
        ArrayList<Device> devices = Lists.newArrayList(mockDevice());
        expect(deviceService.getDevices()).andReturn(devices).anyTimes();
        expect(mastershipService.isLocalMaster(anyObject())).andReturn(true).anyTimes();
        replay(deviceService, mastershipService);

//        taskManager.gatewayTimerCheck();
    }
}
