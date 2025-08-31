package nnnmc.seanet.controller.iproute.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import nnnmc.seanet.controller.iproute.bean.PingState;
import nnnmc.seanet.controller.iproute.bean.PingTask;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.constants.TableDefConstants;
import nnnmc.seanet.controller.iproute.service.PingService;
import nnnmc.seanet.controller.iproute.service.RibService;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.tuple.Pair;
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
import org.onlab.packet.ndp.NeighborSolicitation;
import org.onosproject.cluster.NodeId;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMovePacketOffset;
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
import org.onosproject.net.packet.PacketService;
import org.onosproject.pof.InstructionTreatment;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author puhaiyang
 * @since 2023/11/9 17:13
 * DefaultPingService
 */
@Service
@Component(immediate = true, service = PingService.class)
public class PingServiceImpl implements PingService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private final Map<PingTask, PingState> tasks = new ConcurrentHashMap<>();

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;

    private final AtomicInteger seqNumGenerator = new AtomicInteger(0);

    public void pingInternal(DeviceId deviceId, IpAddress hostIpAddress, boolean directForward) {
        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
        if (CollectionUtils.isEmpty(intfs)) {
            log.warn("cant get interfaces,deviceId={}", deviceId.toString());
            return;
        }
        //gen task
        Map<PingTask, PingState> pingTasks = genMatchedTasks(deviceId, hostIpAddress, intfs);
        if (MapUtils.isEmpty(pingTasks)) {
            log.warn("cant match interface,deviceId={},hostIp={}", deviceId.toString(), hostIpAddress);
            return;
        } else {
            //gen pingTask success
            tasks.putAll(pingTasks);
        }
        //get rib
        Optional<RibEntry> ribEntry = ribService.longestPrefixMatch(deviceId, hostIpAddress);
        if (ribEntry.isPresent()) {
            IpAddress nextHop = ribEntry.get().nextHop();
            if (nextHop == null) {
                log.info("use direct routing,deviceId={},nextHop={}", deviceId, hostIpAddress);
                //nextHop为空，为直连路由；直连路由时下一跳取ping的主机
                nextHop = hostIpAddress;
            }
            Pair<Interface, IpAddress> egressPair = findEgress(intfs, nextHop);
            if ((egressPair.getLeft() != null) && (egressPair.getRight() != null)) {
                //出口信息匹配成功
                Host host = hostService.getHostsByIp(nextHop).stream().findFirst().orElse(null);
                if (host == null) {
                    log.warn("host not found,send arp/ndp,deviceId={},pingHost={},nextHop={}", deviceId, hostIpAddress, nextHop);
                    sendARPRequest(egressPair.getRight(), nextHop, egressPair.getLeft());
                } else {
                    //send icmpPacket
                    sendIcmpPacket(deviceId, hostIpAddress, intfs, egressPair, host, directForward);
                }
            } else {
                log.warn("cant get egressInterface,deviceId={},pingHost={},nextHop={}", deviceId, hostIpAddress, nextHop);
            }
        } else {
            Device device = deviceService.getDevice(deviceId);
            if (device != null && device.nodeType() == Device.NodeType.LITTLE_NODE) {
                //send icmpPacket
                sendPppoeIcmpPacket(deviceId, hostIpAddress, intfs);
            } else {
                log.warn("get rib list fail,deviceId={} hostIpAddress={}", deviceId, hostIpAddress);
            }
        }
    }

    private void sendPppoeIcmpPacket(DeviceId deviceId, IpAddress hostIpAddress, Set<Interface> intfs) {
        Optional<Interface> firstIntfOptional = intfs.stream().findFirst();
        if (firstIntfOptional.isEmpty()) {
            log.warn("ping dst:{} fail,empty interface", hostIpAddress);
            return;
        }
        Interface firstIntf = firstIntfOptional.get();
        for (Interface intf : intfs) {
            for (InterfaceIpAddress intfIp : intf.ipAddressesList()) {
                if (hostIpAddress.version().equals(intfIp.ipAddress().version())) {
                    //小节点始终从第1个口发出去，一般为0口
                    sendICMPEchoRequest(deviceId, intfIp.ipAddress(), MacAddress.ZERO, hostIpAddress, firstIntf, true);
                }
            }
        }
    }

    private void sendIcmpPacket(DeviceId deviceId, IpAddress hostIpAddress, Set<Interface> intfs, Pair<Interface, IpAddress> egressPair, Host host, boolean directForward) {
        for (Interface intf : intfs) {
            for (InterfaceIpAddress intfIp : intf.ipAddressesList()) {
                if (hostIpAddress.version().equals(intfIp.ipAddress().version())) {
                    //XXX 为避免vlan子接口时总是使用第一个子接口导致vlan匹配不上,egressPair.getLeft()应该传入intf?
                    sendICMPEchoRequest(deviceId, intfIp.ipAddress(), host.mac(), hostIpAddress, egressPair.getLeft(), directForward);
                }
            }
        }
    }

    private Pair<Interface, IpAddress> findEgress(Set<Interface> intfs, IpAddress nextHop) {
        Interface egressInterface = null;
        IpAddress directConnectedIpAddress = null;
        int maxPrefixLength = 0;
        for (Interface intf : intfs) {
            for (InterfaceIpAddress intfIp : intf.ipAddressesList()) {
                // 最长子网匹配
                if (intfIp.subnetAddress().contains(nextHop) && intfIp.subnetAddress().prefixLength() > maxPrefixLength) {
                    maxPrefixLength = intfIp.subnetAddress().prefixLength();
                    //得到匹配的出口信息
                    egressInterface = intf;
                    directConnectedIpAddress = intfIp.ipAddress();
                }
            }
        }
        return Pair.of(egressInterface, directConnectedIpAddress);
    }

    /**
     * 根据设备的接口和ping的host生成task
     *
     * @param deviceId      deviceId
     * @param hostIpAddress dst ip
     * @param intfs         interfaces
     */
    private Map<PingTask, PingState> genMatchedTasks(DeviceId deviceId, IpAddress hostIpAddress, Set<Interface> intfs) {
        Map<PingTask, PingState> genTasks = new TreeMap<>();
        for (Interface intf : intfs) {
            for (InterfaceIpAddress intfIp : intf.ipAddressesList()) {
                if (hostIpAddress.version().equals(intfIp.ipAddress().version())) {
                    PingTask task = new PingTask(deviceId, intfIp.ipAddress(), hostIpAddress);
                    //set seq num
                    task.setSeqNum(genIcmpSeq());
                    genTasks.put(task, PingState.INIT);
                }
            }
        }
        return genTasks;
    }

    private short genIcmpSeq() {
        int seq = seqNumGenerator.getAndIncrement();
        if (seq > 1000) {
            seq = 0;
            seqNumGenerator.set(seq);
        }
        return Integer.valueOf(seq).shortValue();
    }

    private void sendICMPEchoRequest(DeviceId deviceId, IpAddress srcIpAddress, MacAddress nextHop, IpAddress targetIpAddress,
                                     Interface egressInterface, boolean directForward) {
        PingTask pingTask = getPingTask(deviceId, srcIpAddress, targetIpAddress);
        short seqNum = (short) 0xffff;
        if (pingTask != null) {
            seqNum = pingTask.getSeqNum();
        }

        Ethernet pkt = null;
        // ICMP ECHO packet
        ICMPEcho icmpEcho = new ICMPEcho();
        // 统一填写为0xffff
        icmpEcho.setIdentifier((short) 0xffff);
        icmpEcho.setSequenceNum(seqNum);

        if (targetIpAddress.isIp4()) {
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
            if (nextHop.equals(MacAddress.ZERO)) {
                //no vlan
            } else {
                pkt.setVlanID(egressInterface.vlan().toShort());
            }
            pkt.setEtherType(Ethernet.TYPE_IPV4);
            pkt.setPayload(ipv4);

        } else if (targetIpAddress.isIp6()) {
            ICMP6 icmpv6Request = new ICMP6();
            icmpv6Request.setIcmpType(ICMP6.ECHO_REQUEST);
            icmpv6Request.setIcmpCode((byte) 0);

            //set icmpEcho
            ByteBuffer byteBuffer = ByteBuffer.wrap(new byte[56]);
            byteBuffer.put(icmpEcho.serialize());
            icmpv6Request.setPayload(new Data(byteBuffer.array()));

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
            if (nextHop.equals(MacAddress.ZERO)) {
                //no vlan
            } else {
                pkt.setVlanID(egressInterface.vlan().toShort());
            }
            pkt.setPayload(ipv6Request);
        }

        if (pkt != null) {
            emitPacket(egressInterface, pkt, directForward);
            if (pingTask != null) {
                updateTaskState(pingTask, PingState.REQ_OUT);
            }
        }
    }

    private void emitPacket(Interface egressInterface, Ethernet pkt, boolean directForward) {
        DeviceId deviceId = egressInterface.connectPoint().deviceId();
        TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
        if (directForward) {
            // direct forward,skip pipeline
            builder.setOutput(egressInterface.connectPoint().port());
        } else {
            // using pipeline,form host table
            InstructionTreatment treatment = new InstructionTreatment();
            int gotoTable = pkt.getEtherType() == Ethernet.TYPE_IPV6 ? TableDefConstants.IPV6_FIB_HOST_TABLE_ID_VALUE : TableDefConstants.IPV4_FIB_HOST_TABLE_ID_VALUE;
            // 指定偏移，否则可能会导致一直走port0
            int ethOffset = pkt.getVlanID() == Ethernet.VLAN_UNTAGGED ? Ethernet.ETHERNET_HEADER_LENGTH : Ethernet.ETHERNET_HEADER_LENGTH + Ethernet.VLAN_HEADER_LENGTH;
            treatment.addInstruction(new OFInstructionMovePacketOffset(0, ethOffset));
            treatment.addInstruction(new OFInstructionGotoTable(gotoTable));
            builder.extension(treatment, deviceId);
        }
        packetService.emit(new DefaultOutboundPacket(deviceId, builder.build(),
                ByteBuffer.wrap(pkt.serialize())));
    }

