package nnnmc.seanet.controller.rib;

import com.fasterxml.jackson.databind.JsonNode;

import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

public interface PingService {
    JsonNode ping(DeviceId deviceId,IpAddress host);
    void pingAllRequest();
    JsonNode pingAllResponse();
}
