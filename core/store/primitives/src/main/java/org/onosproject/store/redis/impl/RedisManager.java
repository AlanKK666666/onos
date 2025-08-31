package org.onosproject.store.redis.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.IpAddress;
import org.onlab.util.Tools;
import org.onosproject.cluster.ControllerNode;
import org.onosproject.cluster.DefaultControllerNode;
import org.onosproject.cluster.Node;
import org.onosproject.cluster.NodeDiscoverService;
import org.onosproject.cluster.NodeId;
import org.onosproject.cluster.RedisCfgNode;
import org.onosproject.core.Version;
import org.onosproject.core.VersionService;
import org.onosproject.store.serializers.KryoNamespaces;
import org.onosproject.store.service.Serializer;
import org.onosproject.store.service.redis.RedisCodec;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.redisson.Redisson;
import org.redisson.api.RMapCache;
import org.redisson.api.RedissonClient;
import org.redisson.config.ClusterServersConfig;
import org.redisson.config.Config;
import org.redisson.config.SingleServerConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.Dictionary;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;
import static org.onlab.util.Tools.groupedThreads;
import static org.onlab.util.Tools.minPriority;
import static org.onosproject.store.redis.OsgiPropertyConstants.MEMBER_TTL_SECONDS;
import static org.onosproject.store.redis.OsgiPropertyConstants.MEMBER_TTL_SECONDS_DEFAULT;
import static org.onosproject.store.redis.OsgiPropertyConstants.MEMBER_WATCHDOG_PERIOD_SECONDS;
import static org.onosproject.store.redis.OsgiPropertyConstants.MEMBER_WATCHDOG_PERIOD_SECONDS_DEFAULT;
import static org.onosproject.store.redis.OsgiPropertyConstants.REDISSON_MAX_CLEANUP_DELAY_SECONDS;
import static org.onosproject.store.redis.OsgiPropertyConstants.REDISSON_MAX_CLEANUP_DELAY_SECONDS_DEFAULT;

/**
 * @author puhaiyang
 * redis manager
 */
