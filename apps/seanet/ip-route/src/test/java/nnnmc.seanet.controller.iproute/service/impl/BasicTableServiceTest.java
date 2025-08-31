package nnnmc.seanet.controller.iproute.service.impl;

import com.google.common.collect.Sets;
import nnnmc.seanet.controller.iproute.actions.BasicTableActions;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip4Prefix;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static org.easymock.EasyMock.anyBoolean;
import static org.easymock.EasyMock.anyInt;
import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.eq;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.expectLastCall;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class BasicTableServiceTest {
    private Logger logger;
    private BasicTableServiceImpl basicTableService;

    @Mock
    private FlowRuleService flowRuleService;

    @Mock
    private InterfaceService interfaceService;

    @Mock
    private DeviceService deviceService;

    @Mock
    private BasicTableActions basicTableActions;
    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(BasicTableServiceTest.class);
        basicTableService = new BasicTableServiceImpl();
        basicTableService.flowRuleService = flowRuleService;
        basicTableService.interfaceService = interfaceService;
        basicTableService.deviceService = deviceService;
        basicTableService.basicTableActions = basicTableActions;
    }

    @Test
    public void testInstallUninstallTable() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        Interface intf = mockInterface();
        boolean install = true;

        expect(deviceService.getDevice(deviceId)).andReturn(createMock(Device.class)).anyTimes();
        replay(deviceService);

        expect(interfaceService.getInterfacesByDeviceId(deviceId)).andReturn(Sets.newHashSet(intf)).anyTimes();
        replay(interfaceService);
//        basicTableActions.addRemoveEthTableEntry(eq(deviceId),anyInt(),anyInt(),anyBoolean(),anyObject(MacAddress.class),
//                anyInt(),anyInt(),anyInt(),anyInt(),anyInt(),anyBoolean(),anyBoolean());
//        expectLastCall().once();
        basicTableActions.addRemoveIpv4TableEntry(eq(deviceId), anyInt(),anyObject(Ip4Prefix.class),anyInt(),anyBoolean());
        expectLastCall().once();


        basicTableService.installUninstallTable(deviceId, intf, install);

    }

    private Interface mockInterface() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        interfaceIpAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("2001:a002:200:beef::2"), IpPrefix.valueOf("2001:a002:200:beef::/64")));
        return new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, true);
    }

    private void replayAll() {
        replay(flowRuleService, interfaceService, deviceService, basicTableActions);
    }

    private void verifyAll() {
        verify(flowRuleService, interfaceService, deviceService, basicTableActions);
    }
}
