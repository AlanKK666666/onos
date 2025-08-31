package nnnmc.seanet.mobility3.task.mobseaep;

import nnnmc.seanet.mobility3.utils.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import nnnmc.seanet.mobility3.utils.StringUtils;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;

public class MobSeaepList {
    private static ArrayList<MobSeaepMap> mSeaepMaps = new ArrayList<MobSeaepMap>();
    private static final Logger log = LoggerFactory.getLogger(MobSeaepList.class);
    public static void init(){
        mSeaepMaps.clear();
    }

    private static MobSeaepMap getSeaepMap(String deviceId){
        //log.info("MobSeaepList getSeaepMap deviceId={},mSeaepMaps.size()={}",deviceId,mSeaepMaps.size());
        MobSeaepMap seaepmap = null;
        for(int i=0;i<mSeaepMaps.size();i++){
            seaepmap = mSeaepMaps.get(i);
            if(seaepmap!=null&&seaepmap.deviceid.equals(deviceId)){
                //log.info("MobSeaepList getSeaepMap get deviceId={} ok",deviceId);
                return seaepmap;
            }
        }
        //log.info("MobSeaepList getSeaepMap get deviceId={} failed",deviceId);
        return null;
    }
    
    public static void addDevice(String deviceId){
        MobSeaepMap seaepmap = getSeaepMap(deviceId);
        if(seaepmap==null){
            //not found to add new one            
            seaepmap = new MobSeaepMap(deviceId);
            mSeaepMaps.add(seaepmap);
            log.info("MobSeaepList addDevice deviceId={},size={}",deviceId,mSeaepMaps.size());
        }
    }

    public /*synchronized*/ static void add(String deviceId,MobSeaep node){
        String eid = StringUtils.bytesToHexString(node.eid);
        MobSeaepMap seaepmap = getSeaepMap(deviceId);
        if(seaepmap==null){
            //not found to add new one
            seaepmap = new MobSeaepMap(deviceId);
            log.info("MobSeaepList add new MobSeaepMap  in deviceId={},eid={}, addtime={} ",deviceId,eid,System.currentTimeMillis());
            mSeaepMaps.add(seaepmap);
        }
        if(seaepmap!=null){
            log.info("MobSeaepList add or update in deviceId={},eid={} addtime={} ",deviceId,eid,System.currentTimeMillis());
            seaepmap.put(eid,node);//相同key 会覆盖？？
        } 
    }
    
    public /*synchronized*/ static void del(String deviceId,byte[] eid){
        MobSeaepMap seaepmap = getSeaepMap(deviceId);
        if(seaepmap!=null){
            String eid_str = StringUtils.bytesToHexString(eid);
            log.debug("MobSeaepList del data deviceId={},eid={}",deviceId,eid_str);
            seaepmap.remove(eid_str);
        }
        else
        {
            log.error("[mob app] MobSeaepList del is null");
        }
    }

    public /*synchronized*/ static MobSeaep get(String deviceId,byte[] eid){
        String eid_str = StringUtils.bytesToHexString(eid);
        //log.info("MobSeaepList get deviceId={},eid={}",deviceId,eid_str);
        MobSeaepMap seaepmap = getSeaepMap(deviceId);
        if(seaepmap==null){
            log.error("MobSeaepList get deviceId={} is null. get time:{}",deviceId,System.currentTimeMillis());
            return null;
        }
        
        MobSeaep node = seaepmap.get(eid_str);
        if(node!=null){
            //log.debug("MobSeaepList get eid={} OK",eid_str); 
            return node;
        }
        return null;
    }
    
    public static ArrayList<MobSeaepMap> getDeviceSeaepMap()
    {
        return mSeaepMaps;
    }

    public static void fini(){
        log.info("MobSeaepList  fini devicesize={}",mSeaepMaps.size());
        for(int i=0;i<mSeaepMaps.size();i++){
            MobSeaepMap mseapm = mSeaepMaps.get(i);
            if (mseapm != null) {
                Map<String, MobSeaep> seaepMap = mseapm.mm();
                Set<String> keys2 = seaepMap.keySet();
                if(keys2==null)
                    return;
                Iterator<String> iterator2 = keys2.iterator();
                while (iterator2.hasNext()) {
                    String eid = iterator2.next();
                    log.info("Mobility MobSeaepList fini removel Eid:{}",eid);
                    seaepMap.remove(eid);//删除这个节点
                }
            }
        }
        mSeaepMaps.clear();
    }
}
