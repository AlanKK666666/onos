package nnnmc.seanet.idp.pkt;

import nnnmc.seanet.idp.api.IdpFlowService;
import nnnmc.seanet.idp.cache.IdpResolveCacheRefreshTask;
import nnnmc.seanet.idp.cache.IdpResolveResultObject;
import nnnmc.seanet.idp.consts.PropertyConst;
import org.onlab.packet.IpAddress;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMovePacketOffset;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.packet.*;
import org.onosproject.pof.InstructionTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BiConsumer;

import static nnnmc.seanet.idp.pkt.IdpPacketProcessor.getIpV6OffSet;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpPktOut implements BiConsumer<String, Set<IpAddress>> {
    private static final Logger log = LoggerFactory.getLogger(IdpPktOut.class);

    private final PacketService packetService;
    private final IdpFlowService idpFlowService;

    public IdpPktOut(
            PacketService packetService,
            IdpFlowService idpFlowService
    ){
        this.packetService = packetService;
        this.idpFlowService = idpFlowService;
    }

    @Override
    public void accept(String seaId, Set<IpAddress> ipAddressSet) {
        log.info("table 25 run pkt out seaId:{} IP:{} ", seaId, ipAddressSet);
        if (0 == ipAddressSet.size()){
            log.error("resolve callback seaId:{} but get ip empty.", seaId);
            return;
        }
        IpAddress ipAddress = ipAddressSet.stream().findFirst().get();
        log.info("resolve callback seaId:{}  ip:{}.", seaId, ipAddress);
        IdpResolveResultObject obj = IdpResolveCacheRefreshTask.getOrSet(seaId, ipAddress);
        // 获取当前需要pkt_out的所有数据
        ConcurrentLinkedQueue<PacketContext> lists =  IdpPacketProcessor.getOrSetPaket(seaId,null);
        if (lists!=null){
            // 为了保持同步所以直接刷新所有
            idpFlowService.flushFlow(seaId,obj);
            while (!lists.isEmpty()){
                PacketContext packetContext = lists.poll();
                if (packetContext!=null){
                    pktOut(this.packetService,packetContext);
                }else {
                    break;
                }
            }
        }
    }

    public static void pktOut(PacketService packetService, PacketContext context){
        log.debug("table 35 pkt out ips:{}", context);
        InboundPacket pkt = context.inPacket();
        DeviceId deviceId = pkt.receivedFrom().deviceId();
        int offset = getIpV6OffSet(pkt);
        log.debug("table 25 pktOut offset :{}", offset+48);
        TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
        InstructionTreatment treatment = new InstructionTreatment();
        treatment.addInstruction(
                new OFInstructionMovePacketOffset(0,offset+48)
        );
        treatment.addInstruction(
                new OFInstructionGotoTable(PropertyConst.SEA_ID_TABLE_ID)
        );
        builder.extension(treatment, deviceId);
        OutboundPacket outPacket = new DefaultOutboundPacket(
                deviceId,
                builder.build(),
                ByteBuffer.wrap(pkt.parsed().serialize()));
        packetService.emit(outPacket);
    }
}
