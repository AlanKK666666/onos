package nnnmc.seanet.mobility3.task.mobseaep;
import java.util.TimerTask;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import nnnmc.seanet.mobility3.utils.StringUtils;
import java.util.ArrayList;

public class MobSeaepTask extends TimerTask { //解析任务
    private final Logger log = LoggerFactory.getLogger(getClass());
    public void run() {
        ArrayList<MobSeaepMap> deviceSeaepMap = MobSeaepList.getDeviceSeaepMap();
        //log.info("MobSeaepTask devicesize={}",deviceSeaepMap.size());
        for(int i=0;i<deviceSeaepMap.size();i++){
            MobSeaepMap mseapm = deviceSeaepMap.get(i);
            if (mseapm != null) {
                Map<String, MobSeaep> seaepMap = mseapm.mm();
                Set<String> keys2 = seaepMap.keySet();
                if(keys2==null)
                    return;
                Iterator<String> iterator2 = keys2.iterator();
                while (iterator2.hasNext()) {
                    String eid = iterator2.next();
                    MobSeaep node = seaepMap.get(eid);
                    if(node!=null){
                        long nowtime = System.currentTimeMillis();
                        if (nowtime >= node.task_expire_time) {
                            log.info("Mobility MobSeaepTask Del Eid:{},removetime:{}",eid,System.currentTimeMillis());
                            seaepMap.remove(eid);//删除这个节点
                        } else {
                            if (nowtime >= node.task_excute_time && node.res_status == 1) {
                                log.debug("Mobility MobSeaepTask reschedule_seaep Eid:{}",eid);
                                node.reschedule_mob_seaep(0);
                            }
                        }
                    }
                }
            }
        }
    }
}
