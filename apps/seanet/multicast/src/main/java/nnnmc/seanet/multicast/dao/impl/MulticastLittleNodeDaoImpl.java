package nnnmc.seanet.multicast.dao.impl;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.WeightedNode;
import nnnmc.seanet.multicast.dao.MulticastLittleNodeDao;
import nnnmc.seanet.multicast.loadblance.LoadBalancer;
import nnnmc.seanet.multicast.loadblance.RoundRobinByWeightBalancer;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 *
 * @author : heyishuai
 * @since : 2024/7/15 14:12
 */
public class MulticastLittleNodeDaoImpl implements MulticastLittleNodeDao {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private final Cache<Ip6Address, DeviceNodeInfo> ipInfoMap = Caffeine.newBuilder()
            .expireAfterWrite(60, TimeUnit.SECONDS)
            .maximumSize(10_000)
            .removalListener(((key, value, cause) -> {
                if (Objects.equals(cause, RemovalCause.REPLACED)) {
                    return;
                }
                log.info("remove {} {}, cause:{}", key, value, cause);
            }))
            .build();

    private final Cache<DeviceId, DeviceNodeInfo> deviceIdInfoMap = Caffeine.newBuilder()
            .expireAfterWrite(60, TimeUnit.SECONDS)
            .maximumSize(10_000)
            .removalListener(((key, value, cause) -> {
                if (Objects.equals(cause, RemovalCause.REPLACED)) {
                    return;
                }
                log.info("remove {} {}, cause:{}", key, value, cause);
                removeNodeWeight((DeviceId) key);
            }))
            .build();

    private final LoadBalancer<WeightedNode> loadBalancer = new RoundRobinByWeightBalancer();

    private MulticastLittleNodeDaoImpl() {
    }

    private static class SingleTonHolder {
        private static final MulticastLittleNodeDaoImpl INSTANCE = new MulticastLittleNodeDaoImpl();
    }

    public static MulticastLittleNodeDaoImpl getInstance() {
        return MulticastLittleNodeDaoImpl.SingleTonHolder.INSTANCE;
    }

    public LoadBalancer<WeightedNode> getLoadBalancer() {
        return loadBalancer;
    }

    private Map<Ip6Address, DeviceNodeInfo> getIpInfoMap() {
        return ipInfoMap.asMap();
    }

    private Map<DeviceId, DeviceNodeInfo> getDeviceIdInfoMap() {
        return deviceIdInfoMap.asMap();
    }

    @Override
    public void addNodeInfo(DeviceId deviceId, DeviceNodeInfo deviceNodeInfo) {
        deviceIdInfoMap.put(deviceId, deviceNodeInfo);
        ipInfoMap.put(deviceNodeInfo.getIp6Address(), deviceNodeInfo);
        addNodeWeight(deviceNodeInfo);
    }

    @Override
    public void removeNodeInfo(DeviceId deviceId) {
        Optional<DeviceNodeInfo> nodeInfo = getLittleNodeInfo(deviceId);
        if (nodeInfo.isPresent()) {
            Ip6Address ip6Address = nodeInfo.get().getIp6Address();
            if (Objects.nonNull(ip6Address)) {
                ipInfoMap.invalidate(ip6Address);
            }
        }
        deviceIdInfoMap.invalidate(deviceId);
        removeNodeWeight(deviceId);
    }

    @Override
    public void removeNodeInfo() {
        deviceIdInfoMap.cleanUp();
        ipInfoMap.cleanUp();
    }

    private void addNodeWeight(DeviceNodeInfo deviceNodeInfo) {
        loadBalancer.addNode(new WeightedNode(deviceNodeInfo));
    }

    private void removeNodeWeight(DeviceId deviceId) {
        if (getLittleNodeInfo(deviceId).isPresent()) {
            return;
        }
        log.info("remove weight:{}", deviceId);
        DeviceNodeInfo nodeInfo = DeviceNodeInfo.infoBuilder().deviceId(deviceId).build();
        loadBalancer.removeNode(new WeightedNode(nodeInfo));
    }

    @Override
    public void resetLittleNodeWeight() {
        if (loadBalancer instanceof RoundRobinByWeightBalancer) {
            ((RoundRobinByWeightBalancer) loadBalancer).resetWeight();
        }
    }

    @Override
    public Optional<DeviceNodeInfo> chooseNode(Collection<DeviceId> deviceIds, AppConfig.LoadLevel needLoadLevel) {
        return loadBalancer.chooseNode(weightedNode -> {
            DeviceNodeInfo node = weightedNode.getNode();
            return deviceIds.contains(node.getDeviceId()) && node.getLoadLevel().isLighterThan(needLoadLevel);
        }).map(WeightedNode::getNode);
    }

    @Override
    public Optional<DeviceNodeInfo> getLittleNodeInfo(Ip6Address ip6Address) {
        return Optional.ofNullable(getIpInfoMap().get(ip6Address));
    }

    @Override
    public Optional<DeviceNodeInfo> getLittleNodeInfo(DeviceId deviceId) {
        return Optional.ofNullable(getDeviceIdInfoMap().get(deviceId));
    }
}
