package nnnmc.seanet.multicast.loadblance;

import org.onosproject.net.DeviceId;

import java.util.Collection;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * 负载均衡器
 * @param <T> 节点类型的泛型
 */
public interface LoadBalancer<T> {
    /**
     * 为负载均衡器添加节点
     * @param node 要添加的节点
     */
    void addNode(T node);

    /**
     * 为负载均衡器删除节点
     *
     * @param node 要添加的节点
     */
    void removeNode(T node);

    /**
     * 根据设备ID获取节点
     *
     * @param deviceId 要查找的节点
     */
    T getNode(DeviceId deviceId);

    /**
     * 根据过滤条件选择节点
     *
     * @param filter 需要过滤的条件，可为null
     * @return 选择的节点
     */
    Optional<T> chooseNode(Predicate<T> filter);

    /**
     * 在指定节点集合中选择节点
     *
     * @param nodes 指定选择的节点集合
     * @return 选择的节点
     */
    Optional<T> chooseNode(Collection<T> nodes);

    /**
     * 获取当前所有的节点
     *
     * @return 所有的节点
     */
    Collection<T> getAllNodes();

}
