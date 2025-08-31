package nnnmc.seanet.resolving.processor.strategy;

import nnnmc.seanet.resolving.bean.ResolvingLogoffRes;
import nnnmc.seanet.resolving.bean.ResolvingRes;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2022/12/6 9:51
 * resolvingLogoffResProcessor
 */
public class ResolvingLogoffResProcessor implements ResProcessStrategy {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public void process(DeviceId deviceId, ResolvingRes resolvingRes) {
        ResolvingLogoffRes resolvingLogoffRes = (ResolvingLogoffRes) resolvingRes;
        if (resolvingLogoffRes.getStatus() == 1) {
            log.info("[logoff response: success] reqId:{} timestamp:{}", resolvingLogoffRes.getRequestId(), resolvingLogoffRes.getTimestamp());
        } else {
            log.error("[logoff response: fail] status:{} reqId:{} timestamp:{}", resolvingLogoffRes.getStatus(), resolvingLogoffRes.getRequestId(), resolvingLogoffRes.getTimestamp());
        }
    }
}
