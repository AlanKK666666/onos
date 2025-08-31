package nnnmc.seanet.controller.iproute.cli.rib;


import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.cli.CenterRegionShellCommand;
import nnnmc.seanet.controller.iproute.service.RibService;
import org.apache.commons.lang3.StringUtils;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.DeviceId;

import java.util.Map;

/**
 * <pre>
 * RibDelCommand
 * </pre>
 *
 * @author puhaiyang
 * @date 2023/11/21 18:55
 * @since SeaCentralCtl 1.4.0
 */
@Service
@Command(scope = "onos", name = "rib-del",
        description = "Delete a route to device. For example: rib-del pof:0000000000000001 10.100.0.0/24 10.100.0.1")
public class RibDelCommand extends CenterRegionShellCommand {
    private static final String FMT = "%s route del -net %s gw %s";

    protected RibService ribService;

    @Argument(index = 0, name = "uri", description = "Device ID",
            required = true, multiValued = false)
    String uri = null;

    @Argument(index = 1, name = "prefix", description = "IP prefix of the route",
            required = true)
    String prefixString = null;

    @Argument(index = 2, name = "nextHop", description = "IP address of the next hop",
            required = false)
    String nextHopString = null;

    @Override
    protected void doRegionExecute() {
        localCmdExecute();
    }

    private void localCmdExecute() {
        initServiceIfNull();
        DeviceId deviceId = DeviceId.deviceId(uri);
        IpPrefix prefix = IpPrefix.valueOf(prefixString);

        IpAddress nextHop = null;
        if (StringUtils.isNotBlank(nextHopString)) {
            nextHop = IpAddress.valueOf(nextHopString);
        }
        ribService.del(new RibEntry(deviceId, RibEntry.Source.STATIC, prefix, nextHop));

        print(FMT, uri, prefixString, nextHopString);
    }

    @Override
    protected void doCenterExecute(Map<String, String> cliReplies) {
        localCmdExecute();
    }

    private void initServiceIfNull() {
        if (ribService == null) {
            ribService = get(RibService.class);
        }
    }
}