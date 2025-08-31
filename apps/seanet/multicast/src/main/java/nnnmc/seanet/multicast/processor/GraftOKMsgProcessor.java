package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.handler.MsgContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class GraftOKMsgProcessor extends GraftMsgProcessor {

    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkParamValid(msgContext, seaIdInfo)){
            log.error("param is invalid.");
            return Collections.emptyList();
        }

        //check custominfo
        if(!checkCustomInfo(msgContext)) {
            return Collections.emptyList();
        }

        //check msg's joinSrcIp is localIp
        if (!checkJoinSrcIp(msgContext, seaIdInfo)) {
            return Collections.emptyList();
        }

        //check downstream is null
        Map<MulticastNode, MulticastDownStream> downStreamInfos = seaIdInfo.getDownStreamInfos();
        if (Objects.isNull(downStreamInfos) || downStreamInfos.size() == 0) {
            log.warn("{} {} current seaId dont have any downStream, delete seaid", msgContext.getDeviceId(), seaIdInfo.getSeaId());
            multicastService.removeSeaIdInfo(msgContext.getDeviceId(), seaIdInfo.getSeaId());
            return Collections.emptyList();
        }

        //update state
        multicastService.updateMulticastState(msgContext.getDeviceId(), seaIdInfo.getSeaId(), MulticastState.SUCCESSFUL, MulticastState.SEND_JOIN);

        return handleGraftOK(msgContext, seaIdInfo);
    }


}
