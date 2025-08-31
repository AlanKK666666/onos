package nnnmc.seanet.resolving.listener;

import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.resolving.dao.DeviceInterfDAO;
import nnnmc.seanet.resolving.service.DeviceResolvingActions;
import nnnmc.seanet.resolving.service.impl.P4DeviceResolvingActions;
import nnnmc.seanet.resolving.util.AppContextUtil;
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
    private final DeviceResolvingActions deviceresolvingActions;

    public InternalInterfaceListener(ExecutorService executor, MastershipService mastershipService, PacketService packetService, FlowRuleService flowRuleService, InterfaceService interfaceService) {
        this.executor = executor;
        this.mastershipService = mastershipService;
        this.interfaceService = interfaceService;
        //actions
        deviceresolvingActions = new P4DeviceResolvingActions(packetService, flowRuleService);
    }

    /**
     * 实现目标： P4交换机设备interf更新，若IP-this未被更新，则无需处理；若IP-this被更新了，需要将更新信息存下来，并且向解析系统注销旧的IP-this，注册新的IP-this
     */
    @Override
    public void event(InterfaceEvent event) {
        executor.execute(() -> {
            DeviceId deviceId = event.subject().connectPoint().deviceId();
            //仅处理p4的设备
            if (CheckDevice.checkP4(deviceId)) {
                p4interfChangeProcess(deviceId, event);
            }
        });
    }

    private void p4interfChangeProcess(DeviceId deviceId, InterfaceEvent event) {
        switch (event.type()) {
            case INTERFACE_ADDED: {
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (AppContextUtil.isSameNode(master) && Objects.isNull(DeviceInterfDAO.getDeviceInterf(deviceId))) {
                    //所添加的接口为此设备的第一个接口，需要进行调用注册接口
                    deviceresolvingActions.resPacketIn(deviceId);
                    deviceresolvingActions.registerPacketOut(deviceId, event.subject());
                    log.info("------------[INTERFACE_ADDED] register deviceId:{} interf:{}", deviceId, event.subject());
                }
            }
            break;
            case INTERFACE_UPDATED: {
                //如果将原first-interf修改了，需要先进行注销，再将新interf进行注册
                Interface oldInterf = event.prevSubject();
                NodeId master = mastershipService.getMasterFor(oldInterf.connectPoint().deviceId());
                boolean bindInterfChanged = oldInterf.equals(DeviceInterfDAO.getDeviceInterf(deviceId));
                if (AppContextUtil.isSameNode(master) && bindInterfChanged) {
                    //将原接口先进行注销
                    deviceresolvingActions.logoffPacketOut(deviceId, oldInterf);
                    //将新接口进行注册
                    deviceresolvingActions.registerPacketOut(deviceId, event.subject());
                    log.info("------------[INTERFACE_UPDATED] register deviceId:{} interf:{}", deviceId, event.subject());
                }
            }
            break;
            case INTERFACE_REMOVED: {
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (AppContextUtil.isSameNode(master)) {
                    //本次删除的接口
                    Interface delInterf = event.subject();
                    Set<Interface> interfs = Optional.ofNullable(interfaceService.getInterfacesByDeviceId(deviceId)).orElse(new HashSet<>());
                    if (CollectionUtils.isEmpty(interfs)) {
                        //如果设备所有接口都删除完了，则需要调用注销接口
                        deviceresolvingActions.logoffPacketOut(deviceId, delInterf);
                        log.info("------------[INTERFACE_REMOVED] logoff deviceId:{} interf:{}", deviceId, event.subject());
                    } else if (delInterf.equals(DeviceInterfDAO.getDeviceInterf(deviceId))) {
                        interfs.stream().findFirst().ifPresent(firstInterfs -> {
                            //如果把设备的first-interf删除了，则调用注销接口后，再将现有的接口进行注册
                            deviceresolvingActions.logoffPacketOut(deviceId, delInterf);
                            //发送注册
                            deviceresolvingActions.registerPacketOut(deviceId, firstInterfs);
                            log.info("------------[INTERFACE_REMOVED] register deviceId:{} interf:{}", deviceId, event.subject());
                        });
                    }
                }
            }
            break;
            default:
                break;
        }
    }
}
