package nnnmc.seanet.controller.iproute.service;

import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;

/**
 * @author puhaiyang
 * @since 2023/11/20 10:54
 * BasicTableService
 */
public interface BasicTableService {
    /**
     * installTable<br>
     * 下发local_check表/以太表/ipv4表/ipv6表/源ip表表项
     *
     * @param deviceId deviceId
     * @param intf     intf
     * @param install  install/uninstall
     */
    void installUninstallTable(DeviceId deviceId, Interface intf, boolean install);

    /**
     * installTable<br>
     * 下发下发local_check表/以太表/ipv4表/ipv6表/源ip表表项
     *
     * @param deviceId deviceId
     * @param install  install/uninstall
     */
    @Deprecated
    void installUninstallTable(DeviceId deviceId, boolean install);
}
