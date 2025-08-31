package nnnmc.seanet.controller.multipath.cli;

import nnnmc.seanet.controller.multipath.service.MultipathService;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;

import java.util.Map;

/**
 * <pre>
 *  查询中继设备列表命令行
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/18
 * @since SeaCentralCtl 1.4.0
 **/
@Service
@Command(scope = "onos", name = "multipath-relay-device-list", description = "list relay device.")
public class MultipathRelayDeviceListCommand extends AbstractShellCommand {

    @Override
    protected void doExecute() throws Exception {
        MultipathService multipathService = MultipathService.getInstance();
        Map<String, String> allRelayDevice = multipathService.getAllRelayDevice();
        for (Map.Entry<String, String> entry : allRelayDevice.entrySet()) {
            print("%s %s\n", entry.getKey(), entry.getValue());
        }
    }

}
