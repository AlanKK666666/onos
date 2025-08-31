package nnnmc.seanet.controller.multipath.cli;

import nnnmc.seanet.controller.multipath.service.MultipathService;
import org.apache.commons.lang3.StringUtils;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.DeviceId;

/**
 * <pre>
 *  权重添加cli命令
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/5
 * @since SeaCentralCtl 1.4.0
 **/
@Service
@Command(scope = "onos", name = "multipath-device-relay-add", description = "add device relay node.")
public class MultipathDeviceRelayAddCommand extends AbstractShellCommand {

    @Argument(index = 0, name = "deviceId", description = "Device that the auxSeaId is associated with",
            required = true, multiValued = false)
    private String deviceId = null;

    @Argument(index = 1, name = "SEAID", description = "seaId that the device associated with",
            required = true, multiValued = false)
    private String SEAID = null;

    @Override
    protected void doExecute() throws Exception {
        if (StringUtils.isEmpty(SEAID) || StringUtils.isEmpty(deviceId)) {
            print("add failed, deviceId or seaId must no null.");
            return;
        }
        MultipathService multipathService = MultipathService.getInstance();
        boolean ret = multipathService.addRelayDevice(DeviceId.deviceId(deviceId), SEAID);
        if (ret) {
            print("add device relay info:%s success", SEAID);
        } else {
            print("add device relay info:%s failed", SEAID);
        }
    }
}
