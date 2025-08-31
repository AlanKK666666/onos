package nnnmc.seanet.controller.iproute.service;

import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

import java.util.Set;

/**
 * @author puhaiyang
 * @since 2023/11/15 19:39
 * 发包service
 */
public interface PacketSendService {
    /**
     * 发送arp/ndp包
     *
     * @param deviceId      deviceId
     * @param ipAddressList ipAddressList
     */
    void sendArpNdp(DeviceId deviceId, Set<IpAddress> ipAddressList);
}
