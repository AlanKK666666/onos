package nnnmc.seanet.mobility3.task.mobcnInfo;

import nnnmc.seanet.mobility3.hashmap.DeviceIdMap;
import java.util.Set;
import java.util.Iterator;
import java.util.Map;


import java.util.TimerTask;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MobCnInfoTask extends TimerTask { //对端信息表任务
    private final Logger log = LoggerFactory.getLogger(getClass());

    private DeviceIdMap deviceIdMap;
    private long entrytimeout;
    public MobCnInfoTask(DeviceIdMap    deviceIdMap,long timeout){
        this.deviceIdMap = deviceIdMap;
        this.entrytimeout = timeout;
    }

    public void run() {
        if(deviceIdMap!=null)
            deviceIdMap.checktimeout(entrytimeout);
    }
}
