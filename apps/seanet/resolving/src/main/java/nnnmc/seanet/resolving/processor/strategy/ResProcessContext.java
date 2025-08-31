package nnnmc.seanet.resolving.processor.strategy;

import nnnmc.seanet.resolving.bean.ResolvingRes;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * @author puhaiyang
 * @since 2022/12/6 9:55
 * ResProcessContext
 */
public class ResProcessContext {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final Map<Byte, ResProcessStrategy> resProcessStrategyMap = new HashMap<>();

    public ResProcessContext() {
        resProcessStrategyMap.put(ResolvingRes.RESOLVING_REGISTER_TYPE, new ResolvingRegisterResProcessor());
        resProcessStrategyMap.put(ResolvingRes.RESOLVING_QUERY_TYPE, new ResolvingQueryResProcessor());
        resProcessStrategyMap.put(ResolvingRes.RESOLVING_LOGOFF_TYPE, new ResolvingLogoffResProcessor());
    }

    public void process(DeviceId deviceId, ResolvingRes resolvingRes) {
        ResProcessStrategy resProcessStrategy = resProcessStrategyMap.get(resolvingRes.getType());
        if (resProcessStrategy == null) {
            log.error("[process] unknown res type:{}", resolvingRes.getType());
        } else {
            resProcessStrategy.process(deviceId, resolvingRes);
        }
    }
}
