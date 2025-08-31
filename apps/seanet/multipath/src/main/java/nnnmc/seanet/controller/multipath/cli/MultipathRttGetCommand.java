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
@Command(scope = "onos", name = "multipath-rtt-get", description = "get rtt value")
public class MultipathRttGetCommand extends AbstractShellCommand {

    @Override
    protected void doExecute() throws Exception {
        MultipathDbService multipathDbService = MultipathDbService.getInstance();
        int rtt = multipathDbService.getRtt() < 0 ? AppConfig.getRttStandard() : multipathDbService.getRtt();
        print("rtt is: %s success", rtt);
    }

}
