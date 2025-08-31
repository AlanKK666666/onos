package nnnmc.seanet.mobility3.task.mobmanager;
import java.util.ArrayList;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MobManagerMap {
    private final Logger log = LoggerFactory.getLogger(getClass());
    public String deviceid="";
    private Map<String, MobManager> mManagermap = new ConcurrentHashMap<String, MobManager>();
    public MobManagerMap(String deviceId)
    {
        this.deviceid = new String(deviceId);
        mManagermap.clear();
    }

     public void put(String eid,MobManager data){
        mManagermap.put(eid,data);
    }

    public void remove(String eid){
        MobManager data = mManagermap.get(eid);
        if(data!=null){
            mManagermap.remove(eid);
        }
    }

    public MobManager get(String eid){
        MobManager data = mManagermap.get(eid);
        if(data!=null){
            return data;
        }
        return null;
    }

    public Map<String, MobManager> mm()
    {
        return mManagermap;
    }
}

