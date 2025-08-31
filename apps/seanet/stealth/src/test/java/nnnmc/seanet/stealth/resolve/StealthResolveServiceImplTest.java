package nnnmc.seanet.stealth.resolve;

import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.api.StealthDaoService;
import nnnmc.seanet.stealth.api.StealthFlowRuleService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.mastership.MastershipService;

import java.util.HashSet;
import java.util.Set;

import static nnnmc.seanet.stealth.consts.StealthPropertyConst.*;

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
public class StealthResolveServiceImplTest {


    @Mock(type = MockType.NICE)
    StealthConfigService stealthConfigService;
    @Mock(type = MockType.NICE)
    DeviceService deviceService;
    @Mock(type = MockType.NICE)
    StealthFlowRuleService stealthFlowRuleService;
    @Mock(type = MockType.NICE)
    StealthDaoService stealthDaoService;
    @Mock(type = MockType.NICE)
    TaskExecuteService taskExecuteService;
    @Mock(type = MockType.NICE)
    ApplicationAlarmService applicationAlarmService;
    @Mock(type = MockType.NICE)
    SocketService socketService;
    @Mock(type = MockType.NICE)
    MastershipService mastershipService;
    @Mock(type = MockType.NICE)
    ClusterService clusterService;
    @Before
    public void setUp() {
        EasyMock.expect(stealthConfigService.getSeaIds()).andAnswer(() -> {
            Set<String> stringSet = new HashSet<>();
            return stringSet;
        }).anyTimes();

        EasyMock.expect(stealthConfigService.getAvailablePofDevices()).andAnswer(() -> {
            Set<DeviceId> deviceIdSet = new HashSet<>();
            deviceIdSet.add(DeviceId.deviceId("pof:000000000000008e"));
            return deviceIdSet;
        }).anyTimes();

        EasyMock.expect(stealthConfigService.getStealthConfDevices(EasyMock.anyObject())).andAnswer(() -> {
            Set<DeviceId> deviceIdSet = new HashSet<>();
            deviceIdSet.add(DeviceId.deviceId("pof:000000000000008e"));
            return deviceIdSet;
        }).anyTimes();

        EasyMock.expect(stealthConfigService.getDeviceIps(EasyMock.anyObject())).andAnswer(() -> {
            Set<IpAddress> ipAddresses = new HashSet<>();
            ipAddresses.add(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236"));
            return ipAddresses;
        }).anyTimes();

        EasyMock.verify();
        EasyMock.replay(stealthConfigService);
    }

    @Test
    public void  test_handleResp(){
        StealthResolveServiceImpl stealthResolveService = new StealthResolveServiceImpl(
             stealthConfigService,
             deviceService,
             stealthFlowRuleService,
             stealthDaoService,
             taskExecuteService,
             applicationAlarmService,
             socketService,
             mastershipService
        );

        StealthResolveContext context = new StealthResolveContext((byte)13,"xxxx");
        Set<IpAddress> ipAddresses = new HashSet<>();
        ipAddresses.add(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236"));
        context.setIps(ipAddresses);
        stealthResolveService.handleResp(context);

    }

    @Test
    public void  test_registerDevice(){
        StealthResolveServiceImpl stealthResolveService = new StealthResolveServiceImpl(
                stealthConfigService,
                deviceService,
                stealthFlowRuleService,
                stealthDaoService,
                taskExecuteService,
                applicationAlarmService,
                socketService,
                mastershipService
        );
        stealthResolveService.registerDevice(
                DeviceId.deviceId("pof:000000000000008e"),
                "xxxxxx",
                IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236"),
                0x0f
                );
    }

}
