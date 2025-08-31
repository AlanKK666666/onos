package nnnmc.seanet.controller.iproute.service.impl;

import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.common.util.IpNetUtil;
import nnnmc.seanet.controller.iproute.actions.BasicTableActions;
import nnnmc.seanet.controller.iproute.service.BasicTableService;
import nnnmc.seanet.controller.iproute.util.ConfigUtil;
import nnnmc.seanet.utils.net.IpNetTools;
import org.apache.commons.collections.CollectionUtils;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IPv6;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author puhaiyang
 * @since 2023/11/20 10:55
 * 基础表service
 */
@Service
@Component(immediate = true, service = BasicTableService.class)
public class BasicTableServiceImpl implements BasicTableService {
    private final Logger log = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected BasicTableActions basicTableActions;

    private static final int BASE_PRIORITY = 3500;
    private static final int IPV4 = 0x0800;
    private static final int IPV6 = 0x86dd;
    private static final int VLAN = 0x8100;
    private static final int Table4InsBlockForLocal = 1;
    private static final int Table6InsBlockForLocallinkAndGlobalIP = 1;
    private static final int Table6InsBlockForMcast = 2;
    private static int defaultPType = 0;

    @Override
    public void installUninstallTable(DeviceId deviceId, Interface intf, boolean install) {
        //获取inport
        int inport = (int) intf.connectPoint().port().toLong();
        //添加删除local_ethern表表项
        addRemoveEthTableEthEntry(deviceId, intf, install, inport);
        //添加删除local_ip表表项
        addRemoveLocalIpTableEntry(deviceId, intf, install);
        //添加删除ipv4
        addRemoveIpv4TableEntry(deviceId, intf, install);
        //添加删除SRC表
        addRemoveSrcTableEntry(deviceId, intf, install);
    }

    private void addRemoveEthTableEthEntry(DeviceId deviceId, Interface intf, boolean install, int inport) {
        // 仅当删除时，才查询统计值
        long portMacVlanCount = install ? Integer.MAX_VALUE : interfaceService.countByPortMacVlan(deviceId, inport, intf.mac(), intf.vlan());
        long portVlanCount = install ? Integer.MAX_VALUE : interfaceService.countByPortVlan(deviceId, inport, intf.vlan());

        int opVlanId = intf.vlan().equals(VlanId.NONE) ? 0 : intf.vlan().id();

        // 本机mac
        // 存在其他正在使用的相同port、mac、vlan时，则不删除此表项
        if (install || portMacVlanCount < 1) {
            basicTableActions.addRemoveEthTableEntry(deviceId, BASE_PRIORITY, inport, intf.mac(), opVlanId, 65, install);
        }

        // 全F广播地址
        // 存在其他正在使用的相同port、vlan时，则不删除此表项
        if (install || portVlanCount < 1) {
            basicTableActions.addRemoveEthTableEntry(deviceId, BASE_PRIORITY, inport, MacAddress.BROADCAST, opVlanId, 0, install);
        }

        //本地链路/全局地址的组播mac
        for (InterfaceIpAddress addr : intf.ipAddressesList()) {
            IpAddress ipAddress = addr.ipAddress();
            if (ipAddress.isIp6()) {
                byte[] v6 = ipAddress.getIp6Address().toOctets();
                byte[] address = IpNetTools.getMcastMAC(v6);
                // 获取出port、ip后缀、vlan相同的数据; 仅当删除时，才查询统计值
                long portVlanMcastCount = install ? Integer.MAX_VALUE : interfaceService.countByPortVlanMcast(deviceId, inport, intf.vlan(), address);

                MacAddress mcastAddr = MacAddress.valueOf(address);
                //ipv6本地链路地址的mac地址
                byte[] localLinkV6 = IPv6.getLinkLocalAddress(intf.mac().toBytes());
                byte[] localLinkAddress = IpNetTools.getMcastMAC(localLinkV6);

                MacAddress mcastLocalLinkAddr = MacAddress.valueOf(localLinkAddress);

                // 全局地址组播
                // 存在其他正在使用的相同port、ip地址后缀、vlan时，则不删除此表项
                if (install || portVlanMcastCount < 1) {
                    basicTableActions.addRemoveEthTableEntry(deviceId, BASE_PRIORITY, inport, mcastAddr, opVlanId, 0, install);
                }
                // 本地链路地址组播
                // 存在其他正在使用的相同port、mac、vlan时，则不删除此表项
                if (install || portMacVlanCount < 1) {
                    basicTableActions.addRemoveEthTableEntry(deviceId, BASE_PRIORITY, inport, mcastLocalLinkAddr, opVlanId, 0, install);
                }
            }
        }
    }

