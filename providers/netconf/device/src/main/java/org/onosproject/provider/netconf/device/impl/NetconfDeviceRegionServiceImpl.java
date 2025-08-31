package org.onosproject.provider.netconf.device.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.Sets;
import nnnmc.seanet.utils.json.JsonUtil;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.util.ItemNotFoundException;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cluster.NodeId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.config.NetworkConfigRegistry;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.region.Region;
import org.onosproject.net.region.RegionAdminService;
import org.onosproject.net.region.RegionId;
import org.onosproject.netconf.config.NetconfDeviceConfig;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * <pre>
 *  netconf设备区域服务实现类,监听配置文件信息，创建区域信息，存储netconf设备配置信息
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
@Component(immediate = true, service = INetconfDeviceRegionService.class)
public class NetconfDeviceRegionServiceImpl implements INetconfDeviceRegionService{
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetconfDeviceRegionServiceImpl.class);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RegionAdminService regionAdminService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ConfigService configService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigRegistry cfgService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    /**
     * netconf 设备ID格式
     */
    private static final String NETCONF_DEVICE_ID_FMT = "netconf:%s:%s";
    /**
     * region 分割符
     */
    private static final String REGION_DELEMITER = "-";
    /**
     * 配置文件/opt/ctl_config/public/config.json中对应配置项的key
     */
    private static final String CONFIG_KEY = "devices";
    /**
     * 配置存储的key
     */
    private static final String SUBJECT_CLASS_KEY = "devices";
    /**
     * 配置信息变化监听器
     */
    private final ConfigListener configListener = new ConfigChangeListener();

    @Activate
    public void activate(ComponentContext context){
        configService.addConfigListener(CONFIG_KEY, configListener);
        ObjectNode devicesNode = configService.getConfig(CONFIG_KEY);
        if (Objects.nonNull(devicesNode)) {
            Set<String> currentRegions = new HashSet<>();
            devicesNode.fieldNames().forEachRemaining(currentRegions::add);
            removeUnusedRegion(currentRegions);
            devicesNode.fieldNames().forEachRemaining(region -> {
                JsonNode regionNode = devicesNode.path(region);
                addNetconfDeviceRegion(region, regionNode);
            });
        } else {
            LOGGER.warn("no netconf device  configured. remove all exist netconf device config.");
            removeUnusedRegion(new HashSet<>());
        }
        LOGGER.info("start active netconf device region service.");
    }


    @Deactivate
    public void deactivate() {
        configService.removeConfigListener(CONFIG_KEY, configListener);
    }

    @Modified
    public void modified(ComponentContext context) {

    }

    /**
     * 删除配置文件中不存在的区域信息,同时会删除该区域下的netconf设备配置
     * PS :只要不是config.json中配置的区域,都会被删除
     *
     * @param currentRegions    当前配置文件中有的区域
     */
    private void removeUnusedRegion(Set<String> currentRegions) {
        Set<Region> existRegions = regionAdminService.getRegions();
        for (Region region : existRegions) {
            if (!currentRegions.contains(region.name())) {
                LOGGER.info("region :{} not confiured in config.json, remove it ", region.name());
                Set<DeviceId> removeDeviceIds = regionAdminService.getRegionDevices(region.id());
                regionAdminService.removeRegion(region.id());
                for (DeviceId devId : removeDeviceIds) {
                    cfgService.removeConfig(SUBJECT_CLASS_KEY, devId, NetconfDeviceConfig.CONFIG_KEY);
                    cfgService.removeConfig(SUBJECT_CLASS_KEY, devId, "basic");
                }
            }
        }
    }

    /**
     * 根据配置文件信息，添加netconf设备配置，并创建区域信息，将设备加入对应区域
     *
     * @param regionName    区域名称
     * @param regionNode    区域配置json信息
     */
    private void addNetconfDeviceRegion(String regionName, JsonNode regionNode) {
        Iterator<JsonNode> iter = regionNode.elements();
        Set<DeviceId> deviceIds = new HashSet<>();
        while(iter.hasNext()) {
            JsonNode deviceNode = iter.next();
            if(deviceNode.isNull()||deviceNode.isEmpty()){
                continue;
            }
            DeviceId deviceId = DeviceId.deviceId(String.format(NETCONF_DEVICE_ID_FMT,
                    deviceNode.get(NetconfDeviceConfig.IP).asText(),
                    deviceNode.get(NetconfDeviceConfig.PORT).asInt()));
            cfgService.applyConfig(SUBJECT_CLASS_KEY, deviceId, NetconfDeviceConfig.CONFIG_KEY, deviceNode);
            cfgService.applyConfig(SUBJECT_CLASS_KEY, deviceId, "basic", basicDriverNode());
            deviceIds.add(deviceId);
        }
        String[] vals = regionName.split(REGION_DELEMITER);
        if(!deviceIds.isEmpty()){
            createRegion(regionName, vals[1], deviceIds);
        }
    }

    /**
     * 创建一个netconf驱动节点
     *
     * @return  jsonNode
     */
    private JsonNode basicDriverNode() {
        ObjectNode node = JsonUtil.createNode();
        node.put("driver", "netconf");
        return node;
    }
    /**
     * 创建region并且添加设备到区域中，如果区域存在，则仅更新区域中的设备ID
     *
     * @param regionName        区域名称
     * @param id                区域ID
     * @param deviceIds         区域所属的设备
     */
    private void createRegion(String regionName, String id, Set<DeviceId> deviceIds) {
        List<Set<NodeId>> masterNodeIds = new ArrayList<>();
        RegionId regionId = RegionId.regionId(id);
        Region region = null;
        try {
            region = regionAdminService.getRegion(regionId);
        } catch (ItemNotFoundException e) {
            LOGGER.warn("region {} not exist, create new region.", regionName);
            region = regionAdminService.createRegion(regionId, regionName, Region.Type.LOGICAL_GROUP, masterNodeIds);
        }
        Set<DeviceId> existDeviceIds = regionAdminService.getRegionDevices(regionId);
        Set<DeviceId> diff = Sets.difference(existDeviceIds, deviceIds);
        if (CollectionUtils.isNotEmpty(diff)) {
            LOGGER.warn("remove region {} devices {}, and remove all this device netcfg.", regionName, diff);
            regionAdminService.removeDevices(regionId, diff);
            diff.forEach(deviceId -> {
                cfgService.removeConfig(SUBJECT_CLASS_KEY, deviceId, NetconfDeviceConfig.CONFIG_KEY);
                cfgService.removeConfig(SUBJECT_CLASS_KEY, deviceId, "basic");
            });
        }
        regionAdminService.addDevices(region.id(), deviceIds);
    }


    @Override
    public boolean isDeviceRegionAlive(DeviceId deviceId) {
        Region region = regionAdminService.getRegionForDevice(deviceId);
        if (Objects.isNull(region)) {
            LOGGER.warn("device:{} region not exist, represents region is not alive", deviceId);
            return false;
        }
        Set<DeviceId> devIds = regionAdminService.getRegionDevices(region.id());
        for (DeviceId devId : devIds) {
            if (deviceService.isAvailable(devId)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isRegionAlive(RegionId regionId) {
        Set<DeviceId> devIds = regionAdminService.getRegionDevices(regionId);
        for (DeviceId deviceId : devIds) {
            if (deviceService.isAvailable(deviceId)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public DeviceId getRegionFirstDevice(RegionId regionId) {
        Set<DeviceId> devIds = regionAdminService.getRegionDevices(regionId);
        for (DeviceId deviceId : devIds) {
            NetconfDeviceConfig config = cfgService.getConfig(deviceId, NetconfDeviceConfig.class);
            if (config.role() == NetconfDeviceConfig.NetconfDeviceRole.FIRST) {
                return deviceId;
            }
        }
        return null;
    }

    @Override
    public boolean isDeviceInRegion(DeviceId deviceId) {
        Region region = regionAdminService.getRegionForDevice(deviceId);
        return Objects.nonNull(region);
    }

    /**
     * 监听配置文件变化
     */
    private class ConfigChangeListener implements ConfigListener {

        @Override
        public void onConfigChange(ObjectNode changeConfig) {
            Set<String> currentRegions = new HashSet<>();
            changeConfig.fieldNames().forEachRemaining(currentRegions::add);
            removeUnusedRegion(currentRegions);
            changeConfig.fieldNames().forEachRemaining(region -> {
                addNetconfDeviceRegion(region, changeConfig.path(region));
            });
        }
    }
}
