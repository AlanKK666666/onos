package nnnmc.seanet.mobility3.task.mobseaep;
import nnnmc.seanet.mobility3.sendMessage;


import nnnmc.seanet.mobility3.utils.Config;
import org.onosproject.net.DeviceId;

public class MobSeaep {
    DeviceId mDeviceId;
    public byte[] eid;//UE EID
    byte[] res_ip;//解析节点地址
    byte[] swip;//目标交换机地址
    byte[] oldIp;//ue_eid发生移动切换之前的ipv6地址
    byte resLevel;//解析查询时延=1,2,3,替换之前的10ms/50ms/100ms
    long orig_time;//起始时刻
    long task_expire_time;//任务过期时间ms
    long task_excute_time;//开始执行任务的时延 ms //task_delay_time
    int res_status;//表示解析查询任务状态，1表示开启执行，0表示停止执行
    sendMessage sendmessage;
    public MobSeaep(sendMessage sdm,DeviceId deviceId,byte[] eid,byte[] res_ip,byte resLevel,int delaytime,byte[] swip,byte[] oldIp){
        this.mDeviceId = DeviceId.deviceId(deviceId.uri());
        this.sendmessage = sdm;
        this.eid = new byte[eid.length];
        System.arraycopy(eid,0,this.eid,0,eid.length);
        this.res_ip = new byte[res_ip.length];
        System.arraycopy(res_ip,0,this.res_ip,0,res_ip.length);
        this.swip = new byte[swip.length];
        System.arraycopy(swip,0,this.swip,0,swip.length);
		this.oldIp = new byte[oldIp.length];
        System.arraycopy(oldIp,0,this.oldIp,0,oldIp.length);
        this.resLevel = resLevel;
        this.res_status = 1;
        this.orig_time = System.currentTimeMillis();
        this.task_excute_time = System.currentTimeMillis()+delaytime;
        this.task_expire_time = System.currentTimeMillis()+ Config.SEAEP_MAX_TIMEOUT;
    }

    //更新解析查询任务
    public /*synchronized*/ int reschedule_mob_seaep(long delay)
    {
        int ret = -1;
        if(System.currentTimeMillis() >= task_expire_time)
            return -1;//task is expired
        ret = send_relove_pkt();//发送解析请求
        if(ret == 0){            
            task_excute_time= System.currentTimeMillis() +delay + Config.SEAEP_INTERVAL_TIME;
            res_status = 1;
        }
        return 0;
    }    

    public byte[] getTargetSWIp(){
        return swip;
    }

	public byte[] getUeOldIp(){
        return oldIp;
    }

    public int send_relove_pkt(){ //返回值 0表示成功
        //TODO 向解析节点发送 解析请求  
        sendmessage.createResRequestMsg(mDeviceId,res_ip,resLevel,eid);
		return 0;
    }

    public /*synchronized*/ void notify_stop_resolve(){
        res_status = 0; //结束
    }
}
