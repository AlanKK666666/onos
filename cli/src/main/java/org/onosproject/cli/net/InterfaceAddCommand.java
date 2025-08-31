/*
 * Copyright 2015-present Open Networking Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.onosproject.cli.net;

import com.google.common.collect.Lists;
import org.apache.commons.collections.MapUtils;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Completion;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cfg.ControllerRole;
import org.onosproject.cli.AbstractRegionShellCommand;
import org.onosproject.cli.PlaceholderCompleter;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceAdminService;
import org.onosproject.net.intf.InterfaceOperationService;

import java.util.List;
import java.util.Map;

/**
 * Adds a new interface configuration.
 */
@Service
@Command(scope = "onos", name = "interface-add",
        description = "Adds a new configured interface")
public class InterfaceAddCommand extends AbstractRegionShellCommand {

    @Argument(index = 0, name = "port",
            description = "Device port that the interface is associated with",
            required = true, multiValued = false)
    @Completion(ConnectPointCompleter.class)
    private String connectPoint = null;

    @Argument(index = 1, name = "name", description = "Interface name",
            required = true, multiValued = false)
    @Completion(PlaceholderCompleter.class)
    private String name = null;

    @Option(name = "-m", aliases = "--mac",
            description = "MAC address of the interface",
            required = false, multiValued = false)
    private String mac = null;

    @Option(name = "-i", aliases = "--ip",
            description = "IP address configured on the interface\n" +
            "(e.g. 10.0.1.1/24). Can be specified multiple times.",
            required = false, multiValued = true)
    private String[] ips = null;

    @Option(name = "-v", aliases = "--vlan",
            description = "VLAN configured on the interface",
            required = false, multiValued = false)
    private String vlan = null;

    @Option(name = "-uw", aliases = "--upBandwidth",
            description = "upBandwidth configured on the interface,unit:Kbps",
            required = false, multiValued = false)
    private Integer upBandwidth = null;

    @Option(name = "-dw", aliases = "--downBandwidth",
            description = "downBandwidth configured on the interface,unit:Kbps",
            required = false, multiValued = false)
    private Integer downBandwidth = null;

    @Option(name = "-it", aliases = "--ISPType",
            description = "ISPType configured on the interface,1:CHINA_TELECOM,2:CHINA_MOBILE,3:CHINA_UNICOM",
            required = false, multiValued = false)
    private Integer ispType = null;

    @Override
    protected void doExecute() {
        //TODO 设备master连在中心，但区域目前工作正常；数据同步逻辑需梳理
        ConfigService configService = get(ConfigService.class);
        if (configService.getControllerRole() == ControllerRole.CENTER_CONTROLLER) {
            //当前是中心控制器
            doCenterExecute(getCliReplies());
        } else {
            //当前是区域控制器
            doRegionExecute();
        }
    }

    private void doRegionExecute() {
        InterfaceOperationService interfaceOperationService = get(InterfaceOperationService.class);
        try {
            interfaceOperationService.addWithCheck(connectPoint, name, mac, ips, vlan, upBandwidth, downBandwidth, ispType);
            print("Interface added");
        } catch (IllegalArgumentException e) {
            print("interface add failed,cause:" + e.getMessage());
        }
    }

    private void doCenterExecute(Map<String, String> cliReplies) {
        InterfaceAdminService interfaceAdminService = get(InterfaceAdminService.class);
        InterfaceOperationService interfaceOperationService = get(InterfaceOperationService.class);
        DeviceService deviceService = get(DeviceService.class);
        if (MapUtils.isEmpty(cliReplies)) {
            //当前中心控制器下无区域控制器,直接在当前节点执行添加逻辑
            doRegionExecute();
            return;
        }
        //区域返回的数据中有一个成功，则进行数据入库
        if (regionSuccess(cliReplies)) {
            interfaceAdminService.add(covert2Interface(interfaceOperationService, deviceService));
            print("Interface added");
        } else {
            print("regionController fail,infos:");
            cliReplies.forEach((k, v) -> {
                print("deviceId=" + k);
                print("info=" + v);
            });
        }
    }

    private boolean regionSuccess(Map<String, String> cliReplies) {
        int size = cliReplies.size();
        long addRibFailCount = cliReplies.values()
                .stream()
                .filter(resp -> resp.contains("Exception") || resp.contains("failed"))
                .count();
        //添加失败的数量不等于传人的数量，则代表成功
        return addRibFailCount != size;
    }

    private Interface covert2Interface(InterfaceOperationService interfaceOperationService, DeviceService deviceService) {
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

        ConnectPoint con = ConnectPoint.deviceConnectPoint(connectPoint);
        Device device = deviceService.getDevice(con.deviceId());
        ispType = interfaceOperationService.getDefaultIspTypeIfNull(ispType, con, device);

        return new Interface(name,
                ConnectPoint.deviceConnectPoint(connectPoint),
                ipAddresses, macAddr, vlanId, upBandwidth, downBandwidth, ispType, isConfig);
    }
}
