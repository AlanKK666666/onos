package nnnmc.seanet.multicast.seaep;

import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.utils.CommonUtil;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.socket.SocketListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * <pre>
 *  解析UDP消息的回调监听类
 * <pre/>
 *
 * @author Chenhui Wang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class SeaepSocketListener implements SocketListener {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private SeaepService seaepService; 
    
    public void setSeaepService(SeaepService seaepService) {
        this.seaepService = seaepService;
    }
    
    public SeaepService getSeaepService() {
        return this.seaepService;
    }

    @Override
    public void process(int bindPort, InetAddress address, int port, ByteBuffer buffer) {
        if (bindPort != seaepService.getSrcPort() && seaepService.checkSeaepIp(IpAddress.valueOf(address)) ) {
            log.error("bindPort {} or address {} DONOT match !", bindPort, address);
            return;
        }
        log.debug("[SeaepSocketListener] port {} has msg from IP: {}", bindPort, address);

        while (buffer.remaining() >= 10) {
            try {
                SeaepMsgType type = SeaepMsgType.getSeaepMsgType(buffer.get());
                log.debug("recv seaep response: type is {}", type);
                if (Objects.equals(type, SeaepMsgType.SEAEP_UNDEFINE)) {
                    continue;
                }

                int requestId = 0;
                if (type == SeaepMsgType.SEAEP_GLB_QRY_ACK || type == SeaepMsgType.SEAEP_EHN_QRY_ACK) {
                    requestId = processQryAckPkt(buffer);
                } else if (type == SeaepMsgType.SEAEP_GLB_REG_ACK || type == SeaepMsgType.SEAEP_GLB_UNR_ACK ||
                        type == SeaepMsgType.SEAEP_EHN_REG_ACK || type == SeaepMsgType.SEAEP_EHN_UNR_ACK) {
                    requestId = processRegorUnrAckMsg(buffer);
                }
                afterProcess(requestId);
                log.debug("{} msg buffer remain is {}", requestId, buffer.remaining());
            } catch (Exception e) {
                log.error("[SeaepSocketListener.process][err] e: {}, error at: {}", e, e.getStackTrace()[0]);
                return;
            }
        }
    }

    private void afterProcess(int requestId) {
        SeaepMsgCtx ctx = seaepService.removeSeaepMsgCtx(requestId);
        if (Objects.isNull(ctx)) {
            log.warn("requestId {} not exist.", CommonUtil.toHexString(requestId));
            return;
        }
        SeaepMsg seaepMsg = ctx.getMsg();
        SeaepMsgType seaepMsgType = Objects.isNull(seaepMsg) ? null : seaepMsg.getType();
        Ip6Address na = Objects.isNull(seaepMsg) ? null : seaepMsg.getNa();
        SeaId seaId = Objects.isNull(seaepMsg) ? null : seaepMsg.getSeaId();

        if (!seaepMsg.isQueryMsg()) {
            log.info("{} {} {} {} requestId:{} seaepTask canceled", seaepMsgType, ctx.getDeviceId(), seaId,
                    na, seaepMsg.getRequestIdStr());
        }

        seaepService.processCallback(ctx);
    }

    private int processQryAckPkt(ByteBuffer ackPkt) {
        // byte type = ackPkt.get();
        byte status = ackPkt.get();
        byte queryType = ackPkt.get();
        byte format = ackPkt.get();
        byte more = ackPkt.get();
        int requestId = ackPkt.getInt();
        int timestamp = ackPkt.getInt();
        short ipNum = ackPkt.getShort();

        List<Ip6Address> ips = new ArrayList<>();
        byte[] seaid = new byte[20];
        for (int i = 0; i < ipNum; i++) {
            ackPkt.get(seaid);
            byte[] na = new byte[Ip6Address.BYTE_LENGTH];
            ackPkt.get(na);
            Ip6Address ip = Ip6Address.valueOf(na);
            ips.add(ip);
        }

        if (status == SeaepAckStatus.querySuccess) {
            SeaepMsgCtx seaepMsgCtx = seaepService.getSeaepMsgCtx(requestId);

            if (Objects.isNull(seaepMsgCtx)) {
                log.warn("seaepMsgCtx is null, requestId: {}", CommonUtil.toHexString(requestId));
                return requestId;
            }
            DeviceId deviceId = seaepMsgCtx.getDeviceId();
            SeaepMsg seaepMsg = seaepMsgCtx.getMsg();
            SeaId seaId = Objects.isNull(seaepMsg) ? null : seaepMsg.getSeaId();

            log.info("{} {} Seaid: {} ips:{} requestId:{}", seaepMsg.getType(), deviceId, seaId, ips,
                    seaepMsg.getRequestIdStr());

            seaepService.updateIpsToCache(deviceId, seaId, ips);
            return requestId;
        } else {
            return 0;
        }
    }

    private int processRegorUnrAckMsg(ByteBuffer ackPkt) {
        // byte type = ackPkt.get();
        int requestId = ackPkt.getInt();
        byte status = ackPkt.get();
        int timestamp = ackPkt.getInt();
        if (status == SeaepAckStatus.regOrUnregSuccess || 
            status == SeaepAckStatus.regOrUnregParaErr || 
            status == SeaepAckStatus.unregNoNaMsg) {
            return requestId;
        }
        return 0;
    }

}
