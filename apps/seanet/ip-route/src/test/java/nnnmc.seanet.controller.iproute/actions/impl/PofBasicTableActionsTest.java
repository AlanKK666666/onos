package nnnmc.seanet.controller.iproute.actions.impl;

import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.actions.FlowRuleActions;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip4Prefix;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.Ip6Prefix;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class PofBasicTableActionsTest extends IpRouteBaseTest {
    private Logger logger;
    private PofBasicTableActions pofBasicTableActions;
    @Mock(type = MockType.NICE)
    protected FlowRuleActions flowRuleActions;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(PofBasicTableActionsTest.class);
        pofBasicTableActions = new PofBasicTableActions();
        pofBasicTableActions.pofFlowRuleActions = flowRuleActions;
    }

    @Test
    public void emptyTest() {
        // Similar setup as the previous test, but testing another method
    }

    @Test
    public void testAddRemoveEthTableEntry1() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        pofBasicTableActions.addRemoveEthTableEntryV2(deviceId, 1, 0, MacAddress.BROADCAST, -1, 0, true);
    }

    @Test
    public void testAddRemoveEthTableEntry2() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        pofBasicTableActions.addRemoveEthTableEntryV2(deviceId, 1, 0, MacAddress.BROADCAST, -1, 0, false);
    }

    @Test
    public void testAddRemoveEthTableEntry3() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        pofBasicTableActions.addRemoveEthTableEntryV2(deviceId, 1, 0, MacAddress.BROADCAST, 0, 0, false);
    }

    @Test
    public void testAddRemoveIpv4TableEntry1() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        pofBasicTableActions.addRemoveIpv4TableEntry(deviceId, 1, Ip4Prefix.valueOf("192.168.1.0/24"), 1, true);
    }

    @Test
    public void testAddRemoveIpv4TableEntry2() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        pofBasicTableActions.addRemoveIpv4TableEntry(deviceId, 1, Ip4Prefix.valueOf("192.168.1.0/24"), 1, false);
    }

    @Test
    public void testAddRemoveLocalIpvTableEntry1() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        pofBasicTableActions.addRemoveLocalIpvTableEntry(deviceId, 1, Ip6Prefix.valueOf("2001::1/96"), 1, true);
    }

    @Test
    public void testAddRemoveLocalIpvTableEntry2() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        pofBasicTableActions.addRemoveLocalIpvTableEntry(deviceId, 1, Ip6Prefix.valueOf("2001::1/96"), 1, false);
    }

    @Test
    public void testAddSrcTableEntry() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        pofBasicTableActions.addSrcTableEntry(deviceId, 1, Ip6Address.valueOf("2001::1"));
    }

    @Test
    public void testRemoveSrcTableEntry() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        pofBasicTableActions.removeSrcTableEntry(deviceId, 1, IpAddress.valueOf("2001::1"));
    }
}
