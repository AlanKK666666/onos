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

import org.apache.commons.collections.MapUtils;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Completion;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cfg.ControllerRole;
import org.onosproject.cli.AbstractRegionShellCommand;
import org.onosproject.cli.net.completer.InterfaceNameCompleter;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.intf.InterfaceAdminService;
import org.onosproject.net.intf.InterfaceService;

import java.util.Map;

/**
 * Removes an interface configuration.
 */
@Service
@Command(scope = "onos", name = "interface-remove",
        description = "Removes a configured interface")
public class InterfaceRemoveCommand extends AbstractRegionShellCommand {

    @Argument(index = 0, name = "connectPoint",
            description = "Connect point of the interface",
            required = true, multiValued = false)
    @Completion(ConnectPointCompleter.class)
    private String connectPoint = null;

    @Argument(index = 1, name = "name",
            description = "Interface name",
            required = true, multiValued = false)
    @Completion(InterfaceNameCompleter.class)
    private String name = null;

    @Override
    protected void doExecute() {
        InterfaceAdminService interfaceAdminService = get(InterfaceAdminService.class);
        InterfaceService interfaceService = get(InterfaceService.class);
        ConfigService configService = get(ConfigService.class);

        if (configService.getControllerRole() == ControllerRole.CENTER_CONTROLLER) {
            //当前是中心控制器
            doCenterExecute(getCliReplies(), interfaceAdminService, interfaceService);
        } else {
            //当前是区域控制器
            doRegionExecute(interfaceAdminService, interfaceService);
        }
    }

    private Boolean doRemove(InterfaceAdminService interfaceAdminService, InterfaceService interfaceService) {
        ConnectPoint connPint;
        try {
            connPint = ConnectPoint.deviceConnectPoint(connectPoint);
        } catch (IllegalArgumentException e) {
            print(e.getMessage());
            return false;
        }

        if (interfaceService.getInterfaceByName(connPint, name) == null) {
            print("err,Interface removed failed, no interface named " + name + " on " + connPint);
            return false;
        }

        boolean success = interfaceAdminService.remove(connPint, name);
        if (success) {
            print("operation successful,Interface removed");
        } else {
            print("operation successful,Unable to remove interface");
        }
        return success;
    }

    private void doRegionExecute(InterfaceAdminService interfaceAdminService, InterfaceService interfaceService) {
        doRemove(interfaceAdminService, interfaceService);
    }

    private void doCenterExecute(Map<String, String> cliReplies, InterfaceAdminService interfaceAdminService, InterfaceService interfaceService) {
        if (MapUtils.isEmpty(cliReplies)) {
            //当前中心控制器下无区域控制器,直接进行数据入库
            doRemove(interfaceAdminService, interfaceService);
        } else {
            if (regionSuccess(cliReplies)) {
                doRemove(interfaceAdminService, interfaceService);
            }
        }
    }

    private boolean regionSuccess(Map<String, String> cliReplies) {
        return true;
    }

}
