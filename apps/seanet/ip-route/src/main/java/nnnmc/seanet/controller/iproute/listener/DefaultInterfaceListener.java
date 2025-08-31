package nnnmc.seanet.controller.iproute.listener;

import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.service.BasicTableService;
import nnnmc.seanet.controller.iproute.service.RibService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.apache.commons.collections.CollectionUtils;
import org.onosproject.cluster.ClusterService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.intf.InterfaceService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author puhaiyang
 * @since 2023/11/9 17:40
 * DefaultInterfaceListener
 */
@Component(immediate = true)
public class DefaultInterfaceListener implements InterfaceListener {
    private final Logger log = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RouteService routeService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected BasicTableService basicTableService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Activate
    public void activate(ComponentContext context) {
        interfaceService.addListener(this);
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        interfaceService.removeListener(this);
    }

    @Override
    public void event(InterfaceEvent event) {
        systemService.schedule(() -> handleInterfaceEvent(event));
    }

    /**
     * 处理interface的event
     *
     * @param event interfaceEvent
     */
    protected void handleInterfaceEvent(InterfaceEvent event) {
        DeviceId deviceId = event.subject().connectPoint().deviceId();
        Device device = deviceService.getDevice(deviceId);
        if (!DeviceUtil.isPof(deviceId)) {
            log.debug("skip not pof device,deviceId={}", deviceId);
            return;
        }
        if (clusterService.isLocalLeader()) {
            log.info("process direct route,event={}", event);
            // 直连路由配置单独处理，不与设备状态关联
            directRibAddDel(device, event);
        }
        if (!mastershipService.isLocalMaster(deviceId)) {
            log.debug("skip not master device,deviceId={}", deviceId);
            return;
        }
        if (!DeviceUtil.isTableReady(device)) {
            log.info("InterfaceEvent={},device is not table ready.deviceId={}", event, deviceId);
            return;
        }
        log.info("interfaceEvent,deviceId={},type={}.", deviceId, event);
        if (event.type() == InterfaceEvent.Type.INTERFACE_ADDED) {
            if (mastershipService.isLocalMaster(deviceId)) {
                installUninstallFlowTable(deviceId, event.subject(), true);
            }
        } else if (event.type() == InterfaceEvent.Type.INTERFACE_UPDATED) {
            if (mastershipService.isLocalMaster(event.prevSubject().connectPoint().deviceId())) {
                //删除原接口的基础表项
                installUninstallFlowTable(deviceId, event.prevSubject(), false);
            }
            //下发新接口的基础表项
            if (mastershipService.isLocalMaster(deviceId)) {
                if (intfNoneIps(event.subject())) {
                    //所有ip都被删除时，删除intf上对应的host;处理使用interface-add命令删除ip的场景
                    log.info("intf ip removed,remove conn host,oldIntf={}", event.prevSubject().toString());
                    routeService.removeHostByIntf(event.subject());
                } else if (vlanIfRemoved(event.prevSubject(), event.subject())) {
                    //vlan子接口换了vlan，删除此intf上对应的host;处理使用interface-add命令更新vlan的场景
                    log.info("vlanIf removed,remove conn host,oldIntf={}", event.prevSubject().toString());
                    routeService.removeHostByIntf(event.prevSubject());
                }
                //下发基础表项
                installUninstallFlowTable(deviceId, event.subject(), true);
            }
        } else if (event.type() == InterfaceEvent.Type.INTERFACE_REMOVED) {
            if (mastershipService.isLocalMaster(deviceId)) {
                //下发基础表项
                installUninstallFlowTable(deviceId, event.subject(), false);
                //删除intf上对应的host
                routeService.removeHostByIntf(event.subject());
            }
        }
    }

    /**
     * vlan子接口被删除
     *
     * @param oldIntf oldIntf
     * @param newIntf newIntf
     * @return true/false
     */
    private boolean vlanIfRemoved(Interface oldIntf, Interface newIntf) {
        if (!Objects.equals(oldIntf.vlan(), newIntf.vlan())) {
            //vlan子接口换了vlan,且设备的这个子接口上也没有此vlan了,return true
            return interfaceService.getInterfacesByPort(oldIntf.connectPoint())
                    .stream()
                    .noneMatch(i -> i.vlan().equals(oldIntf.vlan()));
        }
        return false;
    }

    /**
     * 接口和其子接口的ip都没有ip
     *
     * @param intf intf
     * @return true/false
     */
    private boolean intfNoneIps(Interface intf) {
        return CollectionUtils.isEmpty(intf.ipAddressesList())
                && interfaceService.getInterfacesByPort(intf.connectPoint())
                .stream()
                .allMatch(i -> CollectionUtils.isEmpty(i.ipAddressesList()));
    }

    /**
     * 直连路由新增或删除
     *
     * @param device device
     * @param event  InterfaceEvent
     */
    private void directRibAddDel(Device device, InterfaceEvent event) {
        // 使用event中的deviceId，避免device还未初始化为null报空指针
        DeviceId deviceId = event.subject().connectPoint().deviceId();
        if (DeviceUtil.isLittleNode(device)) {
            // 小节点时删除已有的直连路由
            delDirectRouteIfNeed(deviceId);
            // 非大节点不处理直连路由
            log.debug("not a BigNode,ignored,event={}", event.toString());
            return;
        }
        // 控制器集群模式下可能导致重复下发，暂不考虑集群模式
        InterfaceEvent.Type type = event.type();
        if (type == InterfaceEvent.Type.INTERFACE_ADDED) {
            ribService.addDelDirectRoute(deviceId, event.subject(), true);
        } else if (type == InterfaceEvent.Type.INTERFACE_UPDATED) {
            // del old
            ribService.addDelDirectRoute(deviceId, event.prevSubject(), false);
            // add new
            ribService.addDelDirectRoute(deviceId, event.subject(), true);
        } else if (type == InterfaceEvent.Type.INTERFACE_REMOVED) {
            // del old
            ribService.addDelDirectRoute(deviceId, event.subject(), false);
        }
    }

    /**
     * 小节点时删除已有的直连路由
     *
     * @param did deviceId
     */
    private void delDirectRouteIfNeed(DeviceId did) {
        Set<RibEntry> ribEntries = ribService.list(did);
        ribEntries.stream()
                .filter(RibEntry::isDirectRoute)
                .collect(Collectors.toList())
                .forEach(directRoute -> {
                    log.info("del little node direct route,did={},route={}", did, directRoute);
                    ribService.del(directRoute);
                });
    }

    /**
     * 下发删除表项
     */
    private void installUninstallFlowTable(DeviceId deviceId, Interface intf, boolean install) {
        //下发基础表项
        basicTableService.installUninstallTable(deviceId, intf, install);
    }
}
