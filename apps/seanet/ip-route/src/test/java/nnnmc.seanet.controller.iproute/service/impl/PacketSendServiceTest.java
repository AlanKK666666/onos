package nnnmc.seanet.controller.iproute.service.impl;

import nnnmc.seanet.controller.iproute.service.SystemService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class PacketSendServiceTest {
    private Logger logger;
    @Mock
    private InterfaceService interfaceService;
    @Mock
    private PacketService packetService;
    @Mock
    private SystemService systemService;
    private PacketSendServiceImpl packetSendService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(PacketSendServiceTest.class);
        packetSendService = new PacketSendServiceImpl();
        packetSendService.interfaceService = interfaceService;
        packetSendService.packetService = packetService;
        packetSendService.systemService = systemService;
    }

    @Test
    public void sendArpNdp() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress ipAddress1 = IpAddress.valueOf("192.168.0.1");
        IpAddress ipAddress2 = IpAddress.valueOf("192.168.0.2");

        Set<IpAddress> ipAddressList = new HashSet<>();
        ipAddressList.add(ipAddress1);
        ipAddressList.add(ipAddress2);

        EasyMock.expect(systemService.schedule(EasyMock.anyObject())).andReturn(null).anyTimes();
        EasyMock.replay(systemService);

        packetSendService.sendArpNdp(deviceId, ipAddressList);

//        EasyMock.verify(systemService);
    }
}
