package nnnmc.seanet.controller.multipath.cli;

import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;

/**
 * @author fany
 * @since 2024/07/08
 **/
@Service
@Command(scope = "onos", name = "multipath-loss-rate-get", description = "get loss rate value")
public class MultipathLossRateGetCommand extends AbstractShellCommand {

    @Override
    protected void doExecute() throws Exception {
        MultipathDbService multipathDbService = MultipathDbService.getInstance();
        int lossRate = multipathDbService.getLossRate() < 0 ? AppConfig.getLossRateStandard() : multipathDbService.getLossRate();
        print("loss rate is: %s success", lossRate);
    }

}
