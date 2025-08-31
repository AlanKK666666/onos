package nnnmc.seanet.multicast.handler;

import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;

import java.util.List;

public interface MulticastStateHandler {
    List<MsgContext> whenNull(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo);

    List<MsgContext> whenQuerying(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo);

    List<MsgContext> whenQueried(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo);

    List<MsgContext> whenIdle(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo);

    List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo);

    List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo);
}