    @Override
    @Deprecated
    public void installUninstallTable(DeviceId deviceId, boolean install) {
        Set<Interface> interfaces = interfaceService.getInterfacesByDeviceId(deviceId);
        for (Interface intfItem : interfaces) {
            installUninstallTable(deviceId, intfItem, install);
        }
    }

    /**
     * 新增或删除src表的表项
     *
     * @param deviceId deviceId
     * @param intf     intf
     * @param isAdded  isAdded
     */
    private void addRemoveSrcTableEntry(DeviceId deviceId, Interface intf, boolean isAdded) {
        //从deviceInfoService获取出设备信息，判断是大节点还是小节点
        //据intf判断有无ispType
        Integer ispType = getIspType(deviceId, intf);
        log.info("---------------------- addSrcTableEntry, ispType:{},isAdded:{} ----------------------", ispType, isAdded);
        //没有配置intf的ispType也应该下发index0的表项
        //获取出srcIpv6的ip地址
        IpAddress srcIpv6 = IpNetUtil.getFirstIpv6Addr(intf);
        if (srcIpv6 == null || srcIpv6.getIp6Address() == null) {
            log.info("srcIpv6/getIp6Address is null.isAdded={},info={}", isAdded, srcIpv6);
            return;
        }
        if (isAdded) {
            //新增src表项
            if (ispType != null) {
                basicTableActions.addSrcTableEntry(deviceId, ispType, srcIpv6);
            }
            //如果没有下发过index0，需要下发
            if(!getIndex0(deviceId)){
                FlowEntry dbEntry0 = flowRuleService.getFlowEntryByCookie(deviceId, ConfigUtil.srcTableId, 0);
                if (dbEntry0 == null || dbEntry0.state() != FlowEntry.FlowEntryState.ADDED) {
                    log.info("----------------------- apply index0 --------------------");
                    basicTableActions.addSrcTableEntry(deviceId, defaultPType, srcIpv6);
                }
            }
        } else {
            //删除src表项
            if (ispType != null) {
                basicTableActions.removeSrcTableEntry(deviceId, ispType, srcIpv6);
            }
            byte[] flowMetadata = flowRuleService.getFlowEntryMetadata(deviceId, ConfigUtil.srcTableId, 0);
            log.info("-------------------- flowMetadata:{} ---------------", Arrays.toString(flowMetadata));
            flowMetadata = Arrays.copyOfRange(flowMetadata, 0, 16);
            if (Arrays.equals(flowMetadata, srcIpv6.getIp6Address().toOctets())) {
                log.info("------------------- equal ------------------");
                //删除index0
                basicTableActions.removeSrcTableEntry(deviceId, defaultPType, srcIpv6);
                //小节点只有一个运营商，删除了不再下发index0，大节点可能有多个，需要重新选出来一个
                Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
                for(Interface intff : intfs){
                    IpAddress src = IpNetUtil.getFirstIpv6Addr(intff);
                    if(src != null){
                        log.info("------------------- select ------------------");
                        basicTableActions.addSrcTableEntry(deviceId, defaultPType, src);
                        return;
                    }
                }
            }
        }
    }

    private boolean getIndex0(DeviceId deviceId){
        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
        if(!intfs.isEmpty()){
            for(Interface intf : intfs){
                if (intf.ispType() == null || intf.ispType() == 0) {
                    return true;
                }
            }

        }
        return false;
    }

    /**
     * 获取ispType
     *
     * @param deviceId deviceId
     * @param intf     intf
     */
    private Integer getIspType(DeviceId deviceId, Interface intf) {
        return intf.ispType();
    }

