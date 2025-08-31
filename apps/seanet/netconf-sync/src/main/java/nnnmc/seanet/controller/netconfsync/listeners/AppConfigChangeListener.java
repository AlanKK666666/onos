package nnnmc.seanet.controller.netconfsync.listeners;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.netconf.NetconfMessageService;
import org.onosproject.net.netconf.rpc.NetconfRpcMessageFactory;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <pre>
 *  中心控制器监听
 *  应用配置信息变化监听器，接受平台的配置信息变化通知，然后将应用的配置通过netconf下发到区域控制器
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class AppConfigChangeListener implements ConfigListener {

    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(AppConfigChangeListener.class);

    private final NetconfMessageService netconfMessageService;

    private final DeviceService deviceService;

    public AppConfigChangeListener(NetconfMessageService netconfMessageService, DeviceService deviceService) {
        this.netconfMessageService = netconfMessageService;
        this.deviceService = deviceService;
    }


    @Override
    public void onConfigChange(ObjectNode changeConfig) {
        changeConfig.fieldNames().forEachRemaining(field -> {
            LOGGER.info("netconf client receive key={} config change", field);
            RpcRequest request = NetconfRpcMessageFactory.newEditConfigRequest(field, changeConfig.toPrettyString());
            for (Device device : deviceService.getAvailableDevices()) {
                if (DeviceUtil.isNetconf(device.id())) {
                    netconfMessageService.sendRpcRequest(device.id(), request);
                }
            }
        });
    }
}
