package nnnmc.seanet.controller.multipartRequest.bean.convertchain;

import nnnmc.seanet.controller.multipartRequest.bean.QueueProp;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueExpStats;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatsPropExperimenter;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatsPropHeader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class QueueExpPropConverter extends QueuePropConverterChain {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public QueueProp.Builder convert(OFQueueStatsPropHeader queueProp) {
        Class<? extends OFQueueStatsPropHeader> propClass = OFQueueStatsPropHeader.OFQueueStatsPropType
                .valueOf(queueProp.getType())
                .orElseThrow(() -> {
                    log.error("can not match a OFQueueStatsPropType for type {}", queueProp.getType());
                    return new RuntimeException("can not match a OFQueueStatsPropType for type " + queueProp.getType());
                })
                .getQueueStatsPropClass();
        if (propClass.isAssignableFrom(OFQueueStatsPropExperimenter.class)) {
            OFQueueStatsPropExperimenter propExp = (OFQueueStatsPropExperimenter) queueProp;
            OFQueueExpStats expData = propExp.getExperimenterData();
            if (expData != null) {
                result.occupiedDepth(expData.getOccupiedDepth());
                result.maxDepth(expData.getMaxDepth());
            }
            return result;
        } else {
            if (next != null) {
                return next.convert(queueProp);
            }
            return result;
        }
    }
}
