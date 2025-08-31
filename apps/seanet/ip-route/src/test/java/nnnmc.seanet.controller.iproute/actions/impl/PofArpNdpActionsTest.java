package nnnmc.seanet.controller.iproute.actions.impl;

import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.processor.arpndp.DefaultNeighbourMessageContext;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.ARP;
import org.onlab.packet.Ethernet;
import org.onlab.packet.MacAddress;
import org.onosproject.net.neighbour.NeighbourMessageContext;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 * PofArpNdpActionsTest
 */
@RunWith(EasyMockRunner.class)
public class PofArpNdpActionsTest extends IpRouteBaseTest {
    private Logger logger;
    private PofArpNdpActions pofArpNdpActions;
    @Mock(type = MockType.NICE)
    protected PacketService packetService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(PofArpNdpActionsTest.class);
        pofArpNdpActions = new PofArpNdpActions();
        pofArpNdpActions.packetService = packetService;
    }

    @Test
    public void emptyTest() {
        // Similar setup as the previous test, but testing another method
    }


    @Test
    public void testDrop() {
        NeighbourMessageContext context = DefaultNeighbourMessageContext.createContext(new Ethernet(), mockConnectPoint(), new PofArpNdpActions());
        pofArpNdpActions.drop(context);
    }

    @Test
    public void testFlood() {
        NeighbourMessageContext context = DefaultNeighbourMessageContext.createContext(new Ethernet(), mockConnectPoint(), new PofArpNdpActions());
        pofArpNdpActions.flood(context);
    }

    @Test
    public void testReply() {
        Ethernet ethernet = new Ethernet();
        ethernet.setEtherType(Ethernet.TYPE_ARP);
        ARP arp = new ARP();
        arp.setTargetProtocolAddress(1);
        arp.setSenderProtocolAddress(2);
        arp.setOpCode(ARP.OP_REQUEST);
        ethernet.setPayload(arp);
        ethernet.setSourceMACAddress(MacAddress.BROADCAST);

        NeighbourMessageContext context = DefaultNeighbourMessageContext.createContext(ethernet, mockConnectPoint(), new PofArpNdpActions());
        pofArpNdpActions.reply(context, MacAddress.BROADCAST);
    }

    @Test
    public void testForward() {
        Ethernet ethernet = new Ethernet();
        ethernet.setEtherType(Ethernet.TYPE_ARP);
        ARP arp = new ARP();
        arp.setTargetProtocolAddress(1);
        arp.setSenderProtocolAddress(2);
        arp.setOpCode(ARP.OP_REQUEST);
        arp.setSenderHardwareAddress(MacAddress.BROADCAST.toBytes());
        arp.setTargetHardwareAddress(MacAddress.BROADCAST.toBytes());
        arp.setSenderProtocolAddress(MacAddress.BROADCAST.toBytes());
        arp.setTargetProtocolAddress(MacAddress.BROADCAST.toBytes());

        ethernet.setPayload(arp);
        ethernet.setSourceMACAddress(MacAddress.BROADCAST);
        ethernet.setDestinationMACAddress(MacAddress.BROADCAST.toBytes());

        NeighbourMessageContext context = DefaultNeighbourMessageContext.createContext(ethernet, mockConnectPoint(), new PofArpNdpActions());
        pofArpNdpActions.forward(context, mockConnectPoint());
    }

    @Test
    public void testForward2() {
        Ethernet ethernet = new Ethernet();
        ethernet.setEtherType(Ethernet.TYPE_ARP);
        ARP arp = new ARP();
        arp.setTargetProtocolAddress(1);
        arp.setSenderProtocolAddress(2);
        arp.setOpCode(ARP.OP_REQUEST);
        arp.setSenderHardwareAddress(MacAddress.BROADCAST.toBytes());
        arp.setTargetHardwareAddress(MacAddress.BROADCAST.toBytes());
        arp.setSenderProtocolAddress(MacAddress.BROADCAST.toBytes());
        arp.setTargetProtocolAddress(MacAddress.BROADCAST.toBytes());

        ethernet.setPayload(arp);
        ethernet.setSourceMACAddress(MacAddress.BROADCAST);
        ethernet.setDestinationMACAddress(MacAddress.BROADCAST.toBytes());

        NeighbourMessageContext context = DefaultNeighbourMessageContext.createContext(ethernet, mockConnectPoint(), new PofArpNdpActions());
        pofArpNdpActions.forward(context, mockInterface());
    }
}
