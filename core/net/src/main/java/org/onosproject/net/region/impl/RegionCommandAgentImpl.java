package org.onosproject.net.region.impl;

import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.region.IRegionCommandAgent;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * <pre>
 *  区域cli代理实现类
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.1.0.0
 **/
@Component(immediate = true, service = IRegionCommandAgent.class)
public class RegionCommandAgentImpl extends AbstractCommandAgent implements IRegionCommandAgent {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(RegionCommandAgentImpl.class);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    /**
     * cli超时默认时间
     */
    private static final int CLI_CONNECT_IDEL_TIMEOUT_DEFAULT = 10;
    /**
     * CLI 连接区域控制器命令行默认超时时间
     */
    private static final int CLI_CONNECT_TIMEOUT_DEFAULT = 10;

    @Activate
    public void activate() {
        cliConnectionIdelTimeout = CLI_CONNECT_IDEL_TIMEOUT_DEFAULT;
        cliConnectionTimeout = CLI_CONNECT_TIMEOUT_DEFAULT;
        LOGGER.info("region command agent started.");
    }

    @Deactivate
    public void deactivate() {
        LOGGER.info("region command agent stopped.");
    }

    @Override
    public Map<String, String> executeRemote(String command) throws Exception {
        Map<String, String> result = new HashMap<>();
        for (Device device : deviceService.getAvailableDevices()) {
            if (isNetconfDevice(device.id()) && deviceService.isAvailable(device.id())) {
                try {
                    String response = executeCmd(device.id(), command);
                    result.put(device.id().toString(), response);
                } catch (IOException e) {
                    LOGGER.error("execute remote CLI for device {} failed, cmd={}", device.id(), command);
                    result.put(device.id().toString(), "");
                }
            }
        }
        return result;
    }

    /**
     * 判断是不是netconf设备
     * @param deviceId  设备ID
     * @return  netconf设备
     */
    private boolean isNetconfDevice(DeviceId deviceId) {
        return deviceId.toString().startsWith("netconf");
    }
}
