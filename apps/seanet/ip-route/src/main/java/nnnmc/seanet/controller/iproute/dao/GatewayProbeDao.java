package nnnmc.seanet.controller.iproute.dao;

import nnnmc.seanet.controller.iproute.bean.GatewayProbe;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

/**
 * @author puhaiyang
 * @since 2023/12/01 10:00
 * GatewayProbeDao
 */
public interface GatewayProbeDao {
    /**
     * get
     *
     * @param deviceId  deviceId
     * @param ipAddress ipAddress
     * @return GatewayProbe
     */
    GatewayProbe get(DeviceId deviceId, IpAddress ipAddress);

    /**
     * update
     *
     * @param gatewayProbe gatewayProbe
     * @return updated count
     */
    long update(GatewayProbe gatewayProbe);

    /**
     * add
     *
     * @param gatewayProbe gatewayProbe
     * @return inserted count
     */
    boolean add(GatewayProbe gatewayProbe);

    /**
     * delete
     *
     * @param gatewayProbe gatewayProbe
     * @return deleted count
     */
    long del(GatewayProbe gatewayProbe);
}