//    /**
//     * 从task中获取seq
//     *
//     * @param deviceId        deviceId
//     * @param srcIpAddress    srcIpAddress
//     * @param targetIpAddress targetIpAddress
//     * @return seq
//     */
//    private short getSeqNumFromTask(DeviceId deviceId, IpAddress srcIpAddress, IpAddress targetIpAddress) {
//        //发送时找到对应的task，以取出seq
//        PingTask pingTask = getPingTask(deviceId, srcIpAddress, targetIpAddress);
//        if (pingTask != null) {
//            return pingTask.getSeqNum();
//        } else {
//            return (short) 0xffff;
//        }
//    }


    private PingTask getPingTask(DeviceId deviceId, IpAddress srcIpAddress, IpAddress targetIpAddress) {
        //找到对应的task
        return getPingTask(PingTask.valueOf(deviceId, srcIpAddress, targetIpAddress));
    }

    private PingTask getPingTask(PingTask pingTask) {
        for (PingTask task : tasks.keySet()) {
            if (task.packetEquals(pingTask)) {
                return task;
            }
        }
        return null;
    }


    private void sendARPRequest(IpAddress srcIpAddress, IpAddress targetIpAddress, Interface egressInterface) {
        Ethernet pkt = null;
        if (targetIpAddress.isIp4()) {
            // ipv4 send arp
            pkt = ARP.buildArpRequest(egressInterface.mac().toBytes(), srcIpAddress.toOctets(),
                    targetIpAddress.toOctets(), egressInterface.vlan().toShort());
        } else if (targetIpAddress.isIp6()) {
            // ipv6 icmpv6
            byte[] destIp = IPv6.getSolicitNodeAddress(targetIpAddress.toOctets());
            pkt = NeighborSolicitation.buildNdpSolicit(targetIpAddress.getIp6Address(), srcIpAddress.getIp6Address(),
                    Ip6Address.valueOf(destIp), egressInterface.mac(),
                    MacAddress.valueOf(IPv6.getMCastMacAddress(destIp)), egressInterface.vlan());
        }

        if (pkt != null) {
            // ns/arp direct forward,don`t pipeline
            emitPacket(egressInterface, pkt, true);
        }
    }


    @Override
    public JsonNode ping(DeviceId deviceId, IpAddress hostIpAddress) {
        return ping(deviceId, hostIpAddress, false);
    }

    @Override
    public JsonNode ping(DeviceId deviceId, IpAddress hostIpAddress, boolean directForward) {
        tasks.clear();

        pingInternal(deviceId, hostIpAddress, directForward);

        try {
            for (int i = 0; i < 30; i++) {
                Thread.sleep(100);
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

        return pingAllResponse(PingTask.valueOf(deviceId, null, hostIpAddress));
    }

    @Override
    public void pingAllRequest(boolean directForward) {
        tasks.clear();
        List<DeviceId> masterOfDevices = new ArrayList<DeviceId>();
        List<DeviceId> otherDevices = new ArrayList<DeviceId>();
        deviceService.getAvailableDevices().forEach(device -> {
            if (mastershipService.isLocalMaster(device.id())) {
                masterOfDevices.add(device.id());
            } else {
                otherDevices.add(device.id());
            }
        });

        for (int i = 0; i < masterOfDevices.size(); i++) {
            //对自己作为其master的所有节点间互ping
            for (int j = 0; j < masterOfDevices.size(); j++) {
                if (i == j) {
                    //same device,skip
                    continue;
                }
                DeviceId srcDeviceId = masterOfDevices.get(i);
                DeviceId dstDeviceId = masterOfDevices.get(j);
                Set<Interface> dstIntfs = interfaceService.getInterfacesByDeviceId(dstDeviceId);
                for (Interface dstIntf : dstIntfs) {
                    for (InterfaceIpAddress dstIp : dstIntf.ipAddressesList()) {
                        pingInternal(srcDeviceId, dstIp.ipAddress(), directForward);
                    }
                }
            }
            //对自己不是其master的节点ping
            for (DeviceId otherDevice : otherDevices) {
                DeviceId srcDeviceId = masterOfDevices.get(i);
                Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(otherDevice);
                for (Interface intf : intfs) {
                    for (InterfaceIpAddress intfIp : intf.ipAddressesList()) {
                        pingInternal(srcDeviceId, intfIp.ipAddress(), directForward);
                    }
                }
            }
        }
    }

    @Override
    public JsonNode pingAllResponse(PingTask filterPingTask) {
        ObjectMapper mapper = new ObjectMapper();
        ArrayNode result = mapper.createArrayNode();
        Set<PingTask> resultSet = new TreeSet<>(tasks.keySet());
        for (PingTask task : resultSet) {
            if (filterPingTask != null) {
                if (!task.deviceDstIpMatch(filterPingTask)) {
                    //非过滤的task,不返回
                    continue;
                }
            }
            //只显示master为自身的device结果
            NodeId deviceMasterNode = mastershipService.getMasterFor(task.getDeviceId());
            if (!mastershipService.isLocalMaster(task.getDeviceId())) {
                log.info("device not belong this node,ignore.deviceId={} masterNode={}", task.getDeviceId(), deviceMasterNode);
                continue;
            }
            result.add(mapper.createObjectNode()
                    .put("deviceId", task.getDeviceId().toString())
                    .put("src", task.getSrc().toString())
                    .put("dst", task.getDst().toString())
                    .put("state", tasks.get(task).getState())
                    .put("seq", task.getSeqNum()));
        }
        return result;
    }

    @Override
    public JsonNode pingAllResponse() {
        return pingAllResponse(null);
    }

    @Override
    public void updateTaskState(PingTask pingTask, PingState state) {
        PingTask task = getPingTask(pingTask);
        if (task == null) {
            log.debug("not contains task,ignore.task={}", pingTask);
            return;
        }

        if (tasks.containsKey(task)) {
            tasks.put(task, state);
        } else {
            log.debug("not contains task,ignore.task={}", pingTask);
        }
    }

    @Override
    public boolean pingWithReachableProbe(DeviceId deviceId, IpAddress dstIpAddr) {
        //TODO impl this
        pingInternal(deviceId, dstIpAddr, false);
        try {
            Thread.sleep(3000);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

        return false;
    }
}
