package nnnmc.seanet.tempflowrule.listener;

import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.tempflowrule.util.AppContextUtil;
import org.apache.commons.collections.CollectionUtils;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;

/**
 * @author puhaiyang
 * @since 2022/12/2 16:14
 * InternalInterfaceListener
 */
public class InternalInterfaceListener implements InterfaceListener {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final ExecutorService executor;
    private final MastershipService mastershipService;
    private final InterfaceService interfaceService;

    public InternalInterfaceListener(ExecutorService executor, MastershipService mastershipService, PacketService packetService, FlowRuleService flowRuleService, InterfaceService interfaceService) {
        this.executor = executor;
        this.mastershipService = mastershipService;
        this.interfaceService = interfaceService;
    }

    /**
     * 实现目标： P4交换机设备interf更新，若IP-this未被更新，则无需处理；若IP-this被更新了，需要将更新信息存下来，并且向解析系统注销旧的IP-this，注册新的IP-this
     */
    @Override
    public void event(InterfaceEvent event) {
        executor.execute(() -> {
            DeviceId deviceId = event.subject().connectPoint().deviceId();
        });
    }
}