    /**
     * addRemoveIpv6TableEntry
     *
     * @param deviceId deviceId
     * @param intf     intf
     * @param isAdded  true:add/false:delete
     */
    private void addRemoveLocalIpTableEntry(DeviceId deviceId, Interface intf, boolean isAdded) {
        //接口mac不存在
        boolean noneSameIntfMac = false;
        //此mac上没有ipv6地址
        boolean noneSameMacV6ips = false;
        if (!isAdded) {
            //删除接口时，判断mac是否仍然存在
            Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
            List<Interface> sameMacIntfs = intfs.stream()
                    .filter(item -> item.mac().equals(intf.mac()))
                    .collect(Collectors.toList());
            //same mac interface not empty
            noneSameIntfMac = CollectionUtils.isEmpty(sameMacIntfs);
            //same mac dont have ipv6 address
            List<InterfaceIpAddress> intfIpAddress = sameMacIntfs.stream()
                    .map(Interface::ipAddressesList)
                    .flatMap(Collection::stream)
                    .collect(Collectors.toList());
            noneSameMacV6ips = intfIpAddress.stream().noneMatch(intfIp -> intfIp.ipAddress().isIp6());
        }

        List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
        for (int i = 0; i < intfIpAddresses.size(); i++) {
            IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
            if (ipAddress.isIp6()) {
                //ff02::mac;本机链路组播ip
                byte[] linkLocalAddressArray = IPv6.getLinkLocalAddress(intf.mac().toBytes());
                //fe80::mac;本地链路地址
                IpAddress linkLocalAddress = IpAddress.valueOf(IpAddress.Version.INET6, linkLocalAddressArray);
                //ip;全局地址
                basicTableActions.addRemoveLocalIpvTableEntry(deviceId, BASE_PRIORITY, ipAddress.toIpPrefix().getIp6Prefix(), CommonConstants.LOCAL_IP_INSBLOCK, isAdded);
                IpAddress localLinkMulticastIp = IpAddress.valueOf(IpAddress.Version.INET6, getMcastIP(linkLocalAddressArray));
                if (isAdded) {
                    basicTableActions.addRemoveLocalIpvTableEntry(deviceId, BASE_PRIORITY, localLinkMulticastIp.toIpPrefix().getIp6Prefix(), CommonConstants.LOCAL_IP_INSBLOCK, isAdded);
                    basicTableActions.addRemoveLocalIpvTableEntry(deviceId, BASE_PRIORITY, linkLocalAddress.toIpPrefix().getIp6Prefix(), CommonConstants.LOCAL_IP_INSBLOCK, isAdded);
                } else {
                    //仅当原mac不存在时，或此mac上没有ipv6地址时，才将MAC相关的表项删除
                    if (noneSameIntfMac || noneSameMacV6ips) {
                        basicTableActions.addRemoveLocalIpvTableEntry(deviceId, BASE_PRIORITY, localLinkMulticastIp.toIpPrefix().getIp6Prefix(), CommonConstants.LOCAL_IP_INSBLOCK, isAdded);
                        basicTableActions.addRemoveLocalIpvTableEntry(deviceId, BASE_PRIORITY, linkLocalAddress.toIpPrefix().getIp6Prefix(), CommonConstants.LOCAL_IP_INSBLOCK, isAdded);
                    }
                }
                byte[] address = IpNetTools.getMcastMAC(ipAddress.getIp6Address().toOctets());
                // 获取出port、ip后缀、vlan相同的数据; 仅当删除时，才查询统计值
                long mcastCount = isAdded ? Integer.MAX_VALUE : interfaceService.countByMcast(deviceId, address);
                // ff02::ip;全局组播地址
                // 存在其他正在使用的相同ip地址后缀时，则不删除此表项
                IpAddress multicastIp = IpAddress.valueOf(IpAddress.Version.INET6, getMcastIP(ipAddress.toOctets()));
                if (isAdded || mcastCount < 1) {
                    basicTableActions.addRemoveLocalIpvTableEntry(deviceId, BASE_PRIORITY, multicastIp.toIpPrefix().getIp6Prefix(), CommonConstants.LOCAL_IP_INSBLOCK, isAdded);
                }
            }
        }
    }

    static byte[] getMcastIP(byte[] addressArray) {
        byte[] address = new byte[16];
        address[0] = (byte) 0xFF;
        address[1] = 0x02;
        address[2] = 0x00;
        address[3] = 0x00;
        address[4] = 0x00;
        address[5] = 0x00;
        address[6] = 0x00;
        address[7] = 0x00;
        address[8] = 0x00;
        address[9] = 0x00;
        address[10] = 0x00;
        address[11] = 0x01;
        address[12] = (byte) 0xFF;
        address[13] = addressArray[addressArray.length - 3];
        address[14] = addressArray[addressArray.length - 2];
        address[15] = addressArray[addressArray.length - 1];

        return address;
    }

    private void addRemoveIpv4TableEntry(DeviceId deviceId, Interface intf, boolean install) {
        List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
        for (int i = 0; i < intfIpAddresses.size(); i++) {
            IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
            if (ipAddress.isIp4()) {
                basicTableActions.addRemoveIpv4TableEntry(deviceId, BASE_PRIORITY, ipAddress.toIpPrefix().getIp4Prefix(), Table4InsBlockForLocal, install);
            }
        }
    }
}
