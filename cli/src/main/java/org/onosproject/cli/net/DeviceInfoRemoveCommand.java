package org.onosproject.cli.net;


import org.apache.commons.collections.MapUtils;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cfg.ControllerRole;
import org.onosproject.cli.AbstractRegionShellCommand;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceInfoService;

import java.util.Map;

/**
 * @author puhaiyang
 * @since 2023/11/9 16:12
 * DeviceInfoRemoveCommand
 */
@Service
@Command(scope = "onos", name = "device-info-remove",
        description = "Delete info to device. For example: device-info-remove pof:0000000000000001")
public class DeviceInfoRemoveCommand extends AbstractRegionShellCommand {
    private static final String FMT = "%s device-info-remove ";

    @Argument(index = 0, name = "uri", description = "Device ID",
            required = true, multiValued = false)
    private String uri = null;

    @Override
    protected void doExecute() {
        ConfigService configService = get(ConfigService.class);
        if (configService.getControllerRole() == ControllerRole.CENTER_CONTROLLER) {
            //当前是中心控制器
            doCenterExecute(getCliReplies());
        } else {
            //当前是区域控制器
            doRegionExecute();
        }
    }

    private void doRegionExecute() {
        doDeviceInfoRemove();
    }

    private void doDeviceInfoRemove() {
        DeviceId deviceId = DeviceId.deviceId(uri);
        DeviceInfoService deviceInfoService = get(DeviceInfoService.class);
        try {
            deviceInfoService.remove(deviceId);
        } catch (IllegalArgumentException e) {
            print(e.getMessage());
            return;
        }
        print(FMT, uri);
    }

    private void doCenterExecute(Map<String, String> cliReplies) {
        if (MapUtils.isEmpty(cliReplies)) {
            //当前中心控制器下无区域控制器,直接进行数据入库
            doDeviceInfoRemove();
        }
        //区域返回的全成功，则进行数据入库
        if (regionSuccess(cliReplies)) {
            doDeviceInfoRemove();
        }
    }

    private boolean regionSuccess(Map<String, String> cliReplies) {
        return true;
    }

}