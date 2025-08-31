package nnnmc.seanet.controller.randomrate.cli;


import org.apache.karaf.shell.api.action.Argument;
import org.onosproject.cli.AbstractShellCommand;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.net.DeviceId;
import nnnmc.seanet.controller.randomrate.impl.RateConfig;
import nnnmc.seanet.controller.randomrate.service.RateAdminService;

import java.util.Objects;

/**
 * 新增拓扑权重配置命令
 */
@Service
@Command(scope = "onos", name = "rate-add", description = "configure random drop rate, the same deviceId will be overwritten.")
public class RateAddCommand extends AbstractShellCommand {

    @Argument(index = 0, name = "deviceId ",
            description = "Device that the random rate is associated with",
            required = true, multiValued = false)
    private String deviceId = null;

    @Argument(index = 1, name = "rate",
            description = "random drop rate that the device is associated with, 0 means not drop",
            required = true, multiValued = false)
    private String randomRate = null;

    @Argument(index = 2, name = "isRflag",
            description = "isRflag or not",
            required = true, multiValued = false)
    private boolean isRflag = false;

    @Override
    protected void doExecute() throws Exception {
        if (Objects.isNull(deviceId) || Objects.isNull(randomRate)) {
            print("error: deviceId and randomRate are required.");
        }
        try {
            RateAdminService rateAdminService = get(RateAdminService.class);
            rateAdminService.adminAdd(DeviceId.deviceId(deviceId), randomRate,isRflag);
        } catch (Exception e) {
            throw new Exception(e);
        }
        print(deviceId + RateConfig.EQUAL + randomRate);
    }
}
