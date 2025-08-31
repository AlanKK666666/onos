package nnnmc.seanet.multicast.service.chain;

import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.WeightedNode;
import nnnmc.seanet.multicast.dao.impl.MulticastLittleNodeDaoImpl;
import nnnmc.seanet.multicast.loadblance.LoadBalancer;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author : heyishuai
 * @since : 2024/7/16 14:32
 */
public class WeightedRoundRobinFilter implements NodeFilter<NodeFilterContext, NodeFilterContext> {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private final LoadBalancer<WeightedNode> loadBalancer = MulticastLittleNodeDaoImpl.getInstance().getLoadBalancer();

    @Override
    public NodeFilterContext filter(Chain<NodeFilterContext, NodeFilterContext> chain) {
        NodeFilterContext context = chain.param();
        Collection<DeviceNodeInfo> nodes = context.getNodes();
        if (CollectionUtils.isEmpty(nodes) || nodes.size() == 1) {
            log.debug("current remain node:{}", nodes);
            return context;
        }

        List<WeightedNode> weightedNodes = getWeightedNodes(nodes);

        List<DeviceNodeInfo> result = loadBalancer.chooseNode(weightedNodes)
                .map(node -> Collections.singletonList(node.getNode()))
                .orElse(Collections.emptyList());

        context.setNodes(result);
        return context;
    }

    private List<WeightedNode> getWeightedNodes(Collection<DeviceNodeInfo> nodes) {
        return nodes.stream().map(nodeInfo -> loadBalancer.getNode(nodeInfo.getDeviceId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }
}
