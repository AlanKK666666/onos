package nnnmc.seanet.controller.rib;

import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.ARP;
import org.onlab.packet.Data;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP;
import org.onlab.packet.ICMP6;
import org.onlab.packet.ICMPEcho;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onlab.packet.IpAddress.Version;
import org.onlab.packet.ndp.NeighborSolicitation;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.google.common.base.Strings;

import nnnmc.seanet.controller.api.RibEntry;
import nnnmc.seanet.controller.api.RibService;
import static nnnmc.seanet.controller.OsgiPropertyConstants.*;
import static org.onlab.util.Tools.get;
import static org.onlab.util.Tools.groupedThreads;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

@Service
@Component(immediate = true, property = { ENABLE_PING + ":Boolean=" + DEFAULT_ENABLE_PING, })
public class DefaultPingService implements PingService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    
    private boolean enablePing = false;

    private NodeId local;
    
    private InternalPacketProcessor processor = new InternalPacketProcessor();

    @Activate
    public void activate(ComponentContext context) {
        componentConfigService.registerProperties(getClass());
        modified(context);
        
        local = clusterService.getLocalNode().id();
        
        log.info("activate");
    }

    @Deactivate
    public void deactivate() {

        if (enablePing) {
            packetService.removeProcessor(processor);
        }
        componentConfigService.unregisterProperties(getClass(), false);
        log.info("deactivate");
    }

    private Map<Task, Boolean> tasks = new TreeMap<Task, Boolean>();

    public void pingInternal(DeviceId deviceId, IpAddress hostIpAddress) {
        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
        for (Interface intf : intfs) {
            for (InterfaceIpAddress intfIp : intf.ipAddressesList()) {
                if ((hostIpAddress.isIp4() && intfIp.ipAddress().isIp4())
                        || (hostIpAddress.isIp6() && intfIp.ipAddress().isIp6())) {
                    Task task = new Task(deviceId, intfIp.ipAddress(), hostIpAddress);
                    tasks.put(task, Boolean.FALSE);
                }
            }
        }

        Optional<RibEntry> ribEntry = ribService.longestPrefixMatch(deviceId, hostIpAddress);
        if (ribEntry.isPresent()) {
            Interface egressInterface = null;
            IpAddress directConnectedIpAddress = null;

            IpAddress nextHop = ribEntry.get().nextHop();
            if (nextHop == null) {
                nextHop = hostIpAddress;
            }
           
            for (Interface intf : intfs) {
                for (InterfaceIpAddress intfIp : intf.ipAddressesList()) {
                    if (intfIp.subnetAddress().contains(nextHop)) {
                        egressInterface = intf;
                        directConnectedIpAddress = intfIp.ipAddress();
                    }
                }
            }
            if ((egressInterface != null) && (directConnectedIpAddress != null)) {
                Host host = hostService.getHostsByIp(nextHop).stream().findFirst().orElse(null);
                if (host == null) {
                    sendARPRequest(directConnectedIpAddress, nextHop, egressInterface);
                } else {
                    for (Interface intf : intfs) {
                        for (InterfaceIpAddress intfIp : intf.ipAddressesList()) {
                            if ((hostIpAddress.isIp4() && intfIp.ipAddress().isIp4())
                                    || (hostIpAddress.isIp6() && intfIp.ipAddress().isIp6())) {
                                sendICMPEchoRequest(intfIp.ipAddress(), host.mac(), hostIpAddress, egressInterface);
                            }
                        }
                    }

                }
            }
        }
    }

    @Override
    public JsonNode ping(DeviceId deviceId, IpAddress hostIpAddress) {
        tasks.clear();

        pingInternal(deviceId, hostIpAddress);

        try {
            for (int i = 0; i < 30; i++) {
                Thread.sleep(100);
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

        return pingAllResponse();
    }

    @Override
    public void pingAllRequest() {
        tasks.clear();
        List<DeviceId> masterOfDevices = new ArrayList<DeviceId>();
        List<DeviceId> otherDevices = new ArrayList<DeviceId>();
        deviceService.getAvailableDevices().forEach(device -> {
            if (device.id().toString().startsWith("pof") || device.id().toString().startsWith("device")) {
            	if(Objects.equals(local, mastershipService.getMasterFor(device.id()))) {
            		masterOfDevices.add(device.id());
            	}else {
            		otherDevices.add(device.id());
            	}
            }
        });
               
        for (int i = 0; i < masterOfDevices.size(); i++) {
        	//对自己作为其master的所有节点间互ping
            for (int j = i + 1; j < masterOfDevices.size(); j++) {
                DeviceId srcDeviceId = masterOfDevices.get(i);
                DeviceId dstDeviceId = masterOfDevices.get(j);
                Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(dstDeviceId);
                for (Interface intf : intfs) {
                    for (InterfaceIpAddress intfIp : intf.ipAddressesList()) {
                        pingInternal(srcDeviceId, intfIp.ipAddress());
                    }
                }
            }
            //对自己不是其master的节点ping
            for (int j = 0; j < otherDevices.size(); j++) {
                DeviceId srcDeviceId = masterOfDevices.get(i);
                DeviceId dstDeviceId = otherDevices.get(j);
                Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(dstDeviceId);
                for (Interface intf : intfs) {
                    for (InterfaceIpAddress intfIp : intf.ipAddressesList()) {
                        pingInternal(srcDeviceId, intfIp.ipAddress());
                    }
                }
            }
        }
    }

    @Override
    public JsonNode pingAllResponse() {
        ObjectMapper mapper = new ObjectMapper();
        ArrayNode result = mapper.createArrayNode();
        for (Task task:tasks.keySet()) {
        	//只显示master为自身的device结果
        	if(!Objects.equals(local, mastershipService.getMasterFor(task.getDeviceId()))){
        		DeviceId dstDevice = null;
        		
        			continue;
        		
        	}
            result.add(mapper.createObjectNode()
                    .put("deviceId", task.getDeviceId().toString())
                    .put("src", task.getSrc().toString())
                    .put("dst", task.getDst().toString())
                    .put("state", tasks.get(task)));
        }
        return result;        
    }

    private class InternalPacketProcessor implements PacketProcessor {
        @Override
        public void process(PacketContext packet) {
            DeviceId deviceId = packet.inPacket().receivedFrom().deviceId();
            Ethernet eth = packet.inPacket().parsed();

            if (eth.getEtherType() == Ethernet.TYPE_IPV4) {
                IPv4 ipv4Packet = (IPv4) eth.getPayload();
                if (ipv4Packet.getProtocol() == IPv4.PROTOCOL_ICMP) {
                    ICMP icmpPacket = (ICMP) ipv4Packet.getPayload();
                    if (icmpPacket.getIcmpType() == ICMP.TYPE_ECHO_REPLY) {
                        Task task = new Task(deviceId, IpAddress.valueOf(ipv4Packet.getDestinationAddress()),
                                IpAddress.valueOf(ipv4Packet.getSourceAddress()));
                        tasks.put(task, Boolean.TRUE);
                    }
                }
            } else if (eth.getEtherType() == Ethernet.TYPE_IPV6) {
                IPv6 ipv6Packet = (IPv6) eth.getPayload();

                if (ipv6Packet.getNextHeader() == IPv6.PROTOCOL_ICMP6) {
                    ICMP6 icmp6Packet = (ICMP6) ipv6Packet.getPayload();
                    if (icmp6Packet.getIcmpType() == ICMP6.ECHO_REPLY) {
                        Task task = new Task(deviceId,
                                IpAddress.valueOf(Version.INET6, ipv6Packet.getDestinationAddress()),
                                IpAddress.valueOf(Version.INET6, ipv6Packet.getSourceAddress()));
                        tasks.put(task, Boolean.TRUE);
                    }
                }
            }
        }
    }

    private void sendARPRequest(IpAddress srcIpAddress, IpAddress targetIpAddress, Interface egressInterface) {
        Ethernet pkt = null;
        if (targetIpAddress.isIp4()) {
            pkt = ARP.buildArpRequest(egressInterface.mac().toBytes(), srcIpAddress.toOctets(),
                    targetIpAddress.toOctets(), egressInterface.vlan().toShort());
        } else if (targetIpAddress.isIp6()) {
            byte[] destIp = IPv6.getSolicitNodeAddress(targetIpAddress.toOctets());
            pkt = NeighborSolicitation.buildNdpSolicit(targetIpAddress.getIp6Address(), srcIpAddress.getIp6Address(),
                    Ip6Address.valueOf(destIp), egressInterface.mac(),
                    MacAddress.valueOf(IPv6.getMCastMacAddress(destIp)), egressInterface.vlan());
        }

        if (pkt != null) {
            TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
            builder.setOutput(egressInterface.connectPoint().port());

            packetService.emit(new DefaultOutboundPacket(egressInterface.connectPoint().deviceId(), builder.build(),
                    ByteBuffer.wrap(pkt.serialize())));
        }
    }

    private void sendICMPEchoRequest(IpAddress srcIpAddress, MacAddress nextHop, IpAddress targetIpAddress,
            Interface egressInterface) {
        Ethernet pkt = null;
        if (targetIpAddress.isIp4()) {
            // ICMP ECHO packet
            ICMPEcho icmpEcho = new ICMPEcho();
            icmpEcho.setIdentifier((byte) 0).setSequenceNum((byte) 0);

            // ICMP packet
            ICMP icmp = new ICMP();
            icmp.setIcmpType(ICMP.TYPE_ECHO_REQUEST).setIcmpCode(ICMP.TYPE_ECHO_REQUEST).resetChecksum();

            icmp.setPayload(icmpEcho);

            // IP packet
            IPv4 ipv4 = new IPv4();
            ipv4.setDestinationAddress(targetIpAddress.toString());
            ipv4.setSourceAddress(srcIpAddress.toString());
            ipv4.setTtl((byte) 128);
            ipv4.setProtocol(IPv4.PROTOCOL_ICMP);
            ipv4.setPayload(icmp);

            // Ethernet frame
            pkt = new Ethernet();
            pkt.setSourceMACAddress(egressInterface.mac());
            pkt.setDestinationMACAddress(nextHop);
            pkt.setVlanID(egressInterface.vlan().toShort());
            pkt.setEtherType(Ethernet.TYPE_IPV4);
            pkt.setPayload(ipv4);

        } else if (targetIpAddress.isIp6()) {
            ICMP6 icmpv6Request = new ICMP6();
            icmpv6Request.setIcmpType(ICMP6.ECHO_REQUEST);
            icmpv6Request.setIcmpCode((byte) 0);
            icmpv6Request.setPayload(new Data(new byte[56]));

            IPv6 ipv6Request = new IPv6();
            ipv6Request.setDestinationAddress(targetIpAddress.toOctets());
            ipv6Request.setSourceAddress(srcIpAddress.toOctets());
            ipv6Request.setHopLimit((byte) 128);
            ipv6Request.setNextHeader(IPv6.PROTOCOL_ICMP6);
            ipv6Request.setPayload(icmpv6Request);

            pkt = new Ethernet();
            pkt.setEtherType(Ethernet.TYPE_IPV6);
            pkt.setDestinationMACAddress(nextHop);
            pkt.setSourceMACAddress(egressInterface.mac());
            pkt.setVlanID(egressInterface.vlan().toShort());
            pkt.setPayload(ipv6Request);
        }

        if (pkt != null) {
            TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
            builder.setOutput(egressInterface.connectPoint().port());

            packetService.emit(new DefaultOutboundPacket(egressInterface.connectPoint().deviceId(), builder.build(),
                    ByteBuffer.wrap(pkt.serialize())));
        }
    }

    @Modified
    public void modified(ComponentContext context) {
        String enablePingString = get(context.getProperties(), ENABLE_PING);
        if (!Strings.isNullOrEmpty(enablePingString)) {
            boolean tmp = Boolean.parseBoolean(enablePingString);
            if (enablePing) {
                if (!tmp) {
                    packetService.removeProcessor(processor);
                }
            } else {
                if (tmp) {
                    packetService.addProcessor(processor, PacketProcessor.observer(100));
                }
            }

            enablePing = tmp;
        }
    }

    class Task implements Comparable {
        private DeviceId deviceId;
        private IpAddress src;
        private IpAddress dst;

        public Task(DeviceId deviceId, IpAddress src, IpAddress dst) {
            this.deviceId = deviceId;
            this.src = src;
            this.dst = dst;
        }

        @Override
        public int compareTo(Object o) {
            if(o instanceof Task){
                Task other=(Task)o;
                return this.toString().compareTo(other.toString());
            }
            return -1;
        }

        @Override
        public int hashCode() {
            final int prime = 31;
            int result = 1;
            result = prime * result + getEnclosingInstance().hashCode();
            result = prime * result + ((deviceId == null) ? 0 : deviceId.hashCode());
            result = prime * result + ((dst == null) ? 0 : dst.hashCode());
            result = prime * result + ((src == null) ? 0 : src.hashCode());
            return result;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj)
                return true;
            if (obj == null)
                return false;
            if (getClass() != obj.getClass())
                return false;
            Task other = (Task) obj;
            if (!getEnclosingInstance().equals(other.getEnclosingInstance()))
                return false;
            if (deviceId == null) {
                if (other.deviceId != null)
                    return false;
            } else if (!deviceId.equals(other.deviceId))
                return false;
            if (dst == null) {
                if (other.dst != null)
                    return false;
            } else if (!dst.equals(other.dst))
                return false;
            if (src == null) {
                if (other.src != null)
                    return false;
            } else if (!src.equals(other.src))
                return false;
            return true;
        }

        private DefaultPingService getEnclosingInstance() {
            return DefaultPingService.this;
        }

        public DeviceId getDeviceId() {
            return deviceId;
        }

        public void setDeviceId(DeviceId deviceId) {
            this.deviceId = deviceId;
        }

        public IpAddress getSrc() {
            return src;
        }

        public void setSrc(IpAddress src) {
            this.src = src;
        }

        public IpAddress getDst() {
            return dst;
        }

        public void setDst(IpAddress dst) {
            this.dst = dst;
        }

        @Override
        public String toString() {
            return "Task [deviceId=" + deviceId + ", src=" + src + ", dst=" + dst + "]";
        }



       
        
    }
}







