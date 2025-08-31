package nnnmc.seanet.stealth.device;

import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.api.StealthDeviceService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.task.TaskExecuteService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
public class StealthInterfaceEventTaskTest {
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


    @Test
    public void test_run(){
        NodeId local = new NodeId("stealth");

        List<InterfaceIpAddress> ipAddresses = new ArrayList<>();
        ipAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("240e:39a:e20:1fb1:89d4:fa48:6228:52b3"), IpPrefix.IPV6_LINK_LOCAL_PREFIX));

        InterfaceEvent event = new InterfaceEvent(InterfaceEvent.Type.INTERFACE_ADDED, new Interface(
                "name1", new ConnectPoint(deviceId,null),
                ipAddresses,
                new MacAddress(new byte[6]),
                VlanId.vlanId((short) 100)
        ));

        StealthInterfaceEventTask stealthInterfaceEventTask = new StealthInterfaceEventTask(
                mastershipService,
                local,
                event
        );
        stealthInterfaceEventTask.run();
    }
}
