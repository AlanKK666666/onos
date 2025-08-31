package nnnmc.seanet.controller.randomrate.cli;

import nnnmc.seanet.controller.randomrate.impl.RateConfig;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import nnnmc.seanet.controller.randomrate.service.RateAdminService;
import nnnmc.seanet.controller.randomrate.RateEntry;


import java.util.Map;
import java.util.Objects;

@Service
@Command(scope = "onos", name = "rate-list", description = "query device random drop rate.")
public class RateQueryCommand extends AbstractShellCommand {

//    @Argument(index = 0, name = "deviceId", description = "Device that the random drop rate is associated with",
//            required = false, multiValued = false)
//    private String deviceId = null;

    @Override
    protected void doExecute() throws Exception {
        RateAdminService rateAdminService = get(RateAdminService.class);
        Map<DeviceId, RateEntry> rateMap = rateAdminService.adminList();
        for (Map.Entry<DeviceId, RateEntry> entry : rateMap.entrySet()) {
            print(entry.getKey() + RateConfig.EQUAL + entry.getValue().getRate() + RateConfig.COMMA + "isRlag" + RateConfig.EQUAL + entry.getValue().isRflag());
        }
    }
}
