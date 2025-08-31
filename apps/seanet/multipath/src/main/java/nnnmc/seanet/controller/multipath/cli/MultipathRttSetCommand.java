package nnnmc.seanet.controller.multipath.cli;

import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;

/**
 * @author fany
 * @since 2024/07/08
 **/
@Service
@Command(scope = "onos", name = "multipath-rtt-set", description = "set rtt standard range")
public class MultipathRttSetCommand extends AbstractShellCommand {
    @Argument(index = 0, name = "rtt", description = "rtt value, eg: 5", required = true, multiValued = false)
    private String rtt;

    @Override
    protected void doExecute() throws Exception {
        try {
            int number = Integer.parseInt(rtt);
            if (number < 0) {
                print("add failed, rtt must be a positive integer.");
                return;
            }
            MultipathDbService multipathDbService = MultipathDbService.getInstance();
            multipathDbService.setRtt(number);
            print("set rtt info: %s success", multipathDbService.getRtt());
        } catch (NumberFormatException e) {
            print("add failed, rtt must be a positive integer.");
        }
    }

}
