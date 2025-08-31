package nnnmc.seanet.controller.iproute.service.impl.cfg;

import com.fasterxml.jackson.core.type.TypeReference;
import com.google.common.collect.Lists;
import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.iproute.bean.cfg.CfgUptResult;
import nnnmc.seanet.controller.iproute.bean.cfg.IntfCfg;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceAdminService;
import org.onosproject.net.intf.InterfaceOperationService;
import org.onosproject.net.intf.InterfaceService;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author puhaiyang
 * @since 2024/2/4 13:45
 * IntfConfigProcessor
 */
@Deprecated
public class IntfConfigProcessor extends BaseConfigProcessor<IntfCfg, Interface> {
    private final InterfaceService intfService;
    private final InterfaceAdminService intfAdminService;
    private final InterfaceOperationService intfOperService;
    private final DeviceService deviceService;

    public IntfConfigProcessor(InterfaceService interfaceService, InterfaceAdminService interfaceAdminService,
                               InterfaceOperationService intfOperService, DeviceService
                                       deviceService) {
        this.intfService = interfaceService;
        this.intfAdminService = interfaceAdminService;
        this.intfOperService = intfOperService;
        this.deviceService = deviceService;
    }

    @Override
    protected TypeReference<List<IntfCfg>> getTypeReference() {
        return new TypeReference<>() {
        };
    }

    @Override
    protected void clearConfig() {
        Set<Interface> intfSet = intfService.getInterfaces();
        log.info("found intf size={}", intfSet.size());
        for (Interface intf : intfSet) {
            DeviceId deviceId = intf.connectPoint().deviceId();
            if (isUnconfiguredLittleNodeIntf(intf, deviceId)) {
                // intf为小节点且isConfig为false的不删除;即:自动上报的接口不删除
                log.info("littleNode,intf={},name={}, did={},ignored", intf.connectPoint(), intf.name(), deviceId);
                continue;
            }
            log.info("remove intf={}", intf);
            intfAdminService.remove(intf.connectPoint(), intf.name());
        }
    }

    /**
     * intf为小节点且isConfig为false的不删除;即:自动上报的接口不删除
     *
     * @param intf     intf
     * @param deviceId deviceId
     */
    private boolean isUnconfiguredLittleNodeIntf(Interface intf, DeviceId deviceId) {
        return DeviceUtil.isLittleNode(deviceService.getDevice(deviceId)) && Boolean.FALSE.equals(intf.isConfig());
    }

    @Override
    protected void processAddList(List<IntfCfg> addList) {
        // add or update
        addOrUpdateCfg(addList, "add");
    }

    private void addOrUpdateCfg(List<IntfCfg> addList, String cmd) {
        addList.forEach(intfCfg -> {
            try {
                log.debug(cmd + " cfg={}", intfCfg);
                // 接口变更时直接add，如果数据发生了变化会由interfaceService内部自动进行处理
                intfOperService.addWithCheck(intfCfg.getPort(), intfCfg.getName(), intfCfg.getMac(),
                        new String[]{intfCfg.getIp()}, intfCfg.getVlan() == null ? null : intfCfg.getVlan() + "",
                        intfCfg.getUpBandwidth(), intfCfg.getDownBandwidth(), intfCfg.getIspType());
            } catch (Exception e) {
                log.error(cmd + " intf fail,intf={},err={}", intfCfg.toString(), e.getMessage());
            }
        });
    }

    @Override
    protected void processUpdateList(List<IntfCfg> updateList) {
        // add or update
        addOrUpdateCfg(updateList, "update");
    }

    @Override
    protected void processDeleteList(List<Interface> deleteList) {
        deleteList.forEach(intf -> {
            DeviceId deviceId = intf.connectPoint().deviceId();
            if (isUnconfiguredLittleNodeIntf(intf, deviceId)) {
                log.info("littleNode,intf={},name={}, did={},ignored", intf.connectPoint(), intf.name(), deviceId);
            } else {
                log.info("delete intf={}", intf);
                intfAdminService.remove(intf.connectPoint(), intf.name());
            }
        });
    }

