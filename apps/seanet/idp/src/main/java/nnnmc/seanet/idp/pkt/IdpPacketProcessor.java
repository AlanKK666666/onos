package nnnmc.seanet.idp.pkt;

import nnnmc.seanet.idp.api.IdpConfigService;
import nnnmc.seanet.idp.api.IdpFlowService;
import nnnmc.seanet.idp.cache.IdpResolveCacheRefreshTask;
import nnnmc.seanet.idp.cache.IdpResolveResultObject;
import nnnmc.seanet.idp.consts.PropertyConst;
import nnnmc.seanet.idp.resolve.IdpResolveContext;
import nnnmc.seanet.idp.resolve.IdpResolveListener;
import nnnmc.seanet.idp.resolve.IdpResolveQuery;
import nnnmc.seanet.idp.utils.ByteUtil;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.packet.*;
import org.onosproject.net.socket.SocketService;

import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;

import static nnnmc.seanet.idp.utils.ByteUtil.bytesToHexString;


/**
 *
 *
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpPacketProcessor implements PacketProcessor {

    private  static final Logger log = LoggerFactory.getLogger(IdpPacketProcessor.class);

    /**
     * 缓存pktIn的包
     */
    public static final Map<String, ConcurrentLinkedQueue<PacketContext>> PKT_CACHE = new ConcurrentHashMap<>();
    private final PacketService packetService;
    private final TaskExecuteService taskExecuteService;
    private final IdpConfigService idpConfigServer;
    private final SocketService socketService;
    private final ApplicationAlarmService applicationAlarmService;
    private final IdpFlowService idpFlowService;


    public IdpPacketProcessor(
            ApplicationAlarmService applicationAlarmService,
            IdpConfigService idpConfigService,
            SocketService socketService,
            PacketService packetService,
            TaskExecuteService taskExecuteService,
            IdpFlowService idpFlowService
    ){

        this.applicationAlarmService =applicationAlarmService;
        this.idpConfigServer =idpConfigService;
        this.socketService =socketService;
        this.packetService =packetService;
        this.taskExecuteService =taskExecuteService;
        this.idpFlowService =idpFlowService;
    }
    public static int getIpV6OffSet(InboundPacket pkt){
        // 不带vlan
        int offset = 14;
        Ethernet ether = pkt.parsed();
        if (ether.getVlanID() != Ethernet.VLAN_UNTAGGED){
            offset = 18;
            byte[] pppoeType = new byte[2];
            byte[] data = ether.serialize();
            System.arraycopy(data,16,pppoeType,0,2);
            if (ByteUtil.hBytes2Short(pppoeType) == (short) 0x8863 || ByteUtil.hBytes2Short(pppoeType) == (short) 0x8864){
                offset = 18+8;
            }
        }else {
            // pppoe
            if (ether.getEtherType() == Ethernet.TYPE_PPPOED){
                offset = 22;
            }
        }
        log.debug("table 25 pktIn ethType:{} offset:{}", ether.getEtherType(), offset);
        return offset;
    }
    public static synchronized ConcurrentLinkedQueue<PacketContext> getOrSetPaket(String seaId, PacketContext context){
        // 获取包
        if (context == null){
            return PKT_CACHE.get(seaId);
        }
        if (PKT_CACHE.get(seaId) == null){
            ConcurrentLinkedQueue<PacketContext> pktQueue = new ConcurrentLinkedQueue<>();
            pktQueue.add(context);
            PKT_CACHE.put(seaId, pktQueue);
        }else {
            PKT_CACHE.get(seaId).add(context);
        }
        return  null;
    }
    private String getSeaId(PacketContext context){
        return bytesToHexString(getSeaIdBytes(context));
    }
    private byte[] getSeaIdBytes(PacketContext context){
        InboundPacket pkt = context.inPacket();
        Ethernet ether = pkt.parsed();
        int offset = getIpV6OffSet(pkt);
        // ipv6 header 40 + idp 8
        offset +=48;
        byte[] seaId = new byte[20];
        try {
            System.arraycopy(ether.serialize(),offset,seaId,0,20);
        }catch (Exception e){
            log.error("get seaId by ether:{}  err:{}", ether.serialize(), e);
            return new byte[]{};
        }
        return seaId;
    }

    @Override
    public void process(PacketContext context) {
        if (context.inPacket().table().isPresent()){
            TableId tableId =  context.inPacket().table().get();
            if (!PropertyConst.SEA_ID_TABLE_ID.equals(((IndexTableId)tableId).id())){
                return;
            }else {
                log.info("receive pktIn table id:{} pkt:{}", ((IndexTableId)tableId).id(), context.inPacket().parsed().hashCode());
            }
        }else {
            log.warn("receive pktIn but not get get table id.");
        }
        // 判断是否有缓存
        String seaId = getSeaId(context);
        if ("".equals(seaId)){
            log.error("get seaId err.");
            return;
        }
        log.info("pktIn seaId:{}", seaId);
        IdpResolveResultObject obj = IdpResolveCacheRefreshTask.getOrSet(seaId, null);
        if (obj == null){
            log.info("pktIn seaId:{} not match ip",seaId);
            // 请求查询
            // 放入内存
            getOrSetPaket(seaId,context);
            // 检查是否已经有在运行的任务了避免重复查询
            Set<String> seaIds = IdpResolveListener.QUERY_TASK.values().stream().map(IdpResolveContext::getSeaId).collect(Collectors.toSet());
            if (!seaIds.contains(seaId)){
                taskExecuteService.schedule(
                        new IdpResolveQuery(
                                applicationAlarmService,
                                taskExecuteService,
                                socketService,
                                idpConfigServer,
                                new IdpResolveContext(
                                        seaId,
                                        new IdpPktOut(packetService, idpFlowService)
                                )
                        ));
            }else {
                log.info("seaId:{} in query cache.", seaId);
            }
        }else{
            log.info("table 25 seaId:{} match cache ip:{} pktOut", seaId,obj);
            // 如果同步下发的话30表的index可能会爆炸
            idpFlowService.flushFlow(seaId,obj);
            IdpPktOut.pktOut(packetService, context);
        }
    }
}
