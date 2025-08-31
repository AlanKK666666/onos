package org.onosproject.cfg.impl;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.utils.json.JsonUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.io.monitor.FileAlterationListenerAdaptor;
import org.apache.commons.lang3.StringUtils;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cfg.ControllerRole;
import org.onosproject.db.IKeyValueStore;
import org.onosproject.net.netconf.NetconfMessageEvent;
import org.onosproject.net.netconf.NetconfMessageEventListener;
import org.onosproject.net.netconf.NetconfMessageService;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.redisson.api.RMapCache;
import org.redisson.api.map.event.EntryCreatedListener;
import org.redisson.api.map.event.EntryEvent;
import org.redisson.api.map.event.EntryUpdatedListener;
import org.redisson.client.codec.StringCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.Dictionary;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.onlab.util.Tools.get;
import static org.onosproject.cfg.impl.ConfigConsts.BUSINESS;
import static org.onosproject.cfg.impl.ConfigConsts.COMMON;
import static org.onosproject.cfg.impl.ConfigConsts.DEVICES;
import static org.onosproject.cfg.impl.ConfigConsts.IP_ROUTE;
import static org.onosproject.cfg.impl.ConfigConsts.MONGODB;
import static org.onosproject.cfg.impl.ConfigConsts.NETCONF_SYNC;
import static org.onosproject.cfg.impl.ConfigConsts.OVERLAY;
import static org.onosproject.cfg.impl.ConfigConsts.SYSTEM;
import static org.onosproject.cfg.impl.ConfigConsts.ZABBIX_SENDER;
import static org.onosproject.cfg.impl.ConfigManager.MONITOR_INTERVAL_DEFAULT;

/**
 * <pre>
 *  配置文件管理器，用于加载配置文件，同时监听配置文件变化，并回调通知其它关心该变化的观察者
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/1/31
 * @since SeaCentralCtl 2.3.0
 **/
