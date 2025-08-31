package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.onlab.packet.Ip6Address;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class UpdateMsgProcessor extends MulticastCtlMsgProcessor {

    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext> whenNull(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        log.info("ignore this {} when null, seaId:{}, deviceId:{}",
                msgContext.getMsg().getMsgType(), msgContext.getMsg().getDstSeaId(), msgContext.getDeviceId());
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenQuerying(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo){
        log.error("state is Querying,no action.");
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenQueried(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo){
        log.error("state is Queried,no action.");
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenIdle(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleInterfaceUpdate(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleInterfaceUpdate(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleInterfaceUpdate(msgContext, seaIdInfo);
    }

    private List<MsgContext> handleInterfaceUpdate(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkParamValid(msgContext, seaIdInfo)) {
            log.error("param invalid.");
            return Collections.emptyList();
        }
        MulticastCtlMsg msg = msgContext.getMsg();
        if (!msg.checkCustomInfo(CustomInfoType.UPDATE_INFO)) {
            log.error("UPDATE_INFO in customInfos invalid, ignore");
            return Collections.emptyList();
        }

        if (!MsgUtil.checkSeqNum(msg)){
            log.error("UPDATE_INFO in customInfos(SEQ) invalid, ignore");
            return Collections.emptyList();
        }

        final Ip6Address[] oriIp = {null};
        final Ip6Address[] newIp = {null};
        msg.getCustomInfo(CustomInfoType.UPDATE_INFO)
                .map(CustomInfo::getValue)
                .ifPresent(bytes -> {
                    ByteBuffer dataBuffer = ByteBuffer.wrap(bytes);
                    byte[] oriIpBytes = new byte[16];
                    byte[] newIpBytes = new byte[16];

                    try {
                        dataBuffer.get(oriIpBytes);
                        dataBuffer.get(newIpBytes);

                        oriIp[0] = Ip6Address.valueOf(oriIpBytes);
                        newIp[0] = Ip6Address.valueOf(newIpBytes);
                    } catch (Exception e) {
                        log.warn("error when get UPDATE_INFO:{}", e.getMessage());
                    }
                });
        if (Objects.isNull(oriIp[0]) || Objects.isNull(newIp[0])) {
            log.error("UPDATE_INFO in customInfos invalid, ignore");
            return Collections.emptyList();
        }
        return multicastService.processIpUpdated(seaIdInfo, newIp[0], oriIp[0]);
    }
}
