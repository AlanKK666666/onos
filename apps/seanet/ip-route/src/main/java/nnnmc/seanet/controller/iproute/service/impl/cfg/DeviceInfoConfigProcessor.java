package nnnmc.seanet.controller.iproute.service.impl.cfg;

import com.fasterxml.jackson.core.type.TypeReference;
import nnnmc.seanet.controller.iproute.bean.cfg.CfgUptResult;
import nnnmc.seanet.controller.iproute.bean.cfg.DeviceInfoCfg;
import org.apache.commons.collections.CollectionUtils;
import org.onosproject.net.DeviceId;
import org.onosproject.net.config.basics.DeviceInfoConfig;
import org.onosproject.net.device.DeviceInfoService;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author puhaiyang
 * @since 2024/2/4 13:45
 * DeviceInfoConfigProcessor
 */
@Deprecated
public class DeviceInfoConfigProcessor extends BaseConfigProcessor<DeviceInfoCfg, Map<DeviceId, DeviceInfoConfig>> {
    private final DeviceInfoService deviceInfoService;

    public DeviceInfoConfigProcessor(DeviceInfoService deviceInfoService) {
        this.deviceInfoService = deviceInfoService;
    }

    @Override
    protected TypeReference<List<DeviceInfoCfg>> getTypeReference() {
        return new TypeReference<>() {
        };
    }

    @Override
    protected void clearConfig() {
        Map<DeviceId, DeviceInfoConfig> deviceInfos = deviceInfoService.getDeviceInfos();
        log.info("found deviceInfos, size={}", deviceInfos.size());
        for (DeviceId deviceId : deviceInfos.keySet()) {
            log.info("remove deviceInfo,deviceId={},cfg={}", deviceId.toString(), deviceInfos.get(deviceId));
            deviceInfoService.remove(deviceId);
        }
    }

    @Override
    protected void processAddList(List<DeviceInfoCfg> addList) {
        // add or update
        addOrUpdateCfg(addList, "add");
    }

    private void addOrUpdateCfg(List<DeviceInfoCfg> cfgList, String cmd) {
        cfgList.forEach(devInfoCfg -> {
            try {
                log.debug(cmd + " cfg={}", devInfoCfg);
                DeviceId deviceId = DeviceId.deviceId(devInfoCfg.getDeviceId());
                deviceInfoService.add(deviceId, devInfoCfg.getNodeType(), devInfoCfg.getUpBandwidth(), devInfoCfg.getDownBandwidth(), devInfoCfg.getProvince());
            } catch (Exception e) {
                log.error(cmd + " deviceInfo fail,devInfoCfg={},err={}", devInfoCfg.toString(), e.getMessage());
            }
        });
    }

    @Override
    protected void processUpdateList(List<DeviceInfoCfg> updateList) {
        addOrUpdateCfg(updateList, "update");
    }

    @Override
    protected void processDeleteList(List<Map<DeviceId, DeviceInfoConfig>> deleteList) {
        if (CollectionUtils.isNotEmpty(deleteList)) {
            Map<DeviceId, DeviceInfoConfig> delDeviceInfoMap = deleteList.get(0);
            delDeviceInfoMap.forEach((k, v) -> {
                log.info("delete deviceInfoConfig,k={},v={}", k, v);
                deviceInfoService.remove(k);
            });
        }
    }


    @Override
    protected CfgUptResult<DeviceInfoCfg, Map<DeviceId, DeviceInfoConfig>> getCfgUptResult(List<DeviceInfoCfg> cfgList) {
        CfgUptResult<DeviceInfoCfg, Map<DeviceId, DeviceInfoConfig>> cfgUptResult = new CfgUptResult<>();
        Map<DeviceId, DeviceInfoConfig> existDeviceInfos = deviceInfoService.getDeviceInfos();
        if (existDeviceInfos.isEmpty()) {
            // 原配置文件为空，则本次全是新增的
            cfgUptResult.setAddList(cfgList);
            return cfgUptResult;
        }
        Set<DeviceId> existDeviceIds = existDeviceInfos.keySet();
        for (DeviceInfoCfg deviceInfoCfg : cfgList) {
            if (existDeviceIds.contains(DeviceId.deviceId(deviceInfoCfg.getDeviceId()))) {
                // 原配置文件存在此记录，视为更新
                cfgUptResult.getUpdateList().add(deviceInfoCfg);
            } else {
                // 原配置文件不存在此记录，视为新增
                cfgUptResult.getAddList().add(deviceInfoCfg);
            }
        }
        Set<DeviceId> cfgDeviceIds = cfgList.stream().map(cfg -> DeviceId.deviceId(cfg.getDeviceId())).collect(Collectors.toSet());
        existDeviceIds.removeAll(cfgDeviceIds);
        // 原配置列表与当前配置列表key作差集，结果为应删除的数据
        cfgUptResult.getDeleteList().add(existDeviceInfos);

        return cfgUptResult;
    }
}
