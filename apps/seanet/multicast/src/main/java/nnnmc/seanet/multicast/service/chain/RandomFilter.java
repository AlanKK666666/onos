package nnnmc.seanet.multicast.service.chain;

import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Collections;
import java.util.Random;

/**
 *
 * @author : heyishuai
 * @since : 2024/7/16 21:54
 */
public class RandomFilter implements NodeFilter<NodeFilterContext, NodeFilterContext> {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public NodeFilterContext filter(Chain<NodeFilterContext, NodeFilterContext> chain) {
        NodeFilterContext context = chain.param();
        Collection<DeviceNodeInfo> nodes = context.getNodes();

        if (CollectionUtils.isEmpty(nodes) || nodes.size() == 1) {
            log.debug("current remain node:{}", nodes);
            return context;
        }

        Random random = new Random();
        int index = random.nextInt(nodes.size());
        DeviceNodeInfo[] deviceNodeInfos = nodes.toArray(new DeviceNodeInfo[0]);
        DeviceNodeInfo result = deviceNodeInfos[index];
        context.setNodes(Collections.singletonList(result));
        log.trace("index {} select result:{}", index, result);
        return context;
    }
}
