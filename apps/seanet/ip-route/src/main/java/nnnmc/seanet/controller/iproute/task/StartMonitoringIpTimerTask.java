package nnnmc.seanet.controller.iproute.task;

import org.onlab.packet.ARP;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onlab.packet.ndp.NeighborSolicitation;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Set;
import java.util.TimerTask;

/**
 * @author puhaiyang
 * @since 2023/11/23 16:52
 * StartMonitoringIpTimerTask
 */
public class StartMonitoringIpTimerTask {

    private final Logger log = LoggerFactory.getLogger(getClass());

    private final PacketService packetService;
    private final InterfaceService interfaceService;

    public StartMonitoringIpTimerTask(InterfaceService interfaceService, PacketService packetService) {
        this.interfaceService = interfaceService;
        this.packetService = packetService;
    }

    public class Task extends TimerTask {
        private DeviceId deviceId;
        private IpAddress targetIp;

        public Task(DeviceId deviceId, IpAddress targetIp) {
            this.deviceId = deviceId;
            this.targetIp = targetIp;
        }

        @Override
        public void run() {
            try {
                execute(deviceId, targetIp);
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            }
        }
    }


    /**
     * execute
     *
     * @param deviceId deviceId
     * @param targetIp targetIp
     */
    public void execute(DeviceId deviceId, IpAddress targetIp) {
        log.trace("flood for targetIp, deviceId = {}, targetIp = {}", deviceId, targetIp);
        if (targetIp.isIp6() && IPv6.isLinkLocalAddress(targetIp.toOctets())) {
            floodForLinkLocalAddress(deviceId, targetIp);
            return;
        }

        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
        Ethernet probePacket = null;

        for (Interface intf : intfs) {
            List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
            for (int i = 0; i < intfIpAddresses.size(); i++) {
                InterfaceIpAddress intfIp = intfIpAddresses.get(i);

                if (intfIp.subnetAddress().contains(targetIp)) {
                    IpAddress ipAddress = intfIp.ipAddress();
                    if (ipAddress.isIp6() && targetIp.isIp6()) {
                        byte[] destIp = IPv6.getSolicitNodeAddress(targetIp.toOctets());
                        probePacket = NeighborSolicitation.buildNdpSolicit(targetIp.getIp6Address(),
                                ipAddress.getIp6Address(), Ip6Address.valueOf(destIp), intf.mac(),
                                MacAddress.valueOf(IPv6.getMCastMacAddress(destIp)), intf.vlan());

                    } else if (ipAddress.isIp4() && targetIp.isIp4()) {
                        probePacket = buildArpRequest(targetIp, ipAddress.getIp4Address(), intf.mac(), intf.vlan());
                    }

                    if (probePacket == null) {
                        log.warn("startMonitoringIp Not able to build the probe packet");
                        return;
                    }

                    TrafficTreatment treatment = DefaultTrafficTreatment.builder().setOutput(intf.connectPoint().port())
                            .build();

                    OutboundPacket outboundPacket = new DefaultOutboundPacket(deviceId, treatment,
                            ByteBuffer.wrap(probePacket.serialize()));

                    packetService.emit(outboundPacket);

                }
            }
        }
    }


    /**
     * floodForLinkLocalAddress
     *
     * @param deviceId deviceId
     * @param targetIp targetIp
     */
    private void floodForLinkLocalAddress(DeviceId deviceId, IpAddress targetIp) {
        log.debug("flood for link local address, targetIp = {}", targetIp);
        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
        for (Interface intf : intfs) {
            List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
            for (int i = 0; i < intfIpAddresses.size(); i++) {
                IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
                if (ipAddress.isIp6()) {
                    byte[] destIp = IPv6.getSolicitNodeAddress(targetIp.toOctets());
                    Ethernet probePacket = NeighborSolicitation.buildNdpSolicit(
                            targetIp.getIp6Address(),
                            ipAddress.getIp6Address(),
                            Ip6Address.valueOf(destIp),
                            intf.mac(),
                            MacAddress.valueOf(IPv6.getMCastMacAddress(destIp)),
                            intf.vlan()
                    );
                    if (probePacket == null) {
                        log.warn("Not able to build the probe packet");
                        return;
                    }
                    TrafficTreatment treatment = DefaultTrafficTreatment.builder()
                            .setOutput(intf.connectPoint().port())
                            .build();

                    OutboundPacket outboundPacket = new DefaultOutboundPacket(deviceId, treatment, ByteBuffer.wrap(probePacket.serialize()));

                    packetService.emit(outboundPacket);
                }
            }
        }

    }

    /**
     * 参考HostMonitor
     *
     * @param targetIp  targetIp
     * @param sourceIp  sourceIp
     * @param sourceMac sourceMac
     * @param vlan      vlan
     * @return Ethernet
     */
    private Ethernet buildArpRequest(IpAddress targetIp, IpAddress sourceIp, MacAddress sourceMac, VlanId vlan) {
        ARP arp = new ARP();
        arp.setHardwareType(ARP.HW_TYPE_ETHERNET).setHardwareAddressLength((byte) Ethernet.DATALAYER_ADDRESS_LENGTH)
                .setProtocolType(ARP.PROTO_TYPE_IP).setProtocolAddressLength((byte) IpAddress.INET_BYTE_LENGTH)
                .setOpCode(ARP.OP_REQUEST);

        arp.setSenderHardwareAddress(sourceMac.toBytes()).setSenderProtocolAddress(sourceIp.toOctets())
                .setTargetHardwareAddress(MacAddress.ZERO.toBytes()).setTargetProtocolAddress(targetIp.toOctets());

        Ethernet ethernet = new Ethernet();
        ethernet.setEtherType(Ethernet.TYPE_ARP).setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(sourceMac).setPayload(arp);

        if (!vlan.equals(VlanId.NONE)) {
            ethernet.setVlanID(vlan.toShort());
        }

        ethernet.setPad(true);

        return ethernet;
    }

}
