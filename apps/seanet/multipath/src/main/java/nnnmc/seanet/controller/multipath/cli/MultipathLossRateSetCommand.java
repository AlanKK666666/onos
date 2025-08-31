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
@Command(scope = "onos", name = "multipath-loss-rate-set", description = "set loss rate standard range")
public class MultipathLossRateSetCommand extends AbstractShellCommand {
    @Argument(index = 0, name = "lossRate", description = "loss rate value, eg: 3", required = true, multiValued = false)
    private String lossRate;

    @Override
    protected void doExecute() throws Exception {
        try {
            int number = Integer.parseInt(lossRate);
            if(number>100){
                print("add failed, loss rate must be an integer between in [0,100].");
                return;
            }
            MultipathDbService multipathDbService = MultipathDbService.getInstance();
            multipathDbService.setLossRate(number);
            print("set loss rate: %s success", multipathDbService.getLossRate());
        } catch (NumberFormatException e) {
            print("add failed, loss rate must be a positive integer.");
        }

    }
    
}
