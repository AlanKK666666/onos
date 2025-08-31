package nnnmc.seanet.multicast.loadblance;

import com.google.common.collect.Interner;
import com.google.common.collect.Interners;
import nnnmc.seanet.multicast.bean.WeightedNode;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 基于权重轮询的规则
 */
public class RoundRobinByWeightRule extends AbstractLoadBalancerRule<WeightedNode> {
    private static final Logger log = LoggerFactory.getLogger(RoundRobinByWeightRule.class);
    private final Interner<String> lockInterner = Interners.newWeakInterner();

    public RoundRobinByWeightRule() {
    }

    public RoundRobinByWeightRule(LoadBalancer<WeightedNode> lb) {
        setLoadBalancer(lb);
    }

    @Override
    public Optional<WeightedNode> choose(Predicate<WeightedNode> filter) {
        if (Objects.isNull(filter)) {
            return choose(getLoadBalancer());
        } else {
            return choose(getLoadBalancer(), filter);
        }
    }

    @Override
    public Optional<WeightedNode> choose(Collection<WeightedNode> nodes) {
        if (CollectionUtils.isEmpty(nodes)) {
            return Optional.empty();
        }
        return selectNode(nodes);
    }

    private Optional<WeightedNode> choose(LoadBalancer<WeightedNode> lb, Predicate<WeightedNode> filter) {
        Collection<WeightedNode> nodes = lb.getAllNodes();
        if (CollectionUtils.isEmpty(nodes)) {
            log.warn("total nodes empty");
            return Optional.empty();
        }
        if (log.isDebugEnabled()) {
            log.debug("total nodes {}", nodes);
        }
        nodes = nodes.stream().filter(filter).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(nodes)) {
            log.warn("selectNodes empty, all nodes:{}", lb.getAllNodes());
            return Optional.empty();
        }
        return selectNode(nodes);
    }

    protected Optional<WeightedNode> choose(LoadBalancer<WeightedNode> lb) {
        Collection<WeightedNode> nodes = lb.getAllNodes();
        return selectNode(nodes);
    }

    private Optional<WeightedNode> selectNode(Collection<WeightedNode> nodes) {
        if (!checkNodes(nodes)) {
            log.warn("selectNodes empty");
            return Optional.empty();
        } else if (nodes.size() == 1) {
            log.debug("current remain only one node:{}", nodes);
            return nodes.stream().findFirst();
        }

        int total = 0;
        WeightedNode nodeOfMaxWeight = null;
        synchronized (getLockObject(nodes)) {
            for (WeightedNode node : nodes) {
                int effectiveWeight = node.getEffectiveWeight();
                total += effectiveWeight;
                node.addAndGetCurrentWeight(effectiveWeight);

                if (Objects.isNull(nodeOfMaxWeight) || nodeOfMaxWeight.compareTo(node) < 0) {
                    nodeOfMaxWeight = node;
                }
            }
        }
        if (total == 0) {
            log.info("current total weight is 0");
            total = nodes.size();
        }
        if (Objects.nonNull(nodeOfMaxWeight)) {
            nodeOfMaxWeight.addAndGetCurrentWeight(-1 * total);
        }
        return Optional.ofNullable(nodeOfMaxWeight);
    }

    private Object getLockObject(Collection<WeightedNode> nodes) {
        String nodesStr = nodes.stream().map(node -> node.getNode().getDeviceId().toString()).collect(Collectors.joining("_"));
        return lockInterner.intern(nodesStr);
    }

    private boolean checkNodes(Collection<WeightedNode> allServers) {
        return CollectionUtils.isNotEmpty(allServers);
    }
}
