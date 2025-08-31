package nnnmc.seanet.controller.iproute.service.impl;

import nnnmc.seanet.common.util.IpNetUtil;
import nnnmc.seanet.controller.iproute.actions.IpRouteActions;
import nnnmc.seanet.controller.iproute.bean.InterfaceId;
import nnnmc.seanet.controller.iproute.bean.IpRoute;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.dao.DeviceRibDao;
import nnnmc.seanet.controller.iproute.dao.DeviceRouteTableDao;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import nnnmc.seanet.controller.iproute.util.ConfigUtil;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.HostId;
import org.onosproject.net.HostLocation;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.flow.instructions.Instructions;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRemovedTreatment;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2023/11/11 16:35
 * RouteServiceImpl
 */
@Component(immediate = true, service = RouteService.class)
public class RouteServiceImpl implements RouteService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostAdminService hostAdminService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IpRouteActions ipRouteActions;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceRibDao deviceRibDAO;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceRouteTableDao deviceRouteTableDAO;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;
    @Override
    public void installRouteTable(RibEntry entry) {
        //直连路由，特殊处理
        if (entry.nextHop() == null) {
            log.info("install directRoute,entry={}", entry);
            installUninstallDirectRouteTable(entry.deviceId(), entry.prefix(), true);
            return;
        }

        //the direct connected device
        Host otherSwitch = IpNetUtil.directConnectedHost(hostService.getHostsByIp(entry.nextHop()), entry.deviceId());
        IpRoute ipRoute = IpRoute.valueOf(entry);
        if (macLearned(otherSwitch)) {
            log.info("mac learned,entry={}", entry);
            //otherSwitch不为空，则此处的location也不会为空
            HostLocation directHostLocation = IpNetUtil.directConnectedLocation(otherSwitch, entry.deviceId());
            //next hop egress interface
            Interface egressInterface = IpNetUtil.directConnectedInterface(interfaceService.getInterfacesByPort(directHostLocation), entry.deviceId(), entry.nextHop());
            //设置出口接口
            ipRoute.setEgressPortId(InterfaceId.interfaceId(egressInterface));
            //nextHopHostId
            ipRoute.setNextHopHostId(otherSwitch.id());
            //下发LPM表的表项
            applyLpmForwardFlowRules(ipRoute);
        } else {
            log.info("mac not learned,entry={}", entry);
            //还未学到nextHop信息
            applyLpmDropRules(ipRoute);
        }
    }

    private void applyLpmDropRules(IpRoute ipRoute) {
        //未学到下一跳的具体信息，向lpm下发drop表项
        ipRouteActions.applyLpmDropFlowRule(ipRoute);
    }


    /**
     * mac已学会
     *
     * @param host host
     * @return true:已学会/false:未学到
     */
    private static boolean macLearned(Host host) {
        return host != null && host.mac() != null;
    }

    @Override
    public void installRouteTable(DeviceId deviceId) {
        //获取出与此设备直连的host，下发转发表项
        Set<Host> connectedHosts = hostService.getConnectedHosts(deviceId);
        for (Host host : connectedHosts) {
            installRouteTable(host, deviceId);
        }
        //根据设备获取出路由记录列表
        List<RibEntry> ribEntryList = deviceRibDAO.getRibList(deviceId);
        //遍历下发设备配置的路由记录,仅静态路由
        ribEntryList.stream()
                .filter(RibEntry::isStaticRoute)
                .forEach(this::installRouteTable);
    }

    @Deprecated
    @Override
    public void installRouteTable(Host host) {
        log.debug("installRouteTable.host={}", host);
        host.locations().forEach(locs -> {
        });
    }

    @Override
    public void installRouteTable(Host host, DeviceId deviceId) {
        log.debug("installRouteTable.host={},deviceId={}", host, deviceId);
        Optional<HostLocation> locationOptional = host
                .locations()
                .stream()
                .filter(h -> h.deviceId().equals(deviceId))
                .findFirst();
        if (locationOptional.isEmpty()) {
            log.error("get device location failed,did={},host={}", deviceId, host);
            return;
        }
        // hostLocation of the deviceId
        HostLocation hostLocation = locationOptional.get();

        //根据HOST下发转发表项，向邻接表下发
        Set<IpAddress> ipAddresses = host.ipAddresses();
        for (IpAddress ip : ipAddresses) {
            //获取这个ConnectPoint的所有接口
            Set<Interface> interfaces = interfaceService.getInterfacesByPort(hostLocation);
            //找到主机所连的口
            Interface egressInterface = IpNetUtil.directConnectedInterface(interfaces, deviceId, ip);
            if (egressInterface == null) {
                log.debug("host ip not subnet not match,host ip:{}", ip.toString());
                continue;
            }
            //下发邻接表和host表的表项
            applyHostNeighborFlowRules(ip, egressInterface, host.id());
            //rib:如果新加入的主机的Ip地址在路由表的下一跳中，则重新下发对应的转发表项
            List<RibEntry> ribEntryList = deviceRibDAO.getRibList(deviceId);
            for (RibEntry ribEntry : ribEntryList) {
                if (ip.equals(ribEntry.nextHop())) {
                    //HOST的MAC学到了，下发lpm表的表项
                    IpRoute ipRoute = IpRoute.valueOf(ribEntry);
                    ipRoute.setNextHopHostId(host.id());
                    applyLpmForwardFlowRules(ipRoute);
                }
            }
        }
    }


    /**
     * host事件发生的表项下发<br>
     * 向邻接表和host表下发表项
     *
     * @param egressInterface 出口端口
     * @param hostIp          hostIp
     */
    private void applyHostNeighborFlowRules(IpAddress hostIp, Interface egressInterface, HostId hostId) {
        DeviceId deviceId = egressInterface.connectPoint().deviceId();
        //new ipRoute
        IpRoute ipRoute = new IpRoute(deviceId, hostIp.toIpPrefix(), egressInterface, hostId, hostIp);
        if (hostId != null) {
            //向邻接表下发指令块和表项
            Integer neighborIndex = Optional.ofNullable(deviceRouteTableDAO.getNeighbourIndex(ipRoute)).orElseGet(() -> {
                //不存在，先获取一个新的下发邻接表的index
                Integer neighbourIndex = deviceRouteTableDAO.newNeighbourIndex(deviceId, ipRoute.neighbourTableId());
                //set new index
                ipRoute.setNeighborIndex(neighbourIndex);
                //下发后将数据进行持久化存储
                deviceRouteTableDAO.addNeighbourIndex(ipRoute);
                return neighbourIndex;
            });
            ipRoute.setNeighborIndex(neighborIndex);
            //将index和转发指令下发到邻接表中
            ipRouteActions.applyNeighbourFlowRule(ipRoute);
            //向host表下发表项
            ipRouteActions.applyGotoNeighbourTableIndexFlowMod(ipRoute);
        }
    }

    /**
     * 下发转发表项
     *
     * @param ipRoute ipRoute
     */
    private void applyLpmForwardFlowRules(IpRoute ipRoute) {
        Integer neighborIndex = deviceRouteTableDAO.getNeighbourIndex(ipRoute);
        if (neighborIndex != null) {
            ipRoute.setNeighborIndex(neighborIndex);
            //lpm表项下发表项
            ipRouteActions.applyGotoNeighbourTableIndexFlowMod(ipRoute);
        } else {
            log.error("cant get index,ipRoute:{}", ipRoute);
        }
    }

    @Override
    public void uninstallRouteTable(RibEntry entry) {
        withdrawLpmTable(entry.deviceId(), entry.prefix());
    }

    private void withdrawLpmTable(DeviceId deviceId, IpPrefix prefix) {
        //删除rib记录时，删除lpm表中的数据
        ipRouteActions.applyWithdrawLpm(deviceId, IpRoute.valueOf(deviceId, prefix));
    }

    @Override
    public void uninstallRouteTable(Host host, DeviceId deviceId) {
        HostId hostId = host.id();
        log.info("uninstallRouteTable {} begin,hostId = {}", deviceId, hostId);
        if (!deviceService.isAvailable(deviceId)) {
            log.error("device {} isn't available!", deviceId);
            return;
        }
        log.debug("uninstallRouteTable, deviceId:{},hostId:{}", deviceId, hostId);
        IpRoute ipRoute = deviceRouteTableDAO.getByHostId(deviceId, hostId);
        if (ipRoute == null) {
            log.debug("uninstallRouteTable,none host`s route found. deviceId:{},hostId:{}", deviceId, hostId);
            return;
        }
        for (IpAddress ipAddress : host.ipAddresses()) {
            log.info("uninstallRouteTable,deviceId={},hostId={},ip={}", deviceId, hostId, ipAddress);
            long deviceHostIpCount = hostAdminService.countByHostIpDeviceId(ipAddress, deviceId);
            if (deviceHostIpCount == 0) {
                // 删除host表的记录
                ipRouteActions.applyWithdrawHost(deviceId, new IpRoute(deviceId, ipAddress.toIpPrefix()));
            } else {
                log.warn("other host has same ip,dont remove HOST table entry.host={}", host);
            }
        }
        //删除以hostIp为网关的LPM表项
        List<RibEntry> ribList = deviceRibDAO.getRibListByDeviceAndNextHop(deviceId, ipRoute.nextHopIp());
        for (RibEntry ribEntry : ribList) {
            //还有其他host在使用此表项时，不进行删除
            long deviceHostIpCount = hostAdminService.countByHostIpDeviceId(ipRoute.nextHopIp(), deviceId);
            if (deviceHostIpCount == 0) {
                // 删除lpm表的记录
                ipRouteActions.applyWithdrawLpm(deviceId, IpRoute.valueOf(ribEntry));
                log.info("removed LPM table entry.host={}", host);
            } else {
                log.warn("other host has same ip,dont remove LPM table entry.host={}", host);
            }
        }
        // 删除邻接表的表项
        ipRouteActions.applyWithdrawNeighbor(deviceId, ipRoute);
        // 删除数据库中的记录
        deviceRouteTableDAO.delete(ipRoute);
    }

    @Override
    public void uninstallRouteTable(HostId hostId, DeviceId deviceId, IpAddress ipAddress) {
        log.info("uninstallRouteTable {} begin,hostId = {}", deviceId, hostId);
        if (!deviceService.isAvailable(deviceId)) {
            log.error("device {} isn't available!", deviceId);
            return;
        }
        log.debug("uninstallRouteTable, deviceId:{},hostId:{}", deviceId, hostId);
        IpRoute ipRoute = deviceRouteTableDAO.getByHostId(deviceId, hostId);
        if (ipRoute == null) {
            log.debug("uninstallRouteTable,none host`s route found. deviceId:{},hostId:{}", deviceId, hostId);
            return;
        }
        long deviceHostIpCount = hostAdminService.countByHostIpDeviceId(ipAddress, deviceId);
        if (deviceHostIpCount > 0) {
            log.warn("other host has same ip,remove HOST table entry failed.hostId={}", hostId);
            return;
        }
        log.info("uninstallRouteTable,deviceId={},hostId={},ip={}", deviceId, hostId, ipAddress);
        // 删除host表的记录
        ipRouteActions.applyWithdrawHost(deviceId, new IpRoute(deviceId, ipAddress.toIpPrefix()));
        // 删除以ipAddress为网关的LPM表项
        List<RibEntry> ribList = deviceRibDAO.getRibListByDeviceAndNextHop(deviceId, ipAddress);
        for (RibEntry ribEntry : ribList) {
            // 删除lpm表的记录
            log.info("removed LPM table entry.hostId={}", hostId);
            ipRouteActions.applyWithdrawLpm(deviceId, IpRoute.valueOf(ribEntry));
        }
        // 如果host已被删除，则清空此host的邻接表项，并删除此host的转发记录
        if (hostAdminService.getHost(hostId) == null) {
            log.info("host removed,clear neighbor table and db.hostId={}", hostId);
            // 删除邻接表的表项
            ipRouteActions.applyWithdrawNeighbor(deviceId, ipRoute);
            // 删除数据库中的记录
            deviceRouteTableDAO.delete(ipRoute);
        }
    }

    @Override
    public void removeHostByIntf(Interface intf) {
        //TODO 非子接口，删除关联的所有host;host学习时与auxLocation绑定？
        //根据与intf连接的host删除host表中的表项
        Set<Host> hosts = hostService.getConnectedHosts(intf.connectPoint());
        for (Host host : hosts) {
            if (host.vlan().id().shortValue() != intf.vlan().id().shortValue()) {
                log.info("host.vlan().id():{} != intf.vlan().id().shortValue():{}", host.vlan().id(), intf.vlan().id());
                continue;
            }
            if (host.ipAddresses().isEmpty()) {
                log.info("host.ipAddresses().isEmpty().");
                continue;
            }
            removeHostOrLocation(intf, host);
        }
    }

    /**
     * removeHostOrLocation
     *
     * @param intf interface
     * @param host host
     */
    private void removeHostOrLocation(Interface intf, Host host) {
        if (host.locations().size() > 1) {
            // find location
            Optional<HostLocation> hostLocationOpl = host.locations()
                    .stream()
                    .filter(loc -> loc.deviceId().equals(intf.connectPoint().deviceId()))
                    .findFirst();
            hostLocationOpl.ifPresent(hostLocation -> {
                log.info("removeHostByIntf,host={},location={}", host, hostLocation);
                systemService.getHostProviderService().removeLocationFromHost(host.id(), hostLocation);
            });
        } else {
            log.info("removeHostByIntf,removeHost,host={},intf={}", host, intf);
            //将设备从store删除，引发host_remove事件，删除对应表项
            hostAdminService.removeHost(host.id());
        }
    }

    @Override
    public void clearRouteInfo(DeviceId deviceId) {
        deviceRouteTableDAO.deleteByDeviceId(deviceId);
    }

    @Override
    public void installUninstallDirectRouteTable(DeviceId deviceId, IpPrefix ipPrefix, boolean install) {
        ipRouteActions.applyWithdrawDirectRouteLpm(deviceId, ipPrefix, install);
    }

    private IndexTableId getIndexTableId(TableId tableId) {
        if (tableId instanceof IndexTableId) {
            return (IndexTableId) tableId;
        } else {
            return null;
        }
    }

    @Override
    public HostId getHostId(FlowRule flowRule) {
        try {
            DeviceId deviceId = flowRule.deviceId();
            IndexTableId indexTableId = getIndexTableId(flowRule.table());
            if (indexTableId == null) {
                return null;
            }
            if (!isNeighborTable(indexTableId)) {
                //不是邻接表的flowRule，不处理
                return null;
            }

            for (Instruction ins : ((DefaultTrafficTreatment) flowRule.treatment()).allInstructions()) {
                if (ins instanceof Instructions.ExtensionInstructionWrapper) {
                    ExtensionTreatment extensionTreatment = ((Instructions.ExtensionInstructionWrapper) ins).extensionInstruction();

                    byte[] metadata = null;
                    if (extensionTreatment instanceof FlowRemovedTreatment) {
                        metadata = ((FlowRemovedTreatment) extensionTreatment).getFlowMetadata();
                    } else if (flowRule instanceof DefaultFlowEntry &&
                            ((DefaultFlowEntry) flowRule).state() == FlowEntry.FlowEntryState.REMOVED &&
                            extensionTreatment instanceof FlowModTreatment) {
                        metadata = ((FlowModTreatment) extensionTreatment).getFlowMetadata();
                    }
                    if (metadata != null && metadata.length >= 21) {
                        MacAddress macAddr = MacAddress.valueOf(Arrays.copyOfRange(metadata, 0, 6));
                        short vlan = (short) ((metadata[16] & 0xff) | ((metadata[15] & 0xff) << 8));
                        VlanId vlanId = VlanId.NONE;
                        if (vlan != 0) {
                            vlanId = VlanId.vlanId(vlan);
                        }
                        log.info("getHostId, mac:{}, vlan:{}", macAddr, vlanId.toShort());
                        return HostId.hostId(macAddr, vlanId);
                    }
                }
            }
            return null;

        } catch (Exception e) {
            log.error(e.getMessage().toString());
            return null;
        }
    }

    /**
     * 判断是否为邻接表
     *
     * @param indexTableId indexTableId
     * @return true/false
     */
    private static boolean isNeighborTable(IndexTableId indexTableId) {
        if (indexTableId == null) {
            return false;
        }
        return indexTableId.id() == ConfigUtil.ipv4NeighborTableId || indexTableId.id() == ConfigUtil.ipv6NeighborTableId;
    }

    @Override
    public void reInstallNeighborTableIfExist(DeviceId deviceId, IpAddress ipAddress) {
        //根据设备ID和网关Ip获取出路由记录列表
        IpRoute ipRoute = deviceRouteTableDAO.getByHost(deviceId, ipAddress);
        if (ipRoute != null) {
            log.info("reInstallNeighbourTable,ipRoute={}", ipRoute);
            //下发到邻接表中
            ipRouteActions.applyNeighbourFlowRule(ipRoute);
        } else {
            log.warn("reInstallNeighbourTable fail,ipRoute not exist,did={},ipAddr={}", deviceId, ipAddress);
        }
    }
}
