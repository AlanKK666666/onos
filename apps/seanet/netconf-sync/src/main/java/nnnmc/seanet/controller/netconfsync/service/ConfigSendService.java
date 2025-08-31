package nnnmc.seanet.controller.netconfsync.service;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.utils.json.JsonUtil;
import org.onosproject.cfg.ConfigService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.netconf.NetconfMessageService;
import org.onosproject.net.netconf.rpc.NetconfRpcMessageFactory;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * <pre>
 *  将中心控制器的config.json中的配置发送到区域控制器的服务类
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.1.0.0
 **/
public class ConfigSendService {

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigSendService.class);

    private final NetconfMessageService netconfMessageService;

    private final ConfigService configService;

    public ConfigSendService(NetconfMessageService netconfMessageService, ConfigService configService) {
        this.netconfMessageService = netconfMessageService;
        this.configService = configService;
    }

    /**
     * 中心控制器监听netconf设备上线后，发送config.json中的配置到区域控制器
     * common单独发送，其余app的配置，附带common发送
     *
     * @param deviceId  netconf设备ID
     */
    public void sendBusinessConfig2Region(DeviceId deviceId) {
        ObjectNode businessNode = configService.getConfig("business");
        if (Objects.isNull(businessNode)) {
            throw new IllegalArgumentException("business config json node is null.");
        }
        businessNode.fieldNames().forEachRemaining(key -> {
            LOGGER.info("region device online, send config, key={}", key);
            RpcRequest request;
            ObjectNode appOnly = (ObjectNode) businessNode.get(key);
            ObjectNode appNode = JsonUtil.combine(key, appOnly);
            request = NetconfRpcMessageFactory.newEditConfigRequest(key, appNode.toPrettyString());
            netconfMessageService.sendRpcRequest(deviceId, request);
        });
    }
}
