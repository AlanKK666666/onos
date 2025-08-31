package nnnmc.seanet.multicast.listener;

import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.utils.ClusterHelper;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipInfo;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Optional;

/**
 * 设备MastershipListener，用于监听设备Master变更，处理集群模式时设备下线实际事件
 *
 * @author : heyishuai
 * @since : 2024/8/27 14:20
 */
public class InternalMasterChangeListener implements MastershipListener {
    private static final Logger log = LoggerFactory.getLogger(InternalMasterChangeListener.class);

    private DeviceService deviceService;
    private TaskExecuteService taskExecuteService;
    private MulticastService multicastService;

    private InternalMasterChangeListener() {
    }

    public InternalMasterChangeListener(DeviceService deviceService, TaskExecuteService taskExecuteService, MulticastService multicastService) {
        this.deviceService = deviceService;
        this.taskExecuteService = taskExecuteService;
        this.multicastService = multicastService;
    }


    @Override
    public void event(MastershipEvent event) {
        DeviceId deviceId = event.subject();

        MastershipInfo mastershipInfo = event.mastershipInfo();
        if (Objects.isNull(mastershipInfo)) {
            log.warn("{} mastershipInfo is null", deviceId);
            return;
        }
        processMasterChange(deviceId, mastershipInfo);
    }

    private void processMasterChange(DeviceId deviceId, MastershipInfo mastershipInfo) {
        Optional<NodeId> masterOpt = mastershipInfo.master();
        if (masterOpt.isPresent()) {
            log.info("{} master change to {}", deviceId, masterOpt.get());
            return;
        }
        if (ClusterHelper.isSingleNode()) {
            log.info("{} current is singleNode, ignore", deviceId);
            return;
        }
        boolean available = deviceService.isAvailable(deviceId);
        log.warn("{} dont have any master, available:{}", deviceId, available);
        if (available) {
            return;
        }
        taskExecuteService.schedule(() -> multicastService.updateDevice(deviceId, false));
    }
}
