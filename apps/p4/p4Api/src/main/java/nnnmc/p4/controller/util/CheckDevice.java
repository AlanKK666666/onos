package nnnmc.p4.controller.util;

import org.onosproject.net.DeviceId;

public class CheckDevice {
	
	public static boolean checkP4(DeviceId deviceId) {
		if(deviceId.toString().startsWith("device")) {
            return true;
        }
	       
	    return false;
	}
}
