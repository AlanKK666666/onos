package nnnmc.seanet.mobility3.task.mobmanager;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.TimerTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import nnnmc.seanet.mobility3.utils.StringUtils;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;


public class MobManagerTask extends TimerTask { //移动管理任务
    private final Logger log = LoggerFactory.getLogger(getClass());

    public void run() {
        ArrayList<MobManagerMap> deviceManagerMap = MobManagerList.getDeviceManagerMap();
        if(deviceManagerMap==null)
            return;
        for(int i=0;i<deviceManagerMap.size();i++){
            MobManagerMap mmap = deviceManagerMap.get(i);
            if (mmap != null) {
                Map<String, MobManager> managerMap = mmap.mm();
                Set<String> keys2 = managerMap.keySet();
                if(keys2==null)
                    return;
                Iterator<String> iterator2 = keys2.iterator();
                while (iterator2.hasNext()) {
                    String eid = iterator2.next();
                    MobManager manager = managerMap.get(eid);
                    if(manager!=null){
                        long nowtime = System.currentTimeMillis();
                        if (nowtime >= manager.manager_end_time) {
                            manager.delCnList();//删除cnlist
                            //其他需要清理/停止的动作待添加TODO
                            log.info("Mobility ManagerTask Del Eid:{}",eid);
                            managerMap.remove(eid);//删除这个节点
                        } else {                    
                            if (nowtime >= manager.m2_again_time && manager.m2_status == 1) {
                                //log.debug("Mobility ManagerTask nowtime={},manager_end_time={}",nowtime,manager.manager_end_time);
                                log.debug("Mobility ManagerTask reschedule_m2 Eid:{}",eid);
                                manager.reschedule_m2();
                            }
                            /*if(nowtime>=manager.cn_again_time&& manager.cn_status == 1){
                                //log.debug("Mobility ManagerTask nowtime={},manager_end_time={}",nowtime,manager.manager_end_time);
                                //log.debug("Mobility ManagerTask reschedule_cnx Eid:{}",eid);
                                manager.reschedule_cnx();
                            }*/
                        }
                    }
                }
            }
        }
    }
}
