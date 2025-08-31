package nnnmc.seanet.mobility3.hashmap;

import nnnmc.seanet.mobility3.hashmap.*;
import nnnmc.seanet.mobility3.utils.StringUtils;
import nnnmc.seanet.mobility3.utils.Utils;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.ArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class DeviceIdMap {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private ArrayList<EidCnMap> mEidCnMaps;
    public DeviceIdMap()
    {
       this.mEidCnMaps = new ArrayList<EidCnMap>();
    }

    public void addDevice(String deviceId){
        EidCnMap eidCnMap = getEidCnMap(deviceId);
        if(eidCnMap==null){
            //not found to add new one
            log.info("DeviceIdMap addDevice deviceId={} ",deviceId);
            eidCnMap = new EidCnMap(deviceId);
            mEidCnMaps.add(eidCnMap);
        }
    }
    private EidCnMap getEidCnMap(String deviceId){
        EidCnMap eidmap = null;
        for(int i=0;i<mEidCnMaps.size();i++){
            eidmap = mEidCnMaps.get(i);
            if(eidmap!=null&&eidmap.deviceid.equals(deviceId))
                return eidmap;
        }
        return null;
    }

    public void addDataToHashMap(String deviceId,byte[] srceid,byte[] dsteid,byte[] dstna)
    {
        EidCnMap eidCnMap = getEidCnMap(deviceId);
        if(eidCnMap==null){
            //not found to add new one
            eidCnMap = new EidCnMap(deviceId);
            mEidCnMaps.add(eidCnMap);
        }
        if(eidCnMap!=null){
            String srceid_str = StringUtils.bytesToHexString(srceid);
            String dsteid_str = StringUtils.bytesToHexString(dsteid);
            String dstna_str = StringUtils.bytesToHexString(dstna);
            HashMapData hmd= new HashMapData(srceid,dsteid,dstna);
            log.debug("DeviceIdMap deviceId={} add cndata, srceid={},dsteid={},dstna={}",deviceId,srceid_str
                ,dsteid_str,dstna_str);
            eidCnMap.put(srceid_str,hmd);//相同key 会检查更新
        } 
    }

    //删除参数指定的srceid==eid的data
    public void delDataInHashMap(String deviceId,byte[] eid)
    {
        String srceid_str = StringUtils.bytesToHexString(eid);
        log.debug("DeviceIdMap del deviceId={},eid={}",deviceId,srceid_str);
        EidCnMap eidCnMap = getEidCnMap(deviceId);
        if(eidCnMap!=null) {
            eidCnMap.remove(srceid_str);
        }
        //else
           //log.info("DeviceIdMap is null");
    }

    public ArrayList<HashMapData> getDataInHashMap(String deviceId, byte[] eid){
        String srceid_str = StringUtils.bytesToHexString(eid);
        ///log.info("DeviceIdMap get deviceId={},eid={}",deviceId,srceid_str);
        EidCnMap eidCnMap = getEidCnMap(deviceId);
        if(eidCnMap!=null)
            return eidCnMap.lookup(srceid_str);
        //log.info("DeviceIdMap is null");
        return null;
    }

    //删除参数指定的srceid和dsteid的CN
    public int delDataInHashMap(String deviceId,byte[] srceid,byte[] dsteid)
    {
        int ret = -1;
        String srceid_str = StringUtils.bytesToHexString(srceid);
        log.debug("DeviceIdMap del deviceId={},srceid={},dsteid={}",deviceId,srceid_str,StringUtils.bytesToHexString(dsteid));
        EidCnMap eidCnMap = getEidCnMap(deviceId);
        if(eidCnMap!=null) {
            ret = eidCnMap.remove(srceid_str, dsteid);
        }
        return ret;
    }

    public void checktimeout(long timeout) {
        EidCnMap eidmap;
        for(int i=0;i<mEidCnMaps.size();i++){
            eidmap = mEidCnMaps.get(i);
            if (eidmap != null) {
                eidmap.checktimeout(timeout);
            }
        }
    }

    public void release()
    {
        EidCnMap eidmap;
        for(int i=0;i<mEidCnMaps.size();i++){
            eidmap = mEidCnMaps.get(i);
            if (eidmap != null) {
                eidmap.release();
            }
        }
    }
}
