package nnnmc.seanet.stealth.device;


import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.DeviceId;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;



/**
 *
 * 设备接口上线或者下线处理, 默认不需要特殊处理，在查询回来以后会自动处理是否注销或者注册
 *
 * @author liqiang
 * @date 2023/11/22
 *
 *
 **/

public class StealthInterfaceListener implements InterfaceListener {

    public final Logger log = LoggerFactory.getLogger(getClass());

    private  final MastershipService mastershipService;
    private final NodeId local;
    private final TaskExecuteService taskExecuteService;

    public StealthInterfaceListener(
            MastershipService mastershipService,
            NodeId local,
            TaskExecuteService taskExecuteService
    ){
        this.mastershipService =mastershipService;
        this.local =local;
        this.taskExecuteService =taskExecuteService;
    }

    @Override
    public void event(InterfaceEvent event) {
        DeviceId deviceId = event.subject().connectPoint().deviceId();
        log.debug("async interface event :{} device:{} ",
                event.type(),
                deviceId
        );
        taskExecuteService.schedule(
                new StealthInterfaceEventTask(mastershipService,local, event)
        );
    }
}
