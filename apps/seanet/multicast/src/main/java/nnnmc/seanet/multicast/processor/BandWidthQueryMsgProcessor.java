package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;

public class BandWidthQueryMsgProcessor extends MulticastCtlMsgProcessor {

    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext> whenNull(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleBandWidthQuery(msgContext,seaIdInfo);
    }

    @Override
    public List<MsgContext> whenQuerying(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo){
        return handleBandWidthQuery(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenQueried(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo){
        return handleBandWidthQuery(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenIdle(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleBandWidthQuery(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleBandWidthQuery(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleBandWidthQuery(msgContext, seaIdInfo);
    }

    private List<MsgContext> handleBandWidthQuery(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkParamValid(msgContext)) {
            log.error("param invalid.");
            return Collections.emptyList();
        }
        MulticastCtlMsg msg = msgContext.getMsg();
        if (!msg.checkCustomInfo(CustomInfoType.BANDWIDTH)) {
            log.error("BANDWIDTH in customInfos invalid, ignore");
            return Collections.emptyList();
        }

        log.debug("{},receive BandWidthQuery from {}", msgContext.getDeviceId(), msgContext.receiveFrom().getIpValue());
        multicastService.sendBandWidthQueryAck(msgContext.getDeviceId(), msgContext.receiveFrom().getIpValue());

        return Collections.emptyList();
    }
}
