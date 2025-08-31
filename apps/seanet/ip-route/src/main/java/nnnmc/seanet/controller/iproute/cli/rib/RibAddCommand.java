package nnnmc.seanet.controller.iproute.cli.rib;

import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.cli.CenterRegionShellCommand;
import nnnmc.seanet.controller.iproute.service.RibService;
import org.apache.commons.collections.MapUtils;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.DeviceId;

import java.util.Map;

/**
 * @author puhaiyang
 * @since 2023/11/9 16:12
 * RibAddCommand
 */
@Service
@Command(scope = "onos", name = "rib-add",
        description = "Add a route to a device. For example: rib-add pof:0000000000000001 10.100.0.0/24 10.100.0.1")
public class RibAddCommand extends CenterRegionShellCommand {
    private static final String FMT = "%s route add -net %s gw %s";

    protected RibService ribService;

    @Argument(index = 0, name = "uri", description = "Device ID",
            required = true, multiValued = false)
    String uri = null;

    @Argument(index = 1, name = "prefix", description = "IP prefix of the route",
            required = true)
    String prefixString = null;

    @Argument(index = 2, name = "nextHop", description = "IP address of the next hop",
            required = true)
    String nextHopString = null;

    @Override
    protected void doRegionExecute() {
        initServiceIfNull();
        try {
            ribService.addWithCheck(uri, prefixString, nextHopString);
            print(FMT, uri, prefixString, nextHopString);
        } catch (Exception e) {
            print("add rib fail," + e.getMessage());
        }
    }

    private void initServiceIfNull() {
        if (ribService == null) {
            ribService = get(RibService.class);
        }
    }

    @Override
    protected void doCenterExecute(Map<String, String> cliReplies) {
        initServiceIfNull();
        if (MapUtils.isEmpty(cliReplies)) {
            //当前中心控制器下无区域控制器,直接在当前节点新增
            doRegionExecute();
            return;
        }
        //区域返回的数据中有一个成功，则进行数据入库
        if (regionSuccess(cliReplies)) {
            doAdd(ribService);
        } else {
            print("regionController fail,infos:");
            cliReplies.forEach((k, v) -> {
                print("deviceId=" + k);
                print("info=" + v);
            });
        }
    }

    /**
     * 将数据入库
     *
     * @param ribService ribService
     */
    private void doAdd(RibService ribService) {
        DeviceId deviceId = DeviceId.deviceId(uri);
        IpPrefix prefix = IpPrefix.valueOf(prefixString);
        IpAddress nextHop = IpAddress.valueOf(nextHopString);
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, prefix, nextHop);
        ribService.add(ribEntry);
        print(FMT, uri, prefixString, nextHopString);
    }

    private boolean regionSuccess(Map<String, String> cliReplies) {
        int size = cliReplies.size();
        long addRibFailCount = cliReplies.values()
                .stream()
                .filter(resp -> resp.contains("add rib fail"))
                .count();
        //添加失败的数量不等于传人的数量，则代表成功
        return addRibFailCount != size;
    }

}
