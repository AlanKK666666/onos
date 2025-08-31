package nnnmc.seanet.controller.util;
	
import org.onosproject.net.DeviceId;

public class CheckDevice {
	
	public static boolean checkPof(DeviceId deviceId) {
		if(deviceId.toString().startsWith("pof")) {
            return true;
        }
	       
	    return false;
	}

	public static boolean checkP4(DeviceId deviceId) {
		if(deviceId.toString().startsWith("device")) {
			return true;
		}

		return false;
	}

	public static boolean checkPofStr(String deviceId) {
		if(deviceId.startsWith("pof")) {
			return true;
		}

		return false;
	}

	public static boolean checkP4Str(String deviceId) {
		if(deviceId.startsWith("device")) {
			return true;
		}

		return false;
	}
}

