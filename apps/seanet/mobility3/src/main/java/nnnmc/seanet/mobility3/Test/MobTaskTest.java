package nnnmc.seanet.mobility3.Test;

import nnnmc.seanet.mobility3.hashmap.HashMap;
import nnnmc.seanet.mobility3.hashmap.HashMapData;
import nnnmc.seanet.mobility3.task.MobTask;
import nnnmc.seanet.mobility3.utils.StringUtils;
import nnnmc.seanet.mobility3.utils.Utils;

public class MobTaskTest {
    public static void test_mobcnhashmap()
    {
        /*int ret;
        HashMap map = MobTask.getCnHashMap();
        byte[] eid1 = StringUtils.hexStrToByteArray("0101010101010101010101010101010101010101");
        byte[] eid2 = StringUtils.hexStrToByteArray("0202020202020202020202020202020202020202");
        byte[] eid3 = StringUtils.hexStrToByteArray("0303030303030303030303030303030303030303");
        byte[] na1 = StringUtils.hexStrToByteArray("2400dd01103700110192016800110001");
        byte[] na2 = StringUtils.hexStrToByteArray("2400dd01103700120192016800120002");
        byte[] na3 = StringUtils.hexStrToByteArray("2400dd01103700130192016800130003");
        HashMapData data1= new HashMapData(eid1,eid2,na1);
        HashMapData data2= new HashMapData(eid1,eid3,na2);
        HashMapData data3= new HashMapData(eid2,eid3,na2);
        ret = map.put(eid1,20,data1);
        ret = map.put(eid1,20,data1);
        ret = map.put(eid1,20,data2);
        ret = map.put(eid2,20,data3);
        ret = map.count(eid1,20);
        Utils.loginfo(0, "hash 0101 count="+ret+"\n");
        ret = map.count(eid2,20);
        Utils.loginfo(0, "hash 0102 count="+ret+"\n");*/
    }


    public static void test() { //测试用例
        MobTask.init(); //mob相关任务初始化
        long starttime = System.currentTimeMillis();
        while(true){
            if(System.currentTimeMillis()-starttime>5000){
                test_mobcnhashmap(); //向hashmap中加入一些数据的方法
                break;
            }
        }
    }
}

