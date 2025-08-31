package nnnmc.seanet.mobility3.hashmap;

import nnnmc.seanet.mobility3.hashmap.*;
import nnnmc.seanet.mobility3.utils.Config;
import nnnmc.seanet.mobility3.utils.StringUtils;
import nnnmc.seanet.mobility3.utils.Utils;

import java.util.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EidCnMap {
    private final Logger log = LoggerFactory.getLogger(getClass());
    public String deviceid="";
    private Map<String, ArrayList<HashMapData>> eidcnmap = new ConcurrentHashMap<String, ArrayList<HashMapData>>();
    public EidCnMap(String deviceId)
    {
        this.deviceid = new String(deviceId);
        eidcnmap.clear();
    }

    public void put(String eid,HashMapData data){    
        ArrayList<HashMapData> datamap = eidcnmap.get(eid);
        String dsteid = StringUtils.bytesToHexString(data.getDstEid());
        if(datamap==null){
            datamap = new ArrayList<HashMapData>();
            datamap.add(data);
            eidcnmap.put(eid,datamap);
            log.debug("EidCnMap init ,then add data srceid={},dsteid={}",eid,dsteid);
        }
        else
        {
            int is_exist = 0;
            for(int i = 0; i< datamap.size();i++){
                HashMapData hmdata = datamap.get(i);
                if(Utils.mob_memcmp(data.dsteid,hmdata.dsteid, 20)==0){
                    is_exist = 1;
                    if(Utils.mob_memcmp(data.dstna,hmdata.dstna, 16)!=0){
                        log.debug("update srceid={},dsteid={} dst na={}  and creation_time",eid,dsteid,StringUtils.bytesToHexString(data.dstna));
                        System.arraycopy(data.dstna,0,hmdata.dstna,0,16);
                        hmdata.creation_time = data.creation_time;
                        datamap.set(i,hmdata);
                    }
                }
            }
            if(is_exist==0){
                log.debug("EidCnMap add data srceid={},dsteid={}",eid,dsteid);
                datamap.add(data);
            }

        }
    }

    public void remove(String eid){
        ArrayList<HashMapData> datamap = eidcnmap.get(eid);
        if(datamap!=null){
            for(int i = 0; i< datamap.size();i++){
                HashMapData data = datamap.get(i);
                log.debug("EidCnMap remove cndata srceid={},dsteid={}",eid,StringUtils.bytesToHexString(data.dsteid));
                datamap.remove(i);
                i--;
            }
            eidcnmap.remove(eid);
        }
        else
        {
            //log.debug("EidCnMap is null");
        }
    }

    public int remove(String srceid,byte[] dsteid){
        int ret = -1;
        ArrayList<HashMapData> datamap = eidcnmap.get(srceid);
        //String dsteid_str = StringUtils.bytesToHexString(dsteid);
        if(datamap!=null){
            for(int i = 0; i< datamap.size();i++){
                HashMapData data = datamap.get(i);
                if(Utils.mob_memcmp(data.dsteid,dsteid, 20)==0){
                    log.debug("EidCnMap remove spec srceid={},dsteid={}",srceid,StringUtils.bytesToHexString(dsteid));
                    datamap.remove(i);
                    ret = 0;
                    break;
                }

            }
            if(datamap.size()==0){
                log.debug("EidCnMap datamap.size()=0  remove srceid={}",srceid);
                eidcnmap.remove(srceid);
                ret = 1;
            }
        }
        else
        {
            //log.debug("EidCnMap is null");
        }
        return ret;
    }

    public ArrayList<HashMapData> lookup(String eid){
        ArrayList<HashMapData> datamap = eidcnmap.get(eid);
        return datamap;
    }

    public void checktimeout(long timeout){
        Set<String> srcEidkeys = eidcnmap.keySet();
        if(srcEidkeys!=null){
            Iterator<String> iterator1 = srcEidkeys.iterator();
            while (iterator1.hasNext()) {
                String srceid = iterator1.next();
                ArrayList<HashMapData> datamap = eidcnmap.get(srceid);
                if(datamap!=null){
                    for(int i = 0; i< datamap.size();i++){
                        HashMapData hmdata = datamap.get(i);
                        long currenttime = System.currentTimeMillis();
                        if(currenttime-hmdata.creation_time> timeout){ //超时表项，把HashMapData数据清掉
                            hmdata.has_expire_time = 1;
                            log.debug("EidCnMap checktimeout remove cndata srceid={},dsteid={}",srceid,StringUtils.bytesToHexString(hmdata.dsteid));
                            datamap.remove(i);
                            i--;
                        }
                    }
                    if(datamap.size()==0){
                        log.debug("EidCnMap checktimeout datamap.size()=0  remove srceid={}",srceid);
                        eidcnmap.remove(srceid);
                    }
                }                    
            }                
        }
    }

    public void release()
    {
        Set<String> srcEidkeys = eidcnmap.keySet();
        if(srcEidkeys!=null){
            Iterator<String> iterator1 = srcEidkeys.iterator();
            while (iterator1.hasNext()) {
                String srceid = iterator1.next();
                ArrayList<HashMapData> datamap = eidcnmap.get(srceid);
                if(datamap!=null){
                    for(int i = 0; i< datamap.size();i++){
                        datamap.remove(i);
                        i--;
                    }
                    if(datamap.size()==0){
                        log.debug("EidCnMap releases datamap.size()=0  remove srceid={}",srceid);
                        eidcnmap.remove(srceid);
                    }
                }
            }
        }
    }
}
