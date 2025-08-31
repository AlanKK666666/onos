package nnnmc.seanet.multicast3;

import org.onosproject.net.DeviceId;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MST {
	//mcast source info
	public DeviceId deviceid;
	public String mcasteid;
	public String sourceip;
	public Long due;
	
	//private static long MSTNXTIPDueTime = 210*1000;//210s

    private final Logger log = LoggerFactory.getLogger(getClass());

    // byte[] -> string 
    public static String bytesToHexString(byte[] src)
    {
        StringBuilder stringBuilder = new StringBuilder("");
        if (src == null || src.length <= 0) 
        {
            return null;
        }
        
        for (int i = 0; i < src.length; i++) 
        {
            int v = src[i] & 0xFF;
            String hv = Integer.toHexString(v);
            if (hv.length() < 2) 
            {
                stringBuilder.append(0);
            }
            stringBuilder.append(hv);
        }

        return stringBuilder.toString();

    }

	public MST(DeviceId in_deviceid,String in_mcasteid,String in_sourceip,Long duetime) {
		deviceid = in_deviceid;
		mcasteid = in_mcasteid;
		sourceip = in_sourceip;
		due = duetime;
	}

	public synchronized DeviceId getDeviceId() {
		return deviceid;
	}

	public synchronized void setSourceIp(String in_sourceip) {
		sourceip = in_sourceip;
	}

	public synchronized String getSourceIp() {
		return sourceip;
	}

	public synchronized String getEid() {
		return mcasteid;
	} 

	public synchronized void updateDue(Long duetime) {
		due = duetime;
	}
	
	public synchronized void showMSTInfo(){
		log.info("[MST]EID:{}",mcasteid);
		log.info("[MST]DeviceID:{}",deviceid);
		log.info("[MST]SourceIP:{}",sourceip);
	}
}
