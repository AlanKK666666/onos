package nnnmc.seanet.controller.iproute.processor;

import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.iproute.service.MonitorService;
import nnnmc.seanet.controller.iproute.service.PingService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.onlab.packet.Ethernet;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

/**
 * @author puhaiyang
 * @since 2023/11/13 23:06
 * DefaultPacketProcessorManager
 */
@Component(immediate = true)
public class PacketProcessorManager implements PacketProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RouteService routeService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PingService pingService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MonitorService monitorService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MULTIPLE)
    protected List<IAppPacketProcessor> packetProcessors;

    @Activate
    public void activate(ComponentContext context) {
        packetService.addProcessor(this, PacketProcessor.director(150));

        StringBuilder sb = new StringBuilder();
        for (IAppPacketProcessor packetProcessor : packetProcessors) {
            sb.append(packetProcessor.getClass().getName());
            sb.append(" ");
        }
        log.info("activate packetProcessorList size={},classList={}", packetProcessors.size(), sb);
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        packetService.removeProcessor(this);
    }

    @Override
    public void process(PacketContext context) {
        PktInPacketContext pktInPacketContext = PktInPacketContext.from(context);
        if (pktInPacketContext.isHandled()) {
            log.trace("pkt isHandled,tid={}", pktInPacketContext.getTableId());
            return;
        }
        DeviceId deviceId = pktInPacketContext.inPacket().receivedFrom().deviceId();
        InboundPacket inPacket = pktInPacketContext.inPacket();
        Ethernet eth = pktInPacketContext.inPacket().parsed();
        //入口接口,可能为null，各子处理器自行判断
        Interface ingressInterface = getIngressInterface(deviceId, inPacket, eth);
        pktInPacketContext.setIngressInterface(ingressInterface);
        //遍历处理器进行处理
        packetProcessors.forEach(processor -> processor.process(pktInPacketContext));
    }

    /**
     * 获取出入口接口
     *
     * @param deviceId deviceId
     * @param inPacket 入包
     * @param eth      入eth
     * @return ingress interface
     */
    private Interface getIngressInterface(DeviceId deviceId, InboundPacket inPacket, Ethernet eth) {
        Interface ingressInterface = interfaceService.getInterfacesByPort(inPacket.receivedFrom()).stream()
                .filter(intf -> (intf.connectPoint().deviceId().equals(deviceId) && (intf.vlan().id() == eth.getVlanID())))
                .findFirst().orElse(null);
        // 兼容小节点有vlan的情况
        ingressInterface = Optional.ofNullable(ingressInterface).orElseGet(() -> {
            Device device = deviceService.getDevice(deviceId);
            if (DeviceUtil.isLittleNode(device)) {
                //小节点时，不判断vlan
                return interfaceService.getInterfacesByPort(inPacket.receivedFrom()).stream()
                        .filter(intf -> (intf.connectPoint().deviceId().equals(deviceId)))
                        .findFirst().orElse(null);
            } else {
                return null;
            }
        });
        return ingressInterface;
    }

}
