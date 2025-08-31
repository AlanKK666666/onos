package nnnmc.seanet.resolving.listener;

import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.resolving.service.DeviceResolvingActions;
import nnnmc.seanet.resolving.service.impl.P4DeviceResolvingActions;
import nnnmc.seanet.resolving.util.AppContextUtil;
import nnnmc.seanet.resolving.util.DeviceUtil;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
    private final DeviceResolvingActions deviceresolvingActions;

    public InternalDeviceFlowTableListener(ExecutorService executor, MastershipService mastershipService, InterfaceService interfaceService, PacketService packetService, FlowRuleService flowRuleService) {
        this.executor = executor;
        this.mastershipService = mastershipService;
        this.interfaceService = interfaceService;
        //actions
        deviceresolvingActions = new P4DeviceResolvingActions(packetService, flowRuleService);
    }

    @Override
    public void event(DeviceFlowTableEvent event) {
        DeviceId deviceId = event.subject();
        log.debug("DeviceFlowTableEvent : event={},  event.type()={}.", event.subject(), event.type());
        if (event.type() == ACTIVED) {
            executor.execute(() -> deviceActivedProcess(deviceId));
        }
    }


    /**
     * 设备就绪处理<br>
     * P4交换机设备上线，并且配置了至少一个interf的情况下，控制器将该信息存下来，同时向解析系统注册隐匿ID和本设备任意一个interf的IP之间的映射关系（该IP需要特定标识，后续用IP-thiis表示）；
     */
    public void deviceActivedProcess(DeviceId deviceId) {
        NodeId master = mastershipService.getMasterFor(deviceId);
        if (AppContextUtil.isSameNode(master) && CheckDevice.checkP4(deviceId)) {
            //获取出接口列表
            Set<Interface> intfs = Optional.ofNullable(interfaceService.getInterfacesByDeviceId(deviceId)).orElse(new HashSet<>());
            //获取出一个有IPV6地址的外网接口
            intfs.stream().filter(item -> (!DeviceUtil.isIntranet(item)) && hasIpv6Address(item.ipAddressesList()))
                    .findFirst()
                    .ifPresent(firstIpv6Intfs -> {
                        log.info("[deviceActivedProcess] interface:{} ip:{}", firstIpv6Intfs, firstIpv6Intfs.ipAddressesList());
                        //下发表项，以packet_in到控制器
                        deviceresolvingActions.resPacketIn(deviceId);
                        //下发PACKET_OUT，向解析系统进行注册
                        deviceresolvingActions.registerPacketOut(deviceId, firstIpv6Intfs);

                        log.info("-------------------------actived register deviceId={},", deviceId);
                    });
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
