package nnnmc.seanet.multicast.service.chain;

import nnnmc.seanet.multicast.bean.DefaultNodeInfo;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 运营商与负载过滤器
 *
 * @author : heyishuai
 * @since : 2024/7/15 14:20
 */
public class NecessaryFilter implements NodeFilter<NodeFilterContext, NodeFilterContext> {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public NodeFilterContext filter(Chain<NodeFilterContext, NodeFilterContext> chain) {
        NodeFilterContext context = chain.param();
        DefaultNodeInfo filterInfo = context.getNodeInfo();
        Collection<DeviceNodeInfo> nodes = context.getNodes();
        List<DeviceNodeInfo> result = nodes.stream()
                .filter(node -> Objects.equals(node.getIspType(), filterInfo.getIspType())
                        && node.getUpBandwidthLoadRate() <= filterInfo.getUpBandwidthLoadRate())
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(result)) {
            log.warn("cannot find {} {}, total nodes:{}", filterInfo.getIspType(), filterInfo.getLoadLevel(), nodes);
        }
        context.setNodes(result);

        if (log.isTraceEnabled()) {
            log.trace("current nodes: {}", result);
        }
        return chain.process(context);
    }
}
