package nnnmc.seanet.mobility3.task.mobmanager;

import nnnmc.seanet.mobility3.utils.Utils;

import java.util.ArrayList;
import java.util.Iterator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import nnnmc.seanet.mobility3.utils.StringUtils;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;


public class MobManagerList {    
    private static ArrayList<MobManagerMap> mManagerMaps = new ArrayList<MobManagerMap>();
    private static final Logger log = LoggerFactory.getLogger(MobManagerList.class);
    public static void init(){
        mManagerMaps.clear();
    }

    private static MobManagerMap getManagerMap(String deviceId){
        MobManagerMap mmap = null;
        for(int i=0;i<mManagerMaps.size();i++){
            mmap = mManagerMaps.get(i);
            if(mmap!=null&&mmap.deviceid.equals(deviceId))
                return mmap;
        }
        return null;
    }

    public static void addDevice(String deviceId){
        MobManagerMap mmap = getManagerMap(deviceId);
        if(mmap==null){
            //not found to add new one
            mmap = new MobManagerMap(deviceId);
            mManagerMaps.add(mmap);
            log.info("MobManagerList addDevice deviceId={},size={}",deviceId,mManagerMaps.size());
        }
    }

    public /*synchronized*/ static void add(String deviceId,MobManager manager){
        String eid = StringUtils.bytesToHexString(manager.eid);
        MobManagerMap mmap = getManagerMap(deviceId);
        if(mmap==null){
            //not found to add new one
            mmap = new MobManagerMap(deviceId);
            log.info("MobManagerList add new MobManagerMap  in deviceId={},eid={}, addtime={} ",deviceId,eid,System.currentTimeMillis());
            mManagerMaps.add(mmap);
        }
        if(mmap!=null){
            log.info("MobManagerList add in deviceId={},eid={},addtime={} ",deviceId,eid,System.currentTimeMillis());
            mmap.put(eid,manager);//相同key 会覆盖？？
        } 
    }

    public /*synchronized*/ static void del(String deviceId,byte[] eid){    
        MobManagerMap mmap = getManagerMap(deviceId);
        if(mmap!=null){
            String eid_str = StringUtils.bytesToHexString(eid);
            log.debug("MobManagerList del data deviceId={},eid={}",deviceId,eid_str);
            mmap.remove(eid_str);
        }
        else
        {
            log.error("[mob app] MobManagerList del is null");
        }
    }

    public static MobManager get(String deviceId,byte[] eid){
        //log.info("[mob app] MobManagerList get deviceId {}",deviceId);
        MobManagerMap mmap = getManagerMap(deviceId);
        if(mmap==null){
            log.error("[mob app] MobManagerList get deviceId {} is null",deviceId);
            return null;
        }
        String eid_str = StringUtils.bytesToHexString(eid);
        MobManager node = mmap.get(eid_str);
        if(node!=null){
            //log.debug("MobManagerList get eid={} OK",eid_str); 
            return node;
        }
        return null;
    }

    public static ArrayList<MobManagerMap> getDeviceManagerMap()
    {
        return mManagerMaps;
    }

    public static void fini(){
        log.info("MobManagerList  fini devicesize={}",mManagerMaps.size());
        for(int i=0;i<mManagerMaps.size();i++){
            MobManagerMap mmap = mManagerMaps.get(i);
            if (mmap != null) {
                Map<String, MobManager> managerMap = mmap.mm();
                Set<String> keys2 = managerMap.keySet();
                if(keys2==null)
                    return;
                Iterator<String> iterator2 = keys2.iterator();
                while (iterator2.hasNext()) {
                    String eid = iterator2.next();
                    log.debug("Mobility ManagerTask remove Eid:{}",eid);
                    managerMap.remove(eid);//删除这个节点
                }
            }
        }
        mManagerMaps.clear();
    }
}
