package org.onosproject.net.intf;

import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;

/**
 * @author puhaiyang
 * @since 2024/2/4 17:08
 * InterfaceOperationService<br>
 * <pre>
 *  由于在interfaceManager中注入hostService会导致平台无法启动，猜测是由于interfaceService和hostService引用冲突导致；
 *  单独提供此接口以实现configFile和cli使用同一套校验逻辑
 * </pre>
 */
public interface InterfaceOperationService {
    /**
     * Adds a new interface configuration to the system.
     *
     * @throws IllegalArgumentException arg check fail
     */
    void addWithCheck(String connectPoint, String name, String mac, String[] ips, String vlan,
                      Integer upBandwidth, Integer downBandwidth, Integer ispType) throws IllegalArgumentException;

    /**
     * 如果ispType为空,则获取默认的ispType
     *
     * @param ispType ispType
     * @param con     con
     * @param device  device
     * @return ispType
     */
    Integer getDefaultIspTypeIfNull(Integer ispType, ConnectPoint con, Device device);
}
