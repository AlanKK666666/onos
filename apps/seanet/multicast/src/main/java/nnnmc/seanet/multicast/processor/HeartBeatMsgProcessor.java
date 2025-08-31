package nnnmc.seanet.multicast.processor;


import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.handler.MsgContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;

public class HeartBeatMsgProcessor extends MulticastCtlMsgProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext> whenNull(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return Collections.emptyList();
    }
    
    @Override
    public List<MsgContext> whenIdle(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return processHeartbeat(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return processHeartbeat(msgContext, seaIdInfo);
    }

    private List<MsgContext> processHeartbeat(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkParamValid(msgContext, seaIdInfo)){
            log.error("param is invalid.");
            return Collections.emptyList();
        }

        if (!seaIdInfo.containsDownStream(msgContext.receiveFrom())) {
            log.error("{} {} current dont have this downStream:{}", msgContext.getDeviceId(),
                    msgContext.getMsg().getDstSeaId(), msgContext.receiveFrom());
            return Collections.emptyList();
        }

        multicastService.updateDownStreamTimeout(msgContext.getDeviceId(), seaIdInfo.getSeaId(), msgContext.receiveFrom());
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return processHeartbeat(msgContext, seaIdInfo);
    }

}
