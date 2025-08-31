package nnnmc.seanet.resolving.processor.strategy;

import nnnmc.seanet.resolving.bean.ResolvingRes;
import org.onosproject.net.DeviceId;

/**
 * @author puhaiyang
 * @since 2022/12/6 9:48
 * ResProcessStrategy
 */
public interface ResProcessStrategy {
    /**
     * 进行处理
     *
     * @param resolvingRes resolvingRes
     */
    void process(DeviceId deviceId, ResolvingRes resolvingRes);
}
