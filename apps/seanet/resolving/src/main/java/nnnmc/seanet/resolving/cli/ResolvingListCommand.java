package nnnmc.seanet.resolving.cli;

import nnnmc.seanet.controller.api.ResolvingService;
import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.resolving.util.AppContextUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpAddress;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;

import java.util.List;

/**
 * @author puhaiyang
 * @since 2022/12/28 15:16
 * 测试使用，用于显示某个设备的解析结果
 */
@Service
@Command(scope = "onos", name = "resolving-list",
        description = "Resolving list. Example: resolving-list device:0000000000000003")
public class ResolvingListCommand extends AbstractShellCommand {
    @Argument(index = 0, name = "uri", description = "Device ID",
            required = false, multiValued = false)
    private String uri = null;


    @Override
    protected void doExecute() {
        ResolvingService resolvingService = get(ResolvingService.class);
        DeviceService deviceService = get(DeviceService.class);
        MastershipService mastershipService = get(MastershipService.class);

        if (StringUtils.isBlank(uri)) {
            print("uri is null.print all devices");
            Iterable<Device> availableDevices = deviceService.getAvailableDevices();
            availableDevices.forEach(device -> {
                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (AppContextUtil.isSameNode(master) && CheckDevice.checkP4(deviceId)) {
                    printResList(resolvingService, deviceId);
                }
            });
        } else {
            printResList(resolvingService, DeviceId.deviceId(uri));
        }
    }

    private void printResList(ResolvingService resolvingService, DeviceId deviceId) {
        print("-------Resolving Result------");
        print("-----------------------------");
        print("--->" + deviceId.toString());
        print("-----------------------------");
        List<IpAddress> ipAddressList = resolvingService.query(deviceId);
        ipAddressList.forEach(item -> print("--->ip:" + item.toString()));
        print("");
    }

}
