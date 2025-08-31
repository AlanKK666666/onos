package nnnmc.seanet.stealth.device;

import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.api.StealthDeviceService;
import nnnmc.seanet.stealth.db.StealthDao;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.ChassisId;
import org.onosproject.cluster.NodeId;
import org.onosproject.db.IDatabase;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DefaultDevice;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.task.TaskExecuteService;

import java.util.Map;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/

@RunWith(EasyMockRunner.class)
public class StealthDeviceListenerTest {

    @Mock(type = MockType.NICE)
    DeviceService deviceService;
    @Mock(type = MockType.NICE)
    MastershipService mastershipService;

    @Mock(type = MockType.NICE)
    StealthDeviceService stealthDeviceService;
    @Mock(type = MockType.NICE)
    TaskExecuteService taskExecuteService;

    @Mock(type = MockType.NICE)
    StealthConfigService stealthConfigService;

    @Mock(type = MockType.NICE)
    Device device;
    NodeId local;
    DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
    ProviderId providerId = new ProviderId("seanet", "0000000000000001");

    @Before
    public void setUp(){
        device = new DefaultDevice(
                providerId,
                deviceId,
                Device.Type.SWITCH,
                null,
                null,
                null,
                null,
                new ChassisId()
        );
        local = new NodeId("stealth");
    }
    public void initMock() {
        EasyMock.expect(mastershipService.isLocalMaster(EasyMock.anyObject())).andAnswer(() -> {
           return false;
        }).anyTimes();

        EasyMock.verify();
        EasyMock.replay(mastershipService);
    }
    @Test
    public void test_event(){
        initMock();
        StealthDeviceListener stealthDeviceListener = new StealthDeviceListener(
                deviceService,
                stealthDeviceService,
                taskExecuteService,
                stealthConfigService,
                mastershipService
        );
        DeviceEvent event = new DeviceEvent(DeviceEvent.Type.DEVICE_ADDED,device);
        stealthDeviceListener.event(event);
    }
}
