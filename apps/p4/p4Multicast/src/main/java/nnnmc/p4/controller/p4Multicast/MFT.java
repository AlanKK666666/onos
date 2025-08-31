package nnnmc.p4.controller.p4multicast;

import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MFT {
	//mcast mfib info
	private DeviceId deviceid;
	private String mcasteid;
	private String previp;
	private Map<String,Long> nxtipList = new ConcurrentHashMap<String,Long>();
	private Map<String,Long> ueinfoList = new LinkedHashMap<String,Long>();
	private FlowRule flowentry;
	private Long jointime = 0L;
	private Long grafttime = 0L;
	private Long graftacktime = 0L;
	private Long flowmodtime = 0L;
	private int status;//0:hasn't been added to entry,1:has been added to entry
	boolean isrn;
	private boolean is_peer_RN;
	private Map<Integer,FlowRule> flowentyList = new ConcurrentHashMap<Integer,FlowRule>();

	//private static long MFTNXTIPDueTime = 210*1000;//210s

	private final Logger log = LoggerFactory.getLogger(getClass());

	// byte[] -> string
	public static String bytesToHexString(byte[] src)
	{
		StringBuilder stringBuilder = new StringBuilder("");
		if (src == null || src.length <= 0)
		{
			return null;
		}

		for (int i = 0; i < src.length; i++)
		{
			int v = src[i] & 0xFF;
			String hv = Integer.toHexString(v);
			if (hv.length() < 2)
			{
				stringBuilder.append(0);
			}
			stringBuilder.append(hv);
		}

		return stringBuilder.toString();

	}

	public MFT(DeviceId in_deviceid,String in_mcasteid,String in_previp,String in_nxtip,Long duetime) {
		deviceid = in_deviceid;
		mcasteid = in_mcasteid;
		previp = in_previp;
		if(in_nxtip!=null){
			nxtipList.put(in_nxtip,duetime);
		}
		status = 0;
		isrn = false;
		is_peer_RN = false;
		jointime = graftacktime = flowmodtime = grafttime = 0L;
		flowentyList.clear();
	}

	public MFT(DeviceId in_deviceid,String in_mcasteid,String in_previp,String in_nxtip,boolean is_rn,Long duetime) {
		deviceid = in_deviceid;
		mcasteid = in_mcasteid;
		previp = in_previp;
		if(in_nxtip!=null){
			nxtipList.put(in_nxtip,duetime);
		}
		else{
			nxtipList.clear();
		}
		status = 0;
		isrn = is_rn;
		flowentyList.clear();
		is_peer_RN = false;
	}

	public MFT(DeviceId in_deviceid,String in_mcasteid,String in_previp,String in_nxtip,String in_ueinfo,Long duetime){
		deviceid = in_deviceid;
		mcasteid = in_mcasteid;
		previp = in_previp;
		if(in_nxtip!=null){
			nxtipList.put(in_nxtip,duetime);
		}
		else{
			nxtipList.clear();
		}
		if(in_ueinfo!=null){
			ueinfoList.put(in_ueinfo,duetime);
		}
		else{
			ueinfoList.clear();
		}
		status = 0;
		is_peer_RN = true;
		flowentyList.clear();
	}

	public synchronized DeviceId getDeviceId() {
		return deviceid;
	}

	//in_getorset:1:get,2:set
	public synchronized String getOrSetPrevIp(int in_getorset,String in_previp) {
		switch(in_getorset){
			case 1:{//get
				return previp;
			}
			case 2:{//set
				previp = in_previp;
				break;
			}
			default:{
				break;
			}
		}
		return null;
	}

	public synchronized String getEid() {
		return mcasteid;
	}

	public synchronized Map<String,Long> getNxtIPList() {
		return nxtipList;
	}

	public synchronized int getNxtIPNum() {
		return nxtipList.size();
	}

	//-1:no
	//0:yes
	public synchronized int containsNxtIP(String in_nxtip){
		Long due = nxtipList.get(in_nxtip);
		if(due==null)
			return -1;
		return 0;
	}

	//in_op:1 add,2 remove
	public synchronized int addOrRemoveNxtIP(int in_op,String in_nxtip,Long duetime) {
		switch(in_op){
			case 1:{//add
				//if(containsNxtIP(in_nxtip)==0)
				//return nxtipList.size();
				nxtipList.put(in_nxtip,duetime);
				//getOrSetStatus(2,1);
				break;
			}
			case 2:{//remove
				nxtipList.remove(in_nxtip);
				getOrSetStatus(2,0);
				break;
			}
			default:{
				break;
			}
		}
		return nxtipList.size();
	}

	//in_getorset:1:get,2:set
	//in_timetype:1:join,2:graft-ack,3:flowmod,4-graft
	public synchronized Long getOrSetTime(int in_getorset,int in_timetype,Long in_time) {
		switch(in_timetype){
			case 1:{//jointime
				if(in_getorset==1){
					return jointime;
				}
				else{
					//log.info("{}",getOrSetStatus(1,0));
					if(in_getorset==2&&(getOrSetStatus(1,0)==0)){
						jointime = in_time;
						//log.info("{}",jointime);
					}
				}
				break;
			}
			case 2:{//graftacktime
				if(in_getorset==1){
					return graftacktime;
				}
				else{
					//log.info("{}",getOrSetStatus(1,0));
					if(in_getorset==2&&(getOrSetStatus(1,0)==0)){

						graftacktime = in_time;
						//log.info("{}",graftacktime);
					}
				}
				break;
			}
			case 3:{//flowmodtime
				if(in_getorset==1){
					return flowmodtime;
				}
				else{
					//log.info("{}",getOrSetStatus(1,0));
					if(in_getorset==2&&getOrSetStatus(1,0)==0){
						flowmodtime = in_time;
						//log.info("{}",flowmodtime);
					}
				}
				break;
			}
			case 4:{//grafttime
				if(in_getorset==1){
					return grafttime;
				}
				else{
					//log.info("{}",getOrSetStatus(1,0));
					if(in_getorset==2){
						grafttime = in_time;
						//log.info("{}",jointime);
					}
				}
				break;
			}
			default:
				break;
		}
		return 0L;
	}

	public synchronized int getUeinfoNum(){
		return ueinfoList.size();
	}

	public synchronized boolean ifpeerRN(){
		return is_peer_RN;
	}

	public synchronized int addOrRemoveUeinfo(int in_op,String in_ueinfo,Long duetime){
		switch(in_op){
			case 1:{
				ueinfoList.put(in_ueinfo,duetime);
				break;
			}
			case 2:{
				ueinfoList.remove(in_ueinfo);
				getOrSetStatus(2,0);
				break;
			}
			default:break;
		}
		return ueinfoList.size();
	}

	public synchronized String getFirstUeinfo(){
		if(ueinfoList.size()<0)
			return null;
		return ueinfoList.entrySet().iterator().next().getKey();
	}

	public synchronized Long getUeDueTime(String in_ueinfo){
		return ueinfoList.get(in_ueinfo);
	}

	public synchronized Map<String,Long> getUeinfoList(){
		return ueinfoList;
	}

	public synchronized void showMFTInfo(){
		log.info("*******************************");
		log.info("[MFT]EID:{}",mcasteid);
		log.info("[MFT]DeviceID:{}",deviceid);
		log.info("[MFT]PrevIP:{}",previp);
		Set<String> nxtiplistkey = nxtipList.keySet();
		Iterator<String> nxtiplistkeyit = nxtiplistkey.iterator();
		int i = 0;
		while (nxtiplistkeyit.hasNext()) {
			String nxtip = nxtiplistkeyit.next();
			log.info("[MFT]NxtIP[{}]:{}",i,nxtip);
			i++;
		}
		log.info("*******************************");
	}

	//in_op:1 get,2 set
	//when adding entry,set status==1,record join and graft-ack
	public synchronized int getOrSetStatus(int in_op,int in_status){
		switch(in_op){
			case 1:{//get
				return status;
			}
			case 2:{//set
				status = in_status;
				break;
			}
			default:{
				break;
			}
		}
		//log.info("{},{},{}",in_op,in_status,status);
		return status;
	}

	//in_op:1 get,2 set
	public synchronized FlowRule getOrSetFlowEntry(int in_op,int in_tableid,FlowRule in_entry){
		switch(in_op){
			case 1:{//get
				FlowRule entry = flowentyList.get(in_tableid);
				return entry;
			}
			case 2:{//set
				if(in_entry==null)
					flowentyList.remove(in_tableid);
				else
					flowentyList.put(in_tableid,in_entry);
				break;
			}
			default:{
				break;
			}
		}
		//log.info("{},{},{}",in_op,in_status,status);
		return flowentry;
	}
}
