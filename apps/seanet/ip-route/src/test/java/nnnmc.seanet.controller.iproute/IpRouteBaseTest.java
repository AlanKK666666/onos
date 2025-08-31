package nnnmc.seanet.controller.iproute;

import com.google.common.collect.Sets;
import nnnmc.seanet.controller.iproute.bean.InterfaceId;
import nnnmc.seanet.controller.iproute.bean.IpRoute;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.util.AppContextUtil;
import org.onlab.packet.ChassisId;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DefaultAnnotations;
import org.onosproject.net.DefaultDevice;
import org.onosproject.net.DefaultHost;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.HostId;
import org.onosproject.net.HostLocation;
import org.onosproject.net.PortNumber;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.flow.instructions.Instructions;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.provider.ProviderId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.onlab.packet.MacAddress.valueOf;
import static org.onlab.packet.VlanId.vlanId;
import static org.onosproject.net.Device.Type.SWITCH;
import static org.onosproject.net.DeviceId.deviceId;
import static org.onosproject.net.PortNumber.portNumber;

/**
 * @author puhaiyang
 * @since 2024/3/13 15:43
 * IpRouteBaseTest
 */
public class IpRouteBaseTest {
    protected RibEntry mockRibEntry(DeviceId deviceId, IpPrefix ipPrefix1, IpAddress ipAddress1) {
        return new RibEntry(deviceId, ipPrefix1, ipAddress1);
    }

    protected Host mockHost(DeviceId deviceId, IpAddress hostIpAddress) {
        final ProviderId pid = new ProviderId("of", "foo");
        Host host = new DefaultHost(pid, HostId.hostId(MacAddress.BROADCAST), valueOf(1), vlanId((short) 1),
                new HostLocation(deviceId, portNumber(11), 1),
                Sets.newHashSet(hostIpAddress));
        return host;
    }

    protected Host mockHost(DeviceId deviceId, IpAddress hostIpAddress1,IpAddress hostIpAddress2) {
        final ProviderId pid = new ProviderId("of", "foo");
        Host host = new DefaultHost(pid, HostId.hostId(MacAddress.BROADCAST), valueOf(1), vlanId((short) 1),
                new HostLocation(deviceId, portNumber(11), 1),
                Sets.newHashSet(hostIpAddress1, hostIpAddress2));
        return host;
    }

    protected Host mockHost2Locations(DeviceId deviceId1,DeviceId deviceId2, IpAddress hostIpAddress) {
        final ProviderId pid = new ProviderId("of", "foo");
        Set<HostLocation> hostLocations = new HashSet<>();
        hostLocations.add(new HostLocation(deviceId1, portNumber(1),1));
        hostLocations.add(new HostLocation(deviceId2, portNumber(2),1));
        Host host = new DefaultHost(pid, HostId.hostId(MacAddress.BROADCAST), valueOf(1), vlanId((short) 1),
                hostLocations,Sets.newHashSet(hostIpAddress),true);
        return host;
    }

    protected Device mockDevice(DeviceId deviceId, Device.NodeType nodeType) {
        return mockDevice(deviceId, nodeType, false);
    }

    protected Device mockDevice(DeviceId deviceId, Device.NodeType nodeType, boolean tableReady) {
        DefaultDevice device = new DefaultDevice(new ProviderId("of", "foo"), deviceId, Device.Type.SWITCH,
                "test", "1.0", "1.0",
                "abacab", new ChassisId("c"),
                DefaultAnnotations.EMPTY);
        device.setNodeType(nodeType);
        device.setTableReady(tableReady);
        return device;
    }

    protected Device mockDevice() {
        ProviderId PID = new ProviderId("pof", "1234567890123456");
        DeviceId DID1 = deviceId("pof:1234567890123457");
        DeviceId DID2 = deviceId("pof:1234567890123458");
        String MFR = "whitebox";
        String HW = "1.1.x";
        String SW = "3.9.1";
        String SN1 = "43311-12345";
        String SN2 = "42346-43512";
        ChassisId CID = new ChassisId();
        return new DefaultDevice(PID, DID1, SWITCH, MFR, HW, SW, SN1, CID);
    }


    protected Interface mockInterface() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        interfaceIpAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("2001:a002:200:beef::2"), IpPrefix.valueOf("2001:a002:200:beef::/64")));
        return new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, true);
    }

    protected Interface mockInterface(DeviceId deviceId, IpAddress ipAddress, IpPrefix ipPrefix) {
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        interfaceIpAddresses.add(new InterfaceIpAddress(ipAddress, ipPrefix));
        return new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, true);
    }

    protected void mockAppContextUtil() {
        AppContextUtil.setAppId(new DefaultApplicationId(1, "ipRoute"), new NodeId("1"));
    }

    protected ConnectPoint connectPointNoOF(String id, int port) {
        return new ConnectPoint(DeviceId.deviceId(id), portNumber(port));
    }

    protected IpRoute mockIpRoute() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        Interface intf = new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, false);
        IpRoute mockIpRoute = new IpRoute();
        mockIpRoute.setDeviceId(deviceId);
        mockIpRoute.setNeighborIndex(1);
        mockIpRoute.setEgressPortId(InterfaceId.interfaceId(intf));
        mockIpRoute.setDstPrefix(IpPrefix.IPV4_MULTICAST_PREFIX);
        mockIpRoute.setHostIpAddr(IpAddress.valueOf("192.168.9.12"));
        mockIpRoute.setNextHopHostId(HostId.NONE);
        return mockIpRoute;
    }

    protected DeviceId mockDeviceId() {
        return DeviceId.deviceId("pof:0000000000000001");
    }

    protected FlowRule mockFlowRule() {
        return DefaultFlowRule.builder()
                .withCookie(1)
                .withHardTimeout(111)
                .forDevice(DeviceId.NONE)
                .withPriority(1)
                .build();
    }

    public ConnectPoint mockConnectPoint() {
        return ConnectPoint.deviceConnectPoint("pof:0000000000000001/1");
    }

    /**
     * Mock traffic treatment class used for satisfying API requirements.
     */
    public static class MockTreatment implements TrafficTreatment {
        @Override
        public List<Instruction> deferred() {
            return Collections.emptyList();
        }

        @Override
        public List<Instruction> immediate() {
            return Collections.emptyList();
        }

        @Override
        public List<Instruction> allInstructions() {
            return Collections.emptyList();
        }

        @Override
        public Instructions.TableTypeTransition tableTransition() {
            return null;
        }

        @Override
        public boolean clearedDeferred() {
            return false;
        }

        @Override
        public Instructions.MetadataInstruction writeMetadata() {
            return null;
        }

        @Override
        public Instructions.StatTriggerInstruction statTrigger() {
            return null;
        }

        @Override
        public Instructions.MeterInstruction metered() {
            return null;
        }

        @Override
        public Set<Instructions.MeterInstruction> meters() {
            return Sets.newHashSet();
        }
    }

}
