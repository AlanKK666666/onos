package nnnmc.seanet.mobility3.task.mobseaep;
import java.util.ArrayList;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MobSeaepMap {
    private final Logger log = LoggerFactory.getLogger(getClass());
    public String deviceid="";
    private Map<String, MobSeaep> mSeaepmap = new ConcurrentHashMap<String, MobSeaep>();
    public MobSeaepMap(String deviceId)
    {
        this.deviceid = new String(deviceId);
        mSeaepmap.clear();
    }

     public void put(String eid,MobSeaep data){
        mSeaepmap.put(eid,data);
    }

    public void remove(String eid){
        MobSeaep data = mSeaepmap.get(eid);
        if(data!=null){
            mSeaepmap.remove(eid);
        }
    }

    public MobSeaep get(String eid){
        MobSeaep data = mSeaepmap.get(eid);
        if(data!=null){
            //log.info("MobSeaepMap  get eid={} return data {}",data);
            return data;
        }
        //log.error("MobSeaepMap  get eid={} return null",eid);
        return null;
    }

    public Map<String, MobSeaep> mm()
    {
        return mSeaepmap;
    }
}