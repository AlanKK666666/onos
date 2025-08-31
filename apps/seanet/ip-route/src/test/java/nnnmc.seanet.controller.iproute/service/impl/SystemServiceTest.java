package nnnmc.seanet.controller.iproute.service.impl;

import nnnmc.seanet.controller.iproute.bean.AppAlarmType;
import nnnmc.seanet.controller.iproute.dao.GatewayProbeDao;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.net.DeviceId;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.task.TaskPriority;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class SystemServiceTest {
    private Logger logger;

    @Mock
    protected ApplicationAlarmService alarmService;
    @Mock
    protected TaskExecuteService taskExecuteService;
    @Mock
    protected GatewayProbeDao gatewayProbeDao;

    private SystemServiceImpl systemService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(SystemServiceTest.class);
        systemService = new SystemServiceImpl();
        systemService.alarmService = alarmService;
        systemService.taskExecuteService = taskExecuteService;
        systemService.gatewayProbeDao = gatewayProbeDao;
    }

    @Test
    public void testExecute() {
        systemService.execute(() -> {
        }, TaskPriority.LEVEL_4);
    }

    @Test
    public void testSchedule() {
        systemService.schedule(() -> {
        });
    }

    @Test
    public void testSchedule3params() {
        systemService.schedule(() -> {
        }, 1, TimeUnit.SECONDS);
    }

    @Test
    public void testScheduleAtFixedRate() {
        systemService.scheduleAtFixedRate(() -> {
        }, 1, 1, TimeUnit.SECONDS);
    }

    @Test
    public void testSendAlarm() {
        systemService.sendAlarm(AppAlarmType.HOST_UNREACHABLE, "test content");
    }

    @Test
    public void testUpdateGatewayState() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        systemService.updateGatewayState(deviceId, ipAddress1, 1);
    }

}
