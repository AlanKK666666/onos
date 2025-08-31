package nnnmc.seanet.multicast.loadblance;

import java.util.Collection;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * 负载均衡规则
 * @param <T> 节点类型泛型
 */
public interface Rule<T> {

    /**
     * 根绝过滤条件选择节点
     *
     * @param filter 需要过滤的条件，可为null
     * @return 选择的节点
     */
    Optional<T> choose(Predicate<T> filter);

    /**
     * 根绝过滤条件选择节点
     *
     * @param nodes 需要过滤的条件，可为null
     * @return 选择的节点
     */
    Optional<T> choose(Collection<T> nodes);

    /**
     * 设置负载均衡器
     *
     * @param lb 待设置的负载均衡器
     */
    void setLoadBalancer(LoadBalancer<T> lb);

    /**
     * 获取当前规则的负载均衡器
     * @return 负载均衡器
     */
    LoadBalancer<T> getLoadBalancer();
}