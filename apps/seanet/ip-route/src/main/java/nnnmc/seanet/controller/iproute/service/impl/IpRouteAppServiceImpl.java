package nnnmc.seanet.controller.iproute.service.impl;

import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.iproute.service.BasicTableService;
import nnnmc.seanet.controller.iproute.service.IpRouteAppService;
import nnnmc.seanet.controller.iproute.service.RibService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.InterfaceService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2024/1/12 13:54
 * IpRouteAppServiceImpl
 */
@Service
@Component(immediate = true, service = IpRouteAppService.class)
public class IpRouteAppServiceImpl implements IpRouteAppService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RouteService routeService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected BasicTableService basicTableService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;

    @Override
    public void initDevice(Device device) {
        DeviceId deviceId = device.id();
        if (!DeviceUtil.isPof(deviceId)) {
            log.debug("skip not pof device,deviceId={}", deviceId);
            return;
        }
        if (!mastershipService.isLocalMaster(deviceId)) {
            log.debug("skip not master device,deviceId={}", deviceId);
            return;
        }
        //判断设备是否已就绪
        if (!device.isTableReady()) {
            log.info("device table not ready,deviceId={}", device.id().toString());
        } else {
            log.info("init device,deviceId={}", device.id());
            //设备就绪后，下发IP应用的表项信息
            routeService.installRouteTable(device.id());
            interfaceService.getInterfacesByDeviceId(device.id()).forEach(intf -> {
                //根据intf配置下发表项;避免ip应用未启动，配置了接口缺少直连路由,或将小节点转为了大节点
                basicTableService.installUninstallTable(device.id(), intf, true);
                //大节点下发/删除直连路由
                if (Device.NodeType.BIG_NODE == device.nodeType()) {
                    ribService.addDelDirectRoute(device.id(), intf, true);
                }
            });
        }
    }
}