@Component(immediate = true, enabled = false,
        service = {
                RedisManager.class,
                NodeDiscoverService.class
        }
)
public class RedisManager implements NodeDiscoverService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected VersionService versionService;

    private RedissonClient redissonClient;
    private static final File CONFIG_FILE = new File("/opt/ctl_config/public/config.json");
    /**
     * redis在配置文件中对应配置的key
     */
    private static final String REDIS_CONFIG_KEY = "redis";
    /**
     * cluster在配置文件中对应配置的key
     */
    private static final String CLUSTER_CONFIG_KEY = "cluster";

    /**
     * 允许的最小过期时间
     **/
    private final Integer MIN_MEMBER_TTL_SECONDS = 3;
    /**
     * 允许的最小看门狗周期
     **/
    private final Integer MIN_MEMBER_WATCHDOG_PERIOD_SECONDS = 1;
    /**
     * 允许的最小redissonMaxCleanupDelay
     **/
    private final Integer MIN_REDISSON_MAX_CLEANUP_DELAY_SECONDS = 1;

    /**
     * localNode
     */
    private ControllerNode localNode;
    /**
     * member ttl seconds
     **/
    private Integer memberTtlSeconds = MEMBER_TTL_SECONDS_DEFAULT;
    /**
     * member watchdog period seconds
     **/
    private Integer memberWatchdogPeriodSeconds = MEMBER_WATCHDOG_PERIOD_SECONDS_DEFAULT;
    /**
     * redisson max cleanup delay seconds
     **/
    private Integer redissonMaxCleanupDelaySeconds = REDISSON_MAX_CLEANUP_DELAY_SECONDS_DEFAULT;

    private ScheduledExecutorService backgroundExecutor;
    protected RMapCache<String, Node> memberInfoMap;

    public RedissonClient getRedissonClient() {
        return redissonClient;
    }

    @Activate
    public void activate() {
        backgroundExecutor = newSingleThreadScheduledExecutor(minPriority(groupedThreads("onos/member", "bg-%d", log)));
        try {
            Config config = loadRedisConfig();
            redissonClient = Redisson.create(config);
            String memberInfosKey = "core:onos-member-infos";
            memberInfoMap = redissonClient.getMapCache(memberInfosKey, new RedisCodec(Serializer.using(KryoNamespaces.API)));
        } catch (Exception e) {
            e.printStackTrace();
            log.error("redis start err=", e);
        }
        try {
            localNode = loadLocalNodeFromConfig();
        } catch (Exception e) {
            e.printStackTrace();
            log.error("load localNode file err=", e);
        }
        //join the cluster
        join(localNode);
        //schedule
        scheduleWatchdog(localNode);
        log.info("Started");
    }

    private ControllerNode loadLocalNodeFromConfig() throws Exception {
        IpAddress ip = findLocalIp();
        String seanetVersion = versionService.seanetVersion();
        ControllerNode controllerNode = new DefaultControllerNode(NodeId.nodeId(ip.toString()), ip, seanetVersion);
        if (CONFIG_FILE.exists()) {
            try {
                log.info("load cluster from config files,path:{}", CONFIG_FILE.getAbsolutePath());
                ObjectNode root = (ObjectNode) new ObjectMapper().readTree(CONFIG_FILE);
                ObjectNode systemNode = (ObjectNode) root.get("system");
                ObjectNode clusterNode = (ObjectNode) systemNode.get(CLUSTER_CONFIG_KEY);
                if (clusterNode != null) {
                    String nodeIpStr = clusterNode.get("ip").asText();
                    String nodeIdStr = clusterNode.get("id").asText();
                    controllerNode = new DefaultControllerNode(NodeId.nodeId(nodeIdStr), IpAddress.valueOf(nodeIpStr), seanetVersion);
                    loadMemberConfig(clusterNode);
                }
            } catch (Exception e) {
                log.info("load cluster conf err,using localIp.ip={},err=", ip, e);
            }
        }
        return controllerNode;
    }

    public static Dictionary<String, Object> convertObjectNodeToDictionary(ObjectNode objectNode) {
        Dictionary<String, Object> dictionary = new Hashtable<>();
        Iterator<Map.Entry<String, JsonNode>> fields = objectNode.fields();

        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            String key = field.getKey();
            JsonNode value = field.getValue();

            if (value.isObject()) {
                // Recursively convert nested ObjectNodes
                dictionary.put(key, convertObjectNodeToDictionary((ObjectNode) value));
            } else {
                // Add primitive values directly
                dictionary.put(key, value.asText());
            }
        }

        return dictionary;
    }

    private void loadMemberConfig(ObjectNode clusterNode) {
        Dictionary<String, Object> properties = convertObjectNodeToDictionary(clusterNode);
        Integer integerValue = Tools.getIntegerProperty(properties, MEMBER_TTL_SECONDS);
        if (integerValue == null || integerValue == 0) {
            log.info("memberTtlSeconds is not set sing default value of {}", memberTtlSeconds);
        } else if (integerValue < MIN_MEMBER_TTL_SECONDS) {
            log.info("memberTtlSeconds cannot less than {},set sing default value of {}", MIN_MEMBER_TTL_SECONDS, memberTtlSeconds);
        } else {
            memberTtlSeconds = integerValue;
            log.info("Configured. memberTtlSeconds {}", memberTtlSeconds);
        }

        integerValue = Tools.getIntegerProperty(properties, MEMBER_WATCHDOG_PERIOD_SECONDS);
        if (integerValue == null || integerValue == 0) {
            log.info("memberWatchdogPeriodSeconds is not set sing default value of {}", memberWatchdogPeriodSeconds);
        } else if (integerValue < MIN_MEMBER_WATCHDOG_PERIOD_SECONDS) {
            log.info("memberWatchdogPeriodSeconds cannot less than {},set sing default value of {}", MIN_MEMBER_WATCHDOG_PERIOD_SECONDS, memberWatchdogPeriodSeconds);
        } else {
            memberWatchdogPeriodSeconds = integerValue;
            log.info("Configured. memberWatchdogPeriodSeconds {}", memberWatchdogPeriodSeconds);
        }

        integerValue = Tools.getIntegerProperty(properties, REDISSON_MAX_CLEANUP_DELAY_SECONDS);
        if (integerValue == null || integerValue == 0) {
            log.info("redissonMaxCleanupDelaySeconds is not set sing default value of {}", redissonMaxCleanupDelaySeconds);
        } else if (integerValue < MIN_REDISSON_MAX_CLEANUP_DELAY_SECONDS) {
            log.info("redissonMaxCleanupDelaySeconds cannot less than {},set sing default value of {}", MIN_REDISSON_MAX_CLEANUP_DELAY_SECONDS, redissonMaxCleanupDelaySeconds);
        } else {
            redissonMaxCleanupDelaySeconds = integerValue;
            log.info("Configured. redissonMaxCleanupDelaySeconds {}", redissonMaxCleanupDelaySeconds);
        }
    }

    private IpAddress findLocalIp() throws SocketException, UnknownHostException {
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
        while (interfaces.hasMoreElements()) {
            NetworkInterface iface = interfaces.nextElement();
            if (iface.isLoopback() || iface.isPointToPoint()) {
                continue;
            }

            Enumeration<InetAddress> inetAddresses = iface.getInetAddresses();
            while (inetAddresses.hasMoreElements()) {
                InetAddress inetAddress = inetAddresses.nextElement();
                if (inetAddress instanceof Inet4Address) {
                    Inet4Address inet4Address = (Inet4Address) inetAddress;
                    try {
                        if (!inet4Address.getHostAddress().equals(InetAddress.getLocalHost().getHostAddress())) {
                            return IpAddress.valueOf(inetAddress);
                        }
                    } catch (UnknownHostException e) {
                        return IpAddress.valueOf(inetAddress);
                    }
                }
            }
        }
        // 尝试获取 /etc/hosts 中 hostname 对应的 IP
        InetAddress localHost = InetAddress.getLocalHost();
        log.info("Unable to determine local ip,get localHost,ip={}", localHost);
        return IpAddress.valueOf(localHost);
    }

    /**
     * loadRedisConfig<br>
     * - 默认加载当前机器中的redis
     * -
     *
     * @return Config
     */
    private Config loadRedisConfig() {
        Config config = new Config();
        if (CONFIG_FILE.exists()) {
            try {
                log.info("load from config files,path:{}", CONFIG_FILE.getAbsolutePath());
                ObjectNode root = (ObjectNode) new ObjectMapper().readTree(CONFIG_FILE);
                ObjectNode systemNode = (ObjectNode) root.get("system");
                ArrayNode redisNodes = (ArrayNode) systemNode.get(REDIS_CONFIG_KEY);
                if (redisNodes == null || redisNodes.isEmpty()) {
                    log.info("redisNodes is empty,using 'redis://127.0.0.1:6379'");
                    config.useSingleServer().setAddress("redis://127.0.0.1:6379");
                } else if (redisNodes.size() == 1) {
                    //single node
                    JsonNode redisNode = redisNodes.get(0);
                    RedisCfgNode redisCfgNode = resolveRedisCfgNode(redisNode);
                    SingleServerConfig singleServerConfig = config.useSingleServer();
                    String redisUri = String.format("redis://%s:%s", redisCfgNode.getIp(), redisCfgNode.getPort());
                    singleServerConfig.setAddress(redisUri);
                    if (StringUtils.isNotBlank(redisCfgNode.getPassword())) {
                        singleServerConfig.setPassword(redisCfgNode.getPassword());
                    }
                    log.info("using single server,uri={}", redisUri);
                } else {
                    log.info("using cluster server");
                    ClusterServersConfig clusterServersConfig = config.useClusterServers();
                    for (int i = 0; i < redisNodes.size(); i++) {
                        JsonNode redisNode = redisNodes.get(i);
                        RedisCfgNode redisCfgNode = resolveRedisCfgNode(redisNode);
                        String redisUri = String.format("redis://%s:%s", redisCfgNode.getIp(), redisCfgNode.getPort());
                        clusterServersConfig.addNodeAddress(redisUri);
                        if (StringUtils.isNotBlank(redisCfgNode.getPassword())) {
                            clusterServersConfig.setPassword(redisCfgNode.getPassword());
                        }
                        log.info("redisNode,i={},node={}", i, redisNode);
                    }
                }
            } catch (Exception e) {
                log.error("err:", e);
                config.useSingleServer().setAddress("redis://127.0.0.1:6379");
                log.info("load redis conf err,using default single server.'redis://127.0.0.1:6379',errInfo={}", e.getMessage());
            }
        }
        config.setMaxCleanUpDelay(redissonMaxCleanupDelaySeconds);
        return config;
    }

    private RedisCfgNode resolveRedisCfgNode(JsonNode redisNode) {
        String redisIp = redisNode.get("ip").asText();
        Integer redisPort = redisNode.get("port").asInt();
        String redisPassword = redisNode.get("password") == null ? null : redisNode.get("password").textValue();
        return new RedisCfgNode(IpAddress.valueOf(redisIp), redisPort, redisPassword);
    }

    @Deactivate
    public void deactivate() {
        log.info("Deactivate");
        if (getLocalMember() != null) {
            leave(getLocalMember());
        }
        log.info("Stopped");
    }

    @Override
    public Set<Node> getNodes() {
        Set<Node> nodes = new HashSet<>();
        memberInfoMap.forEach((nodeId, node) -> {
            nodes.add(node);
        });
        return nodes;
    }

    @Override
    public CompletableFuture<Void> join(Node node) {
        log.info("join,node={}", node);
        //写入本节点详细信息到一个单独的map中
        memberInfoMap.put(node.id().toString(), node);
        log.info("join success,node={}", node);
        return CompletableFuture.completedFuture(null);
    }

    private void scheduleWatchdog(Node node) {
        backgroundExecutor.scheduleAtFixedRate(() -> {
            //定时喂狗
            memberInfoMap.expireEntry(node.id().toString(), Duration.ofSeconds(memberTtlSeconds), Duration.ZERO);
        }, 0, memberWatchdogPeriodSeconds, TimeUnit.SECONDS);
    }

    @Override
    public CompletableFuture<Void> leave(Node node) {
        String nodeId = node.id().id();
        if (memberInfoMap.get(nodeId) != null) {
            log.info("leave,node={}", node);
            memberInfoMap.remove(nodeId);
        }
        return CompletableFuture.completedFuture(null);
    }

    public Node getLocalMember() {
        return localNode;
    }

    public Node findNodeByNodeIdName(String nodeIdName) {
        if (StringUtils.isNotBlank(nodeIdName)) {
            return memberInfoMap.get(nodeIdName);
        }
        return null;
    }

    public RMapCache<String, Node> getMemberInfoMap() {
        return memberInfoMap;
    }
}
