package nnnmc.seanet.multicast.bean;


import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

public class WeightedNode implements Comparable<WeightedNode> {
    private DeviceNodeInfo node;
    private int weight;
    private final AtomicInteger effectiveWeight;
    private final AtomicInteger currentWeight = new AtomicInteger(0);


    private WeightedNode() {
        this.weight = 0;
        this.effectiveWeight = new AtomicInteger(this.weight);
    }

    public WeightedNode(DeviceNodeInfo node) {
        this.node = node;
        this.weight = calculateWeight(node);
        this.effectiveWeight = new AtomicInteger(this.weight);
    }

    public static int calculateWeight(DeviceNodeInfo nodeLoad) {
        return (int) ((AppConfig.LoadLevel.INDIRECT.getLoadRate() - nodeLoad.getUpBandwidthLoadRate()) * 1000);
    }

    public DeviceNodeInfo getNode() {
        return node;
    }

    public void setNode(DeviceNodeInfo node) {
        this.node = node;
    }

    public int getWeight() {
        return weight;
    }

    public int getCurrentWeight() {
        return currentWeight.get();
    }

    public int getEffectiveWeight() {
        return effectiveWeight.get();
    }

    public void updateWeight(int weight) {
        if (this.weight != weight) {
            this.currentWeight.addAndGet(weight - this.weight);
            this.weight = weight;
        }
    }

    public void resetWeight() {
        this.currentWeight.set(0);
        if (Objects.nonNull(effectiveWeight)) {
            effectiveWeight.set(weight);
        }
    }

    public int addAndGetCurrentWeight(int delta) {
        return currentWeight.addAndGet(delta);
    }

    @Override
    public int compareTo(WeightedNode o) {
        return Integer.compare(this.currentWeight.get(), o.currentWeight.get());
    }

    @Override
    public String toString() {
        return "WeightedNode{" +
                "node=" + node +
                ", weight=" + weight +
                ", effectiveWeight=" + effectiveWeight +
                ", currentWeight=" + currentWeight +
                '}';
    }
}