    @Override
    protected CfgUptResult<IntfCfg, Interface> getCfgUptResult(List<IntfCfg> cfgList) {
        CfgUptResult<IntfCfg, Interface> cfgUptResult = new CfgUptResult<>();
        Set<Interface> interfaces = intfService.getInterfaces();
        if (interfaces.isEmpty()) {
            // 原配置文件为空，则本次全是新增的
            cfgUptResult.setAddList(cfgList);
            return cfgUptResult;
        }
        Map<String, Interface> connNameIntfMap = interfaces.stream().collect(Collectors.toMap(IntfConfigProcessor::intfKey, Function.identity()));

        Set<String> connNameMap = connNameIntfMap.keySet();
        for (IntfCfg intfCfg : cfgList) {
            String intfK = intfKey(intfCfg);
            if (connNameMap.contains(intfK)) {
                Interface intf = connNameIntfMap.get(intfK);
                // 小节点未配置ip时用以前的ip
                replaceIpIfNeed(intfCfg, intf);
                if (intfEquals(intf, intfCfg)) {
                    // 原配置文件前后值内容一致
                    log.debug("intf equals,intf={},intfCg={}", intf, intfCfg);
                } else {
                    // 原配置文件存在此记录，且前后值内容不一致，视为更新
                    cfgUptResult.getUpdateList().add(intfCfg);
                }
            } else {
                // 原配置文件不存在此记录，视为新增
                cfgUptResult.getAddList().add(intfCfg);
            }
        }
        Set<String> cfgConnNames = cfgList.stream().map(IntfConfigProcessor::intfKey).collect(Collectors.toSet());
        connNameMap.removeAll(cfgConnNames);
        // 原配置列表与当前配置列表key作差集，结果为应删除的数据
        cfgUptResult.getDeleteList().addAll(connNameIntfMap.values());
        return cfgUptResult;
    }

    private void replaceIpIfNeed(IntfCfg intfCfg, Interface intf) {
        try {
            DeviceId deviceId = ConnectPoint.deviceConnectPoint(intfCfg.getPort()).deviceId();
            if (StringUtils.isBlank(intfCfg.getIp()) && DeviceUtil.isLittleNode(deviceService.getDevice(deviceId))) {
                // 未配置ip且为小节点时，ip取内存中的值
                if (CollectionUtils.isNotEmpty(intf.ipAddressesList())) {
                    intf.ipAddressesList().stream().findFirst().ifPresent(firstIntf -> {
                        String ipPrefix = firstIntf.ipAddress().toIpPrefix().toString();
                        intfCfg.setIp(ipPrefix);
                        log.info("littleNode,did={},set ip={}", deviceId, ipPrefix);
                    });
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            log.error("replaceIpIfNeed,err=");
        }
    }

    private boolean intfEquals(Interface intf, IntfCfg intfCfg) {
        if (intf == null || intfCfg == null) {
            return false;
        }
        return Objects.equals(toInterface(intfCfg), intf);
    }

    private Interface toInterface(IntfCfg intfCfg) {
        String connectPoint = intfCfg.getPort();
        String name = intfCfg.getName();
        String mac = intfCfg.getMac();
        String[] ips = new String[]{intfCfg.getIp()};
        String vlan = intfCfg.getVlan() == null ? null : intfCfg.getVlan() + "";
        Integer upBandwidth = intfCfg.getUpBandwidth();
        Integer downBandwidth = intfCfg.getDownBandwidth();
        Integer ispType = intfCfg.getIspType();

        // do convert
        VlanId vlanId = vlan == null ? VlanId.NONE : VlanId.vlanId(Short.parseShort(vlan));
        List<InterfaceIpAddress> ipAddresses = Lists.newArrayList();
        for (String strIp : ips) {
            try {
                InterfaceIpAddress ipAddr = InterfaceIpAddress.valueOf(strIp);
                ipAddresses.add(ipAddr);
            } catch (Exception e) {
                throw new IllegalArgumentException(String.format("invalid ip address: %s", strIp));
            }
        }

        MacAddress macAddr = mac == null ? null : MacAddress.valueOf(mac);
        boolean isConfig = macAddr != null;

        if (ispType == null) {
            //测试要求：如未配置运营商，需配置为0
            ispType = Device.ISPType.CHINA_DEFAULT.typeCode();
        }

        return new Interface(name,
                ConnectPoint.deviceConnectPoint(connectPoint),
                ipAddresses, macAddr, vlanId, upBandwidth, downBandwidth, ispType, isConfig);
    }

    private static String intfKey(Interface intf) {
        return intf.connectPoint() + intf.name();
    }

    private static String intfKey(IntfCfg intf) {
        return intf.getPort() + intf.getName();
    }
}
