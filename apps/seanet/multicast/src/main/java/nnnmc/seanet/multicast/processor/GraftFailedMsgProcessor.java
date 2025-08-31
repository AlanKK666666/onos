package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class GraftFailedMsgProcessor extends GraftMsgProcessor {

    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext>  whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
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
            log.warn("{} {} current seaId dont have any downStream, delete seaid", seaIdInfo.getDeviceId(), seaIdInfo.getSeaId());
            multicastService.removeSeaIdInfo(msgContext.getDeviceId(), seaIdInfo.getSeaId());
            return Collections.emptyList();
        }

        if (needRunTask(msgContext, seaIdInfo)) {
            multicastService.consumeWhenNotGraftOk(msgContext);
            return Collections.emptyList();
        }

        return handleGraftFailed(msgContext, seaIdInfo);
    }

    private boolean needRunTask(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        boolean littleNode = multicastService.isLittleNode(seaIdInfo.getDeviceId());
        boolean haveGateway = MsgUtil.hasGatewayDownstream(seaIdInfo);

        // 小节点收过REQUEST
        if (littleNode && haveGateway) {
            // 判断是否有重选节点的任务。避免先收join，再收request的情况
            return multicastService.needReselectNodeFor(msgContext);
        }
        // 边缘
        return !littleNode && haveGateway;
    }

    @Override
    public List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkParamValid(msgContext, seaIdInfo)) {
            log.error("param is invalid.");
            return Collections.emptyList();
        }

        // check custominfo
        if (!checkCustomInfo(msgContext)) {
            return Collections.emptyList();
        }

        // check msg's joinSrcIp is localIp
        if (!checkJoinSrcIp(msgContext, seaIdInfo)) {
            return Collections.emptyList();
        }

        log.warn("receive GRAFT_FAILED whenSuccessful, deviceid:{},seaid:{}", msgContext.getDeviceId(), seaIdInfo.getSeaId());
        return handleGraftFailed(msgContext, seaIdInfo);
    }

}
