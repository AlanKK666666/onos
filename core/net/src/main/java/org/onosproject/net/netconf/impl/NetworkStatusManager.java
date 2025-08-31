package org.onosproject.net.netconf.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.ImmutableMap;
import nnnmc.seanet.utils.json.JsonUtil;
import org.apache.commons.lang3.StringUtils;
import org.onosproject.db.IKeyValueStore;
import org.onosproject.net.DeviceId;
import org.onosproject.net.netconf.NetworkStatusService;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <pre>
 *  网络状态管理实现类
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.0.0.0
 **/
@Component(immediate = true, service = NetworkStatusService.class)
public class NetworkStatusManager implements NetworkStatusService{
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetworkStatusManager.class);

    private static Map<DeviceId, ObjectNode> pofDeviceMap = new ConcurrentHashMap<>();

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IKeyValueStore keyValueStore;

    @Activate
    public void activate() {

        LOGGER.info("netconf network status manager started.");
    }

    @Deactivate
    public void deactivate() {

        LOGGER.info("netconf network status manager stoped.");

    }


    @Override
    public void addOrUpdatePofDeviceInfo(String pofDeviceInfoJsonStr) {
        if (StringUtils.isEmpty(pofDeviceInfoJsonStr)) {
            throw new IllegalArgumentException("pof device info json string is empty.");
        }
        try {
            ObjectNode pofDevice = JsonUtil.createNode(pofDeviceInfoJsonStr);
            DeviceId deviceId = DeviceId.deviceId(String.valueOf(pofDevice.get("id")).replaceAll("\"",""));
            pofDeviceMap.put(deviceId, pofDevice);
            // 是否需要持久化存储到mongo
        } catch (JsonProcessingException e) {
            LOGGER.error("parse pof device info json error", e);
        }
    }

    @Override
    public ObjectNode getPofDeviceInfo(DeviceId deviceId) {
        return pofDeviceMap.get(deviceId);
    }

    @Override
    public Map<DeviceId, ObjectNode> getPofDeviceInfo() {
        return ImmutableMap.copyOf(pofDeviceMap);
    }
}
