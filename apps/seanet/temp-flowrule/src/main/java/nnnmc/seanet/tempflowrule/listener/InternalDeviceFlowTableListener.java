package nnnmc.seanet.tempflowrule.listener;

import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.tempflowrule.initial.PopTableInitial;
import nnnmc.seanet.tempflowrule.util.AppContextUtil;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.ExecutorService;

import static org.onosproject.net.flow.DeviceFlowTableEvent.Type.ACTIVED;

/**
 * @author puhaiyang
 * @since 2022/12/1 21:35
 * InternalDeviceFlowTableListener
 */
public class InternalDeviceFlowTableListener implements DeviceFlowTableListener {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final ExecutorService executor;
    private final MastershipService mastershipService;
    private final InterfaceService interfaceService;
    private final PopTableInitial popTableInitial;

    public InternalDeviceFlowTableListener(ExecutorService executor, MastershipService mastershipService, InterfaceService interfaceService,
                                           PacketService packetService, FlowRuleService flowRuleService, PopTableInitial popTableInitial) {
        this.executor = executor;
        this.mastershipService = mastershipService;
        this.interfaceService = interfaceService;
        this.popTableInitial = popTableInitial;
    }

    @Override
    public void event(DeviceFlowTableEvent event) {
        DeviceId deviceId = event.subject();
        log.info("DeviceFlowTableEvent : event={},  event.type()={}.", event.subject(), event.type());
        if (event.type() == ACTIVED) {
            executor.execute(() -> deviceActivedProcess(deviceId, popTableInitial));
        }
    }


    /**
     * 设备就绪处理<br>
     */
    public void deviceActivedProcess(DeviceId deviceId, PopTableInitial popTableInitial) {
        NodeId master = mastershipService.getMasterFor(deviceId);
        if (AppContextUtil.isSameNode(master) && CheckDevice.checkPof(deviceId)) {
            //就绪下发指令块
            popTableInitial.initInstructionBlock(deviceId);
        }
    }


    /**
     * 拥有ipv6的地址
     *
     * @param ipAddressList ipAddressList
     */
    private boolean hasIpv6Address(List<InterfaceIpAddress> ipAddressList) {
        return ipAddressList.stream().anyMatch(interfaceIpAddress -> interfaceIpAddress.ipAddress().isIp6());
    }
}