@Component(
        immediate = true,
        service = ConfigService.class,
        property = {
         "monitorInterval" + ":Integer=" + MONITOR_INTERVAL_DEFAULT,
        }
)
public class ConfigManager extends FileAlterationListenerAdaptor implements ConfigService {

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigManager.class);
    /**
     * 配置文件路径
     */
    private static final String FILE_PATH = "/opt/ctl_config/public";
    /**
     * 配置文件名称
     */
    private static final String FILE_NAME = "config.json";

    /**
     * 监控文件的时间间隔，默认2000ms
     */
    protected static final int MONITOR_INTERVAL_DEFAULT = 2000;

    /**
     * monotor interval, default: 2000ms
     */
    private static int monitorInterval = MONITOR_INTERVAL_DEFAULT;
    /**
     * 注册的配置监听器
     */
    private static Map<String, Set<ConfigListener>> configListeners = new ConcurrentHashMap<>();
    /**
     * 平台配置类缓存前缀
     */
    private static final String CORE_CONFIG_KEY = "core:config";

    private FileMonitor monitor;

    private ObjectNode cacheConfig;

    private NetconfMessageEventListener netconfMessageEventListener = new NetconfEditConfigListener();

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService cfgService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetconfMessageService netconfMessageService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IKeyValueStore keyValueStore;

    /**
     * 控制器角色，区域控制器或中心控制器
     */
    private ControllerRole role;
    /**
     * 配置redis缓存，key-配置名称；value-带key和配置的json
     */
    private RMapCache<String, String> configMap;

    @Activate
    public void activate(ComponentContext context) {
        try {
            netconfMessageService.addNetconfMessageEventListener(netconfMessageEventListener);
            cfgService.registerProperties(getClass());
            String file = FILE_PATH + "/" + FILE_NAME;
            cacheConfig = ConfigFileLoader.loadConfig(new File(file));
            JsonNode netconfDeviceNode = cacheConfig.get(SYSTEM).get(DEVICES);
            if (Objects.isNull(netconfDeviceNode)) {
                role = ControllerRole.REGION_CONTROLLER;
                configMap = keyValueStore.getMapCache(CORE_CONFIG_KEY, new StringCodec());

                String value = configMap.get(COMMON);
                ObjectNode commonConfig = null;
                if (StringUtils.isNotEmpty(value)) {
                    commonConfig = JsonUtil.createNode(value);
                    putNewConfig2CacheNode(COMMON,commonConfig);
                }
                
                addRedisListener();
            } else {
                role = ControllerRole.CENTER_CONTROLLER;
            }
            modified(context);
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
        LOGGER.info("ConfigManager Started, controller role={}", role.name());
    }

    @Modified
    public void modified(ComponentContext context) {
        if (Objects.nonNull(context)) {
            readComponentConfiguration(context);
        }
        if (monitor != null) {
            monitor.stop();
        }
        LOGGER.info("create config file monitor");
        monitor = new FileMonitor(monitorInterval);
        monitor.monitor(FILE_PATH, this);
        monitor.start();
        LOGGER.info("config file monitor started.");
    }


    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        String str = get(properties, "monitorInterval");
        if (StringUtils.isNotEmpty(str)) {
            LOGGER.info("config monitorInterval to : {}", monitorInterval);
            monitorInterval = Integer.parseInt(str);
        }
    }


    @Deactivate
    public void deactivate() {
        if (Objects.nonNull(monitor)) {
            monitor.stop();
            monitor = null;
        }
        cfgService.unregisterProperties(getClass(), false);
        netconfMessageService.removeNetconfMessageEventListener(netconfMessageEventListener);
    }

    /**
     * 添加redis存储的配置监听器
     */
    private void addRedisListener() {
        configMap.addListener(new EntryCreatedListener<String, String>() {
            @Override
            public void onCreated(EntryEvent<String, String> entryEvent) {
                dealRedisConfigChange(entryEvent.getKey(), entryEvent.getValue());
            }
        });
        configMap.addListener(new EntryUpdatedListener<String, String>() {
            @Override
            public void onUpdated(EntryEvent<String, String> entryEvent) {
                dealRedisConfigChange(entryEvent.getKey(), entryEvent.getValue());
            }
        });

    }

    /**
     * 收到redis存储的配置变化，进行通知
     *
     * @param key       配置变化的key
     * @param value     变化后的配置json
     */
    private void dealRedisConfigChange(String key, String value) {
        try {
            ObjectNode changeConfigNode = null;
            if (StringUtils.isNotEmpty(value)) {
                changeConfigNode = JsonUtil.createNode(value);
            }
            putNewConfig2CacheNode(key, changeConfigNode);
            notifyConfigChange(key, changeConfigNode);
        } catch (JsonProcessingException e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    @Override
    public ObjectNode getConfig(String key) {
        try {
            if (Objects.isNull(cacheConfig)) {
                LOGGER.error("no config exist in cache, can't find config for key:{}", key);
                return null;
            }
            // 2024-7-4添加,ip应用和overlay应用不允许在config.json配置,配置了也不会生效
            if (IP_ROUTE.equals(key) || OVERLAY.equals(key)) {
                return null;
            }
            // 系统配置
            if (MONGODB.equals(key) || ZABBIX_SENDER.equals(key) || DEVICES.equalsIgnoreCase(key)) {
                ObjectNode systemNode = (ObjectNode) cacheConfig.get(SYSTEM);
                return (ObjectNode) systemNode.get(key);
            }
            // 业务配置
            if (BUSINESS.equals(key)) {
                return (ObjectNode) cacheConfig.get(BUSINESS);
            }
            // 业务下应用的配置
            ObjectNode businessNode = (ObjectNode) cacheConfig.get(BUSINESS);
            if (Objects.isNull(businessNode)) {
                return null;
            }
            ObjectNode retNode = (ObjectNode) businessNode.get(key);
            return ConfigFileLoader.combine(key, retNode);
        } catch (Exception e) {
            LOGGER.error(String.format("failed to get config for key:%s", key), e);
        }
        return null;
    }

    @Override
    public void addConfigListener(String key, ConfigListener listener) {
        Set<ConfigListener> listeners = configListeners.computeIfAbsent(key, k -> new HashSet<>());
        listeners.add(listener);
    }

    @Override
    public void removeConfigListener(String key, ConfigListener listener) {
        Set<ConfigListener> listeners = configListeners.get(key);
        if (CollectionUtils.isNotEmpty(listeners)) {
            listeners.remove(listener);
        }
    }

    @Override
    public ControllerRole getControllerRole() {
        return role;
    }

    @Override
    public void onFileChange(File file) {
        LOGGER.info("file has been changed, reload it. filename={}", file.getName());
        if (file.getName().equals(FILE_NAME)) {
            ObjectNode newCfgNode = ConfigFileLoader.loadConfig(file);
            if (Objects.isNull(newCfgNode)) {
                LOGGER.error("load new config return null, file={}", file.getAbsolutePath());
                return;
            }
            compareAndNotify(newCfgNode);
        }
    }

    private void compareAndNotify(ObjectNode newCfgNode) {
        try {
            // 上一次内存的配置为空(正常情况不会为空)，通知所有注册的监听者
            if (Objects.isNull(cacheConfig)) {
                cacheConfig = newCfgNode;
                notifyAll(newCfgNode);
            } else {
                ObjectNode systemCache = (ObjectNode) cacheConfig.get(SYSTEM);
                ObjectNode systemNew = (ObjectNode) newCfgNode.get(SYSTEM);
                if (!systemNew.equals(systemCache)) {
                    compareAndNotifySystem(systemNew, systemCache);
                }
                //上一次内存中的配置不为空，对比新的配置和旧的配置，找到差异的部分后通知
                ObjectNode businessCache = (ObjectNode) cacheConfig.get(BUSINESS);
                ObjectNode businessNew = (ObjectNode) newCfgNode.get(BUSINESS);
                if (businessNew.equals(businessCache)) {
                    LOGGER.warn("config file changed, but business config not change, do not deal.");
                    cacheConfig = newCfgNode;
                    return;
                }
                Set<String> registerKeys = configListeners.keySet();
                if (CollectionUtils.isEmpty(registerKeys)) {
                    LOGGER.warn("no key register config listener, do not care the file change");
                    cacheConfig = newCfgNode;
                    return;
                }
                LOGGER.info("registed keys={}, ipRoute and overlay config change will be ignored", registerKeys);
                for (String key : registerKeys) {
                    if (key.equals(NETCONF_SYNC) || key.equals(DEVICES) ||
                            key.equals(IP_ROUTE) || key.equals(OVERLAY)) {
                        continue;
                    }
                    ObjectNode cacheCfg = (ObjectNode) businessCache.get(key);
                    ObjectNode newCfg = (ObjectNode) businessNew.get(key);
                    // 缓存和变化的配置都为null，不处理
                    if (Objects.isNull(cacheCfg) && Objects.isNull(newCfg)) {
                        continue;
                    }
                    // 缓存不为空，但是新的配置为空，代表删除了配置，通知一个null给应用
                    if (Objects.isNull(newCfg)) {
                        ObjectNode parent = ConfigFileLoader.combine(key, null);
                        notifyConfigChange(key, parent);
                        continue;
                    }
                    if (!newCfg.equals(cacheCfg)) {
                        ObjectNode parent = ConfigFileLoader.combine(key, newCfg);
                        notifyConfigChange(key, parent);
                    }
                }
                // business下的所有节点都比较完成，将新配置赋值给缓存的配置
                cacheConfig = newCfgNode;
            }
        } catch (Exception e) {
            LOGGER.error("handle config file change failed.", e);
        }
    }

    /**
     * 比较system部分内容，并进行通知，目前仅比较system下的devices配置
     *
     * @param systemNew     新的系统配置
     * @param systemCache   内存中的系统配置
     */
    private void compareAndNotifySystem(ObjectNode systemNew, ObjectNode systemCache) {
        ObjectNode devicesNodeNew = (ObjectNode) systemNew.get(DEVICES);
        ObjectNode devicesNodeCache = (ObjectNode) systemCache.get(DEVICES);
        if (devicesNodeNew.equals(devicesNodeCache)) {
            LOGGER.warn("system devices config not change, do nothing.");
            return;
        }
        devicesNodeNew.fieldNames().forEachRemaining(region -> {
            JsonNode regionCache =  devicesNodeCache.get(region);
            JsonNode regionNew =  devicesNodeNew.get(region);
            if (!regionNew.equals(regionCache)) {
                notifyRegion(JsonUtil.combineJsonNode(region, regionNew));
            }
        });
        systemCache.set(DEVICES, devicesNodeNew);
    }

    /**
     * 通知区域配置变化
     * @param changedRegion 变化的区域节点配置
     */
    private void notifyRegion(ObjectNode changedRegion) {
        Set<ConfigListener> listerners = configListeners.get(DEVICES);
        if (CollectionUtils.isNotEmpty(listerners)) {
            for (ConfigListener listener : listerners) {
                listener.onConfigChange(changedRegion);
            }
        } else {
            LOGGER.warn("no listener register for region: devices");
        }
    }

    /**
     * 通知所有订阅者，目前仅支持business下的一级key进行订阅
     *
     * @param cfgNode   配置信息
     */
    private void notifyAll(ObjectNode cfgNode) {
        ObjectNode businessNode = (ObjectNode) cfgNode.get(BUSINESS);
        for (String name : configListeners.keySet()) {
            if (name.equals(NETCONF_SYNC) || name.equals(DEVICES)) {
                continue;
            }
            ObjectNode other = (ObjectNode) businessNode.get(name);
            ObjectNode parent = ConfigFileLoader.combine(name, other);
            notifyConfigChange(name, parent);
        }
    }

    /**
     * 使用lisntener进行回调通知，如果注册了同一个key的listener有多个，则会顺序回调
     *
     * @param key       注册listener的key
     * @param config    变化的配置信息
     */
     private void notifyConfigChange(String key, ObjectNode config) {
         Set<ConfigListener> listeners = configListeners.get(key);
         if (CollectionUtils.isEmpty(listeners)) {
             LOGGER.warn("no config listener registed use key: {}", key);
         } else {
             for (ConfigListener listener : listeners) {
                 listener.onConfigChange(config);
             }
         }
         // 每个应用的配置变化都通知到中心控制器的netconf-sync应用，该应用会下发变化配置到区域控制器
         Set<ConfigListener> netconfSyncListeners = configListeners.get(NETCONF_SYNC);
         if (CollectionUtils.isNotEmpty(netconfSyncListeners)) {
             netconfSyncListeners.forEach(l -> l.onConfigChange(config));
         }
     }

    /**
     * 将区域控制器收到中心的配置变化放入本地缓存中
     *
     * @param appName       应用名称
     * @param appConfigNode 中心通知下来的最新的应用配置
     */
    private void putNewConfig2CacheNode(String appName, ObjectNode appConfigNode) {
        ObjectNode businessNode = (ObjectNode) cacheConfig.get(BUSINESS);
        if (Objects.isNull(businessNode)) {
            businessNode = JsonUtil.createNode();
            cacheConfig.set(BUSINESS, businessNode);
        }
        businessNode.set(appName, appConfigNode.get(appName));
    }

    /**
     * 区域控制器功能
     * 监听core层发生的netconf事件，此处主要是处理{@link org.onosproject.net.netconf.rpc.RpcRequest}
     * 消息中的EDIT_CONFIG配置下发请求.
     */
    private class NetconfEditConfigListener implements NetconfMessageEventListener {

         @Override
         public void post(NetconfMessageEvent event) {
            if (event.type() == NetconfMessageEvent.Type.EDIT_CONFIG) {
                RpcRequest request = (RpcRequest) event.subject();
                Map<String, String> editConfig = request.getContent();
                if (Objects.nonNull(editConfig) && !editConfig.isEmpty()) {
                    for (Map.Entry<String, String> entry : editConfig.entrySet()) {
                        LOGGER.info("netconf EDIT_CONFIG appName={}, config=\n{}", entry.getKey(), entry.getValue());
                        try {
                            if (COMMON.equals(entry.getKey())) {
                                configMap.put(COMMON, entry.getValue());
                                continue;
                            }
                            ObjectNode configNode = JsonUtil.createNode(entry.getValue());
                            putNewConfig2CacheNode(entry.getKey(), configNode);
                            notifyConfigChange(entry.getKey(), configNode);
                        } catch (JsonProcessingException e) {
                            LOGGER.error("json parse error", e);
                        }
                    }
                } else {
                    LOGGER.warn("netconf message event EDIT_CONFIG content is null or empty.");
                }
            }
         }
     }
}
