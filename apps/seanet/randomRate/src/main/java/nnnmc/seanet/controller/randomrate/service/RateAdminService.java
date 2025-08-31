package nnnmc.seanet.controller.randomrate.service;

import org.onosproject.net.DeviceId;
import java.util.Map;
import nnnmc.seanet.controller.randomrate.RateEntry;

public interface RateAdminService {
//    Set<RibEntry> adminList();
    void adminAdd(DeviceId deviceId, String rate,boolean isRflag);
    void adminDel(DeviceId deviceId, String rate);
    Map<DeviceId,RateEntry> adminList();
}