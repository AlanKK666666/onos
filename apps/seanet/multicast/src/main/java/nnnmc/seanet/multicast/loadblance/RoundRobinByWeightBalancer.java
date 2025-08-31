package nnnmc.seanet.multicast.loadblance;

import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.WeightedNode;
import org.onosproject.net.DeviceId;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public class RoundRobinByWeightBalancer implements LoadBalancer<WeightedNode> {
    private final Rule<WeightedNode> DEFAULT_RULE = new RoundRobinByWeightRule();

    protected Rule<WeightedNode> rule = DEFAULT_RULE;
    protected final Map<DeviceId, WeightedNode> nodes = new ConcurrentHashMap<>();

    public RoundRobinByWeightBalancer() {
        setRule(DEFAULT_RULE);
    }

    public void setRule(Rule<WeightedNode> rule) {
        this.rule = Objects.requireNonNullElse(rule, DEFAULT_RULE);
        if (this.rule.getLoadBalancer() != this) {
            this.rule.setLoadBalancer(this);
        }
    }

    @Override
    public void addNode(WeightedNode node) {
        DeviceId deviceId = node.getNode().getDeviceId();
        WeightedNode weightedNode = nodes.get(deviceId);
        if (Objects.isNull(weightedNode)) {
            nodes.put(deviceId, node);
        } else {
            weightedNode.setNode(node.getNode());
            weightedNode.updateWeight(node.getWeight());
        }
    }

    @Override
    public void removeNode(WeightedNode node) {
        nodes.remove(node.getNode().getDeviceId());
    }

    @Override
    public WeightedNode getNode(DeviceId deviceId) {
        return nodes.get(deviceId);
    }

    @Override
    public Optional<WeightedNode> chooseNode(Predicate<WeightedNode> filter) {
        return rule.choose(filter);
    }

    @Override
    public Optional<WeightedNode> chooseNode(Collection<WeightedNode> nodes) {
        return rule.choose(nodes);
    }

    @Override
    public Collection<WeightedNode> getAllNodes() {
        return nodes.values();
    }

    public void resetWeight() {
        for (Map.Entry<DeviceId, WeightedNode> weightedNodeEntry : nodes.entrySet()) {
            weightedNodeEntry.getValue().resetWeight();
        }
    }
}
