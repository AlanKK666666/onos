package nnnmc.seanet.multicast.cli;


import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.Ip6Address;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.DeviceId;

import java.util.Set;

/**
 * @author heyishuai
 * @since 2024/03/13 15:30
 * QuerySeaIdIpCommand
 */
@Service
@Command(scope = "onos", name = "multicast-seaId-ip-query", description = "query the specified seaId's ip list")
public class QuerySeaIdIpCommand extends AbstractShellCommand {

    @Option(name = "-s", aliases = "--seaId",
            description = "seaId to query, default littleNode seaId",
            required = false, multiValued = false)
    private String seaIdStr = AppConfig.getLittleProviderSeaId().toString();

    public static final String DONT_EXIST = "dont exist seaIdInfo for ";
    public static final String SEAID_INVALID = "seaId invalid";

    @Override
    protected void doExecute() {
        MulticastService multicastService = MulticastServiceImpl.getInstance();

        SeaId seaId = null;
        try {
            if (StringUtils.isNotBlank(seaIdStr)) {
                seaId = SeaId.valueOf(seaIdStr);
            }
        } catch (Exception e) {
            print("%s %s", SEAID_INVALID, seaIdStr);
            return;
        }

        Set<Ip6Address> ipSet = multicastService.getSeaIdIps(DeviceId.NONE, seaId);

        if (CollectionUtils.isEmpty(ipSet)) {
            print("%s %s", DONT_EXIST, seaIdStr);
            return;
        }

        for (Ip6Address ip6Address : ipSet) {
            print(" %s", ip6Address.toString());
        }
    }
}
