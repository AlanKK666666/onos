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
 * DeviceInfoAddCommand
 */
@Service
@Command(scope = "onos", name = "device-info-add",
        description = "Add a info to a device. For example: device-info-add pof:0000000000000001 1 1000 50000 BJ")
public class DeviceInfoAddCommand extends AbstractRegionShellCommand {
    private static final String FMT = "%s device-info-add -type %s -upBandwidth %d -downBandwidth %d -province %s";
    @Argument(index = 0, name = "uri", description = "Device ID",
            required = true, multiValued = false)
    private String uri = null;

    @Argument(index = 1, name = "type", description = "type of the device,0:providerEdge,1:littleProvider",
            required = true)
    Integer type = null;

    @Argument(index = 2, name = "upBandwidth", description = "upBandwidth of the device,unit:Kbps",
            required = true)
    Integer upBandwidth = null;

    @Argument(index = 3, name = "downBandwidth", description = "downBandwidth of the device,unit:Kbps",
            required = true)
    Integer downBandwidth = null;

    @Argument(index = 4, name = "province", description = "The province of this device.",
            required = true)
    String province = null;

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
        doDeviceInfoAdd();
    }

    private void doDeviceInfoAdd() {
        DeviceId deviceId = DeviceId.deviceId(uri);
        DeviceInfoService deviceInfoService = get(DeviceInfoService.class);
        try {
            deviceInfoService.add(deviceId, type, upBandwidth, downBandwidth, province);
        } catch (Exception e) {
            print(e.getMessage());
        }
        print(FMT, uri, type, upBandwidth, downBandwidth, province);
    }

    private void doCenterExecute(Map<String, String> cliReplies) {
        if (MapUtils.isEmpty(cliReplies)) {
            //当前中心控制器下无区域控制器,直接进行数据入库
            doDeviceInfoAdd();
            return;
        }
        //区域返回的全成功，则进行数据入库
        if (regionSuccess(cliReplies)) {
            doDeviceInfoAdd();
        }
    }

    private boolean regionSuccess(Map<String, String> cliReplies) {
        long addRibFailCount = cliReplies.values()
                .stream()
                .filter(resp -> resp.contains("Exception"))
                .count();
        return addRibFailCount == 0;
    }
}
