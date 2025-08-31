package nnnmc.seanet.controller.multipartRequest.bean;

import nnnmc.seanet.controller.multipartRequest.bean.convertchain.QueueExpPropConverter;
import nnnmc.seanet.controller.multipartRequest.bean.convertchain.QueuePropConverterChain;
import org.apache.commons.beanutils.BeanUtils;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatsPropHeader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

public class BeanConverter {
    private static final Logger log = LoggerFactory.getLogger(BeanConverter.class);

    public static QueueStats convertFrom(OFQueueStatisticsReply queueReply) {
        QueueStats result = new QueueStats();
        try {
            BeanUtils.copyProperties(result, queueReply);
        } catch (IllegalAccessException | InvocationTargetException e) {
            log.error("convert bean {} failed.", queueReply);
        }
        QueueProp queueProp = BeanConverter.parseQueueProp(queueReply.getProperties());
        result.setQueueProp(queueProp);
        return result;
    }

    public static QueueProp parseQueueProp(List<OFQueueStatsPropHeader> queueProps) {
        if (queueProps == null || queueProps.isEmpty()) {
            return new QueueProp();
        }
        QueuePropConverterChain converter = new QueuePropConverterChain.Builder()
                .addConverter(new QueueExpPropConverter())
                .build();
        QueueProp.Builder builder = QueueProp.builder();
        for (OFQueueStatsPropHeader prop : queueProps) {
            builder = converter.convert(prop);
        }
        return builder.build();
    }
}
