package nnnmc.seanet.mobility3.task.mobmanager;
import nnnmc.seanet.mobility3.sendMessage;


import nnnmc.seanet.mobility3.cn.CnNode;
import nnnmc.seanet.mobility3.utils.Config;
import org.onosproject.net.DeviceId;

import java.util.ArrayList;
import java.util.Iterator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import nnnmc.seanet.mobility3.utils.StringUtils;

public class MobManager{
    private final Logger log = LoggerFactory.getLogger(getClass());
    DeviceId mDeviceId;
    long manager_end_time;//移动管理任务结束时刻ms
    long m2_again_time;//再次发送M2的时刻
    int m2_status;//表示M2超时重传任务状态，1表示开启M2超时监测，0表示暂停M2超时监测
    short m2_number;//2B，要发送m2的序列号，从1开始递增
    int cn_status;//表提取对端CNx信息监测状态     1表示开启CNx提取超时监测， 0表示暂停CNx超时监测
    long cn_again_time;//再次发送cn的时刻
    int get_cn_times;//获取CN的次数
    ArrayList<CnNode> cnNodeList;
    public byte[] eid;//UE EID
    byte[] newna; //解析获得的新NA，16B
    byte[] switch_ip;// 移动后的新AP所在的边缘交换机IP地址
    sendMessage sendmessage;
    public MobManager(sendMessage sdm,DeviceId deviceId,byte[] ueeid,byte[] new_na,byte[] swip,int m2_flag){
        if(ueeid==null)
            return;
        this.mDeviceId = DeviceId.deviceId(deviceId.uri());
        this.sendmessage = sdm;
        this.eid = new byte[ueeid.length];
        System.arraycopy(ueeid,0,this.eid,0,ueeid.length);
        //this.m2_status = 1;
        this.m2_status = m2_flag;
        this.m2_number = 1;
        this.cnNodeList = null;
        this.manager_end_time = System.currentTimeMillis()+ Config.MOB_EVT_TIMEOUT;
        //log.info("MobManager set manager_end_time={}",manager_end_time);
        this.m2_again_time = System.currentTimeMillis();
        this.get_cn_times = 0;
        this.cn_status = 1;
        this.cn_again_time = System.currentTimeMillis()+Config.CN_DELAY_TIME;        
        this.newna = new byte[new_na.length];
        System.arraycopy(new_na,0,this.newna,0,new_na.length);
        this.switch_ip = new byte[swip.length];
        System.arraycopy(swip,0,this.switch_ip,0,swip.length);
    }

    public /*synchronized*/ void delCnList() //删除cnlist
    {
        log.debug("MobManager delCnList() begin");
        if(cnNodeList!=null){
            Iterator<CnNode> iterator = cnNodeList.iterator();
            while (iterator.hasNext()) {
                CnNode node = iterator.next();
                log.debug("MobManager delCn eid={},na={} ",StringUtils.bytesToHexString(node.getEid()),StringUtils.bytesToHexString(node.getNa()));
                iterator.remove();
            }
        }
        log.debug("MobManager delCnList() end");
    }

    public /*synchronized*/ void addCnNode(CnNode node){ //添加一个cn
        if(cnNodeList==null){
            cnNodeList = new ArrayList<CnNode>();
        }
        if(cnNodeList!=null){
            cnNodeList.add(node);
        }
    }

    //构造并发送M2并更新移动管理任务
    public int reschedule_m2()
    {
        int ret = -1;
        if(System.currentTimeMillis() >= manager_end_time)
            return -1;//task is expired
        ret = send_m2();//发送M2
        if(ret == 0){
            m2_status = 1;
            m2_again_time= System.currentTimeMillis() +Config.M2_ACK_WAIT_TIMEOUT;
            m2_number = (short) (m2_number +1);
        }
        return 0;
    }

    //构造并发送cn并更新移动管理任务
    public int reschedule_cnx()
    {
        int ret = -1;
        if(System.currentTimeMillis() >= manager_end_time)
            return -1;//task is expired
        if(get_cn_times>=Config.MAX_CN_TIMES) //超过最大提取次数
            return -1;
        ret = send_connect_cnx();//发送提取cnx
        if(ret == 0){
            get_cn_times++;
            cn_status = 1;
            cn_again_time = System.currentTimeMillis() +Config.CN_ACK_WAIT_TIMEOUT;
        }
        return 0;
    }

    public byte[] getNewNa(){
        return newna;
    }

    public ArrayList<CnNode> getCnNodeList(){
        return cnNodeList;
    }

    public /*synchronized*/ void notify_received_m2_ack(short seq_number){
        if(seq_number<m2_number)
            m2_status = 0; //结束M2
    }

    public /*synchronized*/ void notify_received_cn_ack(){ //通知结束CN提取
        cn_status = 0;
    }

    public int send_m2(){//返回值 0表示成功
		sendmessage.createM2_Msg(mDeviceId,switch_ip,eid,newna,m2_number);
		return 0;

    }

    public int send_connect_cnx(){//返回值 0表示成功
		sendmessage.createCnRequestMsg(mDeviceId, eid);
		return 0;
    }
}

