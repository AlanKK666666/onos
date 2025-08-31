package nnnmc.seanet.controller.iproute.processor.table;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import nnnmc.seanet.controller.iproute.bean.AppAlarmType;
import nnnmc.seanet.controller.iproute.bean.DeviceAddrFlood;
import nnnmc.seanet.controller.iproute.constants.TableDefConstants;
import nnnmc.seanet.controller.iproute.processor.IAppPacketProcessor;
import nnnmc.seanet.controller.iproute.processor.PktInPacketContext;
import nnnmc.seanet.controller.iproute.service.SystemService;
import nnnmc.seanet.controller.iproute.task.StartMonitoringIpTimerTask;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.task.TaskExecuteService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * @author puhaiyang
 * @since 2023/11/13 21:35
 * IcmpPacketProcessor
 */
@Component(service = IAppPacketProcessor.class, immediate = true)
public class LpmAppPacketProcessor implements IAppPacketProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected TaskExecuteService taskExecuteService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;
    /**
     * 存储最近已发送的arpNdp地址
     */
    private Cache<DeviceAddrFlood, Boolean> arpNdpFloodCache;

    @Activate
    public void activate(ComponentContext context) {
        //30秒同一个arp/ndp只允许发一次
        arpNdpFloodCache = Caffeine.newBuilder()
                .maximumSize(1_000)
                .expireAfterWrite(Duration.ofSeconds(30))
                .build();
    }


    @Deactivate
    public void deactivate(ComponentContext context) {
        arpNdpFloodCache.cleanUp();
    }

    @Override
    public boolean canProcess(PktInPacketContext context) {
        InboundPacket inPacket = context.inPacket();

        if (inPacket.table().isPresent()) {
            TableId tableId = inPacket.table().get();
            if (tableId instanceof IndexTableId) {
                IndexTableId indexTableId = (IndexTableId) tableId;
                //set tableId
                context.setTableId(indexTableId.id());
                return indexTableId.id() == TableDefConstants.IPV4_FIB_SUBNET_TABLE_ID_VALUE ||
                        indexTableId.id() == TableDefConstants.IPV6_FIB_SUBNET_TABLE_ID_VALUE ||
                        indexTableId.id() == TableDefConstants.IPV4_FIB_ARP_TABLE_ID_VALUE ||
                        indexTableId.id() == TableDefConstants.IPV6_FIB_ARP_TABLE_ID_VALUE;
            }
        }
        return false;
    }

    @Override
    public void doProcess(PktInPacketContext context) {
        DeviceId deviceId = context.inPacket().receivedFrom().deviceId();
        Ethernet eth = context.inPacket().parsed();

        //提取出包中的dstIp
        IpAddress dstIpAddress;
        if (eth.getEtherType() == Ethernet.TYPE_IPV4) {
            IPv4 ipv4Packet = (IPv4) eth.getPayload();
            dstIpAddress = IpAddress.valueOf(ipv4Packet.getDestinationAddress());
        } else if (eth.getEtherType() == Ethernet.TYPE_IPV6) {
            IPv6 ipv6Packet = (IPv6) eth.getPayload();
            dstIpAddress = IpAddress.valueOf(IpAddress.Version.INET6, ipv6Packet.getDestinationAddress());
        } else {
            dstIpAddress = null;
            log.warn("unknown eth type={} deviceId={}", eth.getEtherType(), deviceId);
        }

        DeviceAddrFlood deviceAddrFlood = DeviceAddrFlood.valueOf(deviceId, dstIpAddress);
        if (Boolean.TRUE.equals(arpNdpFloodCache.getIfPresent(deviceAddrFlood))) {
            //重复请求，不处理
            log.debug("duplicate deviceAddrFlood,info={}", deviceAddrFlood);
        } else {
            //未处理过，添加到缓存中
            arpNdpFloodCache.put(deviceAddrFlood, true);
            arpNdpFlood(deviceAddrFlood.getDeviceId(), deviceAddrFlood.getTargetIp());
            sendAlarmIfNeed(context, deviceId, dstIpAddress);
        }
    }

    private void sendAlarmIfNeed(PktInPacketContext context, DeviceId deviceId, IpAddress dstIpAddress) {
        if (fromNeighborTable(context)) {
            // send alarm
            String alarmContent = "hostUnreachable,deviceId=[" + deviceId.toString() + "],dstIp=[" + dstIpAddress + "]";
            systemService.sendAlarm(AppAlarmType.HOST_UNREACHABLE, alarmContent);
        }
    }

    private boolean fromNeighborTable(PktInPacketContext context) {
        if (context == null || context.getTableId() == null) {
            return false;
        }
        return context.getTableId() == TableDefConstants.IPV4_FIB_ARP_TABLE_ID_VALUE ||
                context.getTableId() == TableDefConstants.IPV6_FIB_ARP_TABLE_ID_VALUE;
    }


    /**
     * arp/ndp flood
     *
     * @param deviceId  deviceId
     * @param ipAddress ipAddress
     */
    private void arpNdpFlood(DeviceId deviceId, IpAddress ipAddress) {
        log.info("send arp,dstIp={},deviceId={}", ipAddress, deviceId);
        taskExecuteService.schedule(() -> {
            //向某设备发送arp/ndp包
            if (CollectionUtils.isNotEmpty(interfaceService.getMatchingInterfaces(ipAddress))) {
                //dstIp处于同一子网才发用
                new StartMonitoringIpTimerTask(interfaceService, packetService).new Task(deviceId, ipAddress).run();
            } else {
                log.debug("do nothing,dstIp={},deviceId={}", ipAddress, deviceId);
            }
        });
    }

}
