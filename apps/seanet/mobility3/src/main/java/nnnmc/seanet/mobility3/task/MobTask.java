package nnnmc.seanet.mobility3.task;

import nnnmc.seanet.mobility3.hashmap.*;
import nnnmc.seanet.mobility3.task.mobcnInfo.MobCnInfoTask;
import nnnmc.seanet.mobility3.task.mobmanager.MobManagerTask;
import nnnmc.seanet.mobility3.task.mobseaep.MobSeaepTask;
import nnnmc.seanet.mobility3.utils.Config;
import nnnmc.seanet.mobility3.utils.StringUtils;


import java.util.Timer;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Set;
import java.util.Iterator;
import java.util.Map;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import nnnmc.seanet.mobility3.task.mobseaep.MobSeaepList;
import nnnmc.seanet.mobility3.task.mobmanager.MobManagerList;

public class MobTask {    
    private static final Logger log = LoggerFactory.getLogger(MobTask.class);
    private static Timer mobManagerTimer = null;
    private static Timer mobSeaepTimer = null;
    private static Timer mobCnInfoTimer = null;
    private static Timer mobM1SentTimer = null;
    private static final int HASHMAP_SIZE = 65535;//0xFFFFF;//2^20
	private static DeviceIdMap cnhashMap;//cn hashmap
	private static DeviceIdMap m1SentMap;//m1 sent map for m1-ack
    public static void init(){ //初始化相关
        cnhashMap = new DeviceIdMap();
        m1SentMap = new DeviceIdMap();
        MobSeaepList.init();
        MobManagerList.init();
        run();
    }

    public static void run(){
        mobManagerTimer = new Timer();
        mobSeaepTimer = new Timer();
        mobCnInfoTimer = new Timer();
        mobM1SentTimer = new Timer();
        mobManagerTimer.schedule(new MobManagerTask(),0,1);//每10ms执行一次任务
        mobSeaepTimer.schedule(new MobSeaepTask(),0,1);//每1ms执行一次任务
        mobCnInfoTimer.schedule(new MobCnInfoTask(cnhashMap,Config.MOB_HASH_ENTRY_TIMEOUT),0,1000);//每1s 执行一次任务        
        mobM1SentTimer.schedule(new MobCnInfoTask(m1SentMap,Config.M1_SENT_ENTRY_TIMEOUT),0,1000);//每1s 执行一次任务
    }

    public static void fini()
    {
        mobManagerTimer.cancel();
        mobSeaepTimer.cancel();
        mobCnInfoTimer.cancel();
        cnhashMap.release();
        m1SentMap.release();
        MobSeaepList.fini();
        MobManagerList.fini();
    }

    public static /*synchronized*/ void addCNToHashMap(DeviceId deviceId,byte[] srceid,byte[] dsteid,byte[] dstna)
    {
        log.debug("MobTask addCNToHashMap deviceId={} add cndata, srceid={},dsteid={},dstna={}",deviceId,StringUtils.bytesToHexString(srceid)
                    ,StringUtils.bytesToHexString(dsteid),StringUtils.bytesToHexString(dstna));
        cnhashMap.addDataToHashMap(deviceId.toString(), srceid, dsteid, dstna);        
    }

    //删除参数指定的srceid==eid的CN
    public static /*synchronized*/ void delCNInHashMap(DeviceId deviceId,byte[] eid)
    {
        cnhashMap.delDataInHashMap(deviceId.toString(), eid);
    }

    public static /*synchronized*/ ArrayList<HashMapData> getCnInHashMap(DeviceId deviceId,byte[] eid){
        return cnhashMap.getDataInHashMap(deviceId.toString(), eid);
    }

    //删除参数指定的srceid和dsteid的CN
    public static /*synchronized*/ void delCNInHashMap(DeviceId deviceId,byte[] srceid,byte[] dsteid)
    {
        int ret = cnhashMap.delDataInHashMap(deviceId.toString(), srceid,dsteid);
    }

    public static /*synchronized*/ void addM1SentToHashMap(DeviceId deviceId,byte[] srceid,byte[] dsteid,byte[] dstna)
    {
        log.debug("MobTask addM1SentToHashMap deviceId={} add cndata, srceid={},dsteid={},dstna={}",deviceId,StringUtils.bytesToHexString(srceid)
                    ,StringUtils.bytesToHexString(dsteid),StringUtils.bytesToHexString(dstna));
        m1SentMap.addDataToHashMap(deviceId.toString(), srceid, dsteid, dstna);        
    }
    
    //删除参数指定的srceid和dsteid的CN
    public static /*synchronized*/ int delM1SentInHashMap(DeviceId deviceId,byte[] srceid,byte[] dsteid)
    {
        int ret= m1SentMap.delDataInHashMap(deviceId.toString(), srceid,dsteid);
        log.debug("MobTask delM1SentInHashMap deviceId={} add cndata, srceid={},dsteid={}, ret = {}",deviceId,StringUtils.bytesToHexString(srceid)
                ,StringUtils.bytesToHexString(dsteid),ret);
        return ret;
    }

    public static void addDevice(DeviceId deviceId)
    {
        MobSeaepList.addDevice(deviceId.toString());        
        MobManagerList.addDevice(deviceId.toString());
        cnhashMap.addDevice(deviceId.toString());
        m1SentMap.addDevice(deviceId.toString());
    }
}
