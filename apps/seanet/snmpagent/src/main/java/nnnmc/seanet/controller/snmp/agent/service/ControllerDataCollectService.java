package nnnmc.seanet.controller.snmp.agent.service;

import com.google.common.collect.Lists;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TableStatisticsEntry;

import java.util.Objects;

/**
 * 控制器数据采集服务
 *
 * @date 2023年3月16日
 * @author luliangwei
 */
public class ControllerDataCollectService {

    private final MastershipService mastershipService;

    private final DeviceService deviceService;

    private final DataCollectCacheService cacheService;


    private final NodeId local;


    public ControllerDataCollectService(MastershipService mastershipService,
                                        DeviceService deviceService,
                                        DataCollectCacheService cacheService,
                                        NodeId local) {
        this.mastershipService = mastershipService;
        this.deviceService = deviceService;
        this.cacheService = cacheService;
        this.local = local;
    }

    /**
     * 获取集群总的可用交换机数量
     *
     * @return  总的可用设备数量
     */
    public int getClusterDeviceCount() {
        return deviceService.getAvailableDeviceCount();
    }

    /**
     * 获取作为master节点上连接的可用交换机数量
     *
     * @return  master节点可用交换机数量
     */
    public int getMasterDeviceCount() {
        Iterable<Device> allDevices = deviceService.getAvailableDevices();
        int count=0;
        if (Objects.nonNull(allDevices)) {
            for (Device device : allDevices) {
                NodeId master = mastershipService.getMasterFor(device.id());
                if (Objects.equals(master, local)) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * 获取作为master节点连接的交换机上的流表总数
     * 所有可用交换机上的流表数之和
     *
     * @return  流表总数
     */
    public int getMasterTableCount() {
        Iterable<Device> allDevices = deviceService.getAvailableDevices();
        int count = 0;
        if (Objects.nonNull(allDevices)) {
            for (Device device : allDevices) {
                NodeId master = mastershipService.getMasterFor(device.id());
                if (Objects.equals(local, master)) {
                    int tableCount = cacheService.getFlowTableCount(device.id());
                    count += tableCount;
                }
            }
        }
        return count;
    }

    /**
     * 获取master节点可用交换机的所有表项总数
     *
     * @return  可用交换机表项数和
     */
    public int getMasterFlowRuleCount() {
        Iterable<Device> allDevices = deviceService.getAvailableDevices();
        int count = 0;
        if (Objects.nonNull(allDevices)) {
            for (Device device : allDevices) {
                NodeId master = mastershipService.getMasterFor(device.id());
                if (Objects.equals(local, master)) {
                    count += cacheService.getFlowRuleCount(device.id());
                }
            }
        }
        return count;
    }
}
