package nnnmc.seanet.controller.iproute.service;

import org.onosproject.net.Device;

/**
 * @author puhaiyang
 * @since 2024/1/12 13:54
 * IpRouteAppService
 */
public interface IpRouteAppService {
    /**
     * 进行设备初始化
     *
     * @param device device
     */
    void initDevice(Device device);
}
