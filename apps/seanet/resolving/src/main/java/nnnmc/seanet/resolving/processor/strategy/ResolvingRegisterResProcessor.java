package nnnmc.seanet.resolving.processor.strategy;

import nnnmc.seanet.resolving.bean.ResolvingRegisterRes;
import nnnmc.seanet.resolving.bean.ResolvingRes;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2022/12/6 9:51
 * resolvingRegisterResProcessor
 */
public class ResolvingRegisterResProcessor implements ResProcessStrategy {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public void process(DeviceId deviceId, ResolvingRes resolvingRes) {
        ResolvingRegisterRes resolvingRegisterRes = (ResolvingRegisterRes) resolvingRes;
        if (resolvingRegisterRes.getStatus() == 1) {
            log.info("reg success.reqId:{} timestamp:{}", resolvingRegisterRes.getRequestId(), resolvingRegisterRes.getTimestamp());
        } else {
            log.error("[process fail] status:{} reqId:{} timestamp:{}", resolvingRegisterRes.getStatus(), resolvingRegisterRes.getRequestId(), resolvingRegisterRes.getTimestamp());
        }
    }
}
