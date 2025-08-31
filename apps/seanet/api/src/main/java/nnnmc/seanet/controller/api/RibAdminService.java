package nnnmc.seanet.controller.api;

import java.util.Set;
import org.onosproject.net.DeviceId;

public interface RibAdminService {
	Set<RibEntry> adminList();
    void adminAdd(RibEntry entry);
    void adminDel(RibEntry entry);
    
    Set<RibEntry> drRibEntryListByDeviceId(DeviceId deviceId);
}
