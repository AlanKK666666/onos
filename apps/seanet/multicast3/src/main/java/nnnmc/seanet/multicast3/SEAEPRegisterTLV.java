package nnnmc.seanet.multicast3;

import org.onosproject.net.DeviceId;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.HashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.multicast3.SEAEPMessage;
import nnnmc.seanet.multicast3.Util;
/*
 * 客户端注册接�?
 */
public class SEAEPRegisterTLV implements SEAEPMessage {
    private byte type = REGISTER_TLV;
	public DeviceId deviceId;
    public byte[] requestIDBytes;
    public String eid;
    public String na;
    public byte level;
    public byte ttl;
    public byte isGlobalVisable;
    public byte moveFlag;
    public String timestamp;
    public byte[] timestampBytes;
    public byte tlv_value_len;
    public byte tlv_value;
	public Long registertime = 0L;

    private final Logger log = LoggerFactory.getLogger(getClass());

    public SEAEPRegisterTLV() {

    }

	/*
    public SEAEPRegisterTLV(byte[] requestIDBytes, String eid, String na, byte level, byte ttl, byte moveFlag, String tlv) {
    	this.requestIDBytes = requestIDBytes;
        setEid(eid);
        setNa(na);
        this.level = level;
        this.ttl = ttl;
        this.moveFlag = moveFlag;
        if(tlv != null)
        	tlv_value_len = (byte)(tlv.length() / 2);
        int point = 0;
        while (point < tlv_value_len * 2) {
            String tempTag = tlv.substring(point, point + 2);
            point += 2;
            int tempLen = Integer.parseInt(tlv.substring(point, point + 2), 16) * 2;
            point += 2;
            String tempValue = tlv.substring(point, point + tempLen);
            point += tempLen;
            tlv_value.put(tempTag, tempValue);
        }
    }*/
	
    public SEAEPRegisterTLV(DeviceId deviceId,byte[] requestIDBytes, String eid, String na, byte level, byte ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
		this.deviceId = deviceId;
		this.requestIDBytes = requestIDBytes;
        this.eid = eid;
        this.na = na;
        this.level = level;
        this.ttl = ttl;
        this.moveFlag = moveFlag;
        this.tlv_value_len = tlv_value_len;
        this.tlv_value = tlv_value;
		registertime = 0L;
    }
	
	//in_getorset:1:get,2:set
	public synchronized String getOrSetEid(int in_getorset,String in_eid) {
		switch(in_getorset){
			case 1:{//get
				return this.eid;
				}
			case 2:{//set
				if (Util.checkEid(in_eid)) {
					this.eid = in_eid;
				} else {
					log.info("set wrong eid");
				}
				break;
				}
			default:{
				break;
				}
			}
		return null;
		}
	
	//in_getorset:1:get,2:set
	public synchronized String getOrSetNA(int in_getorset,String in_na) {
		switch(in_getorset){
			case 1:{//get
				return this.na;
				}
			case 2:{//set
				if (Util.checkNa(in_na)) {
					this.na = in_na;
				} else {
					log.info("set wrong na");
				}
				break;
				}
			default:{
				break;
				}
			}
		return null;
		}
	
	//in_getorset:1:get,2:set
	public synchronized byte[] getOrSetTimestampBytes(int in_getorset,byte[] timestampBytes) {
		switch(in_getorset){
			case 1:{//get
				return this.timestampBytes;
				}
			case 2:{//set
				this.timestampBytes = timestampBytes;
				break;
				}
			default:{
				break;
				}
			}
		return null;
		}
	
	//in_getorset:1:get,2:set
	public synchronized byte[] getOrSetRequestIDBytes(int in_getorset,byte[] requestIDBytes) {
		switch(in_getorset){
			case 1:{//get
				return this.requestIDBytes;
				}
			case 2:{//set
				this.requestIDBytes = requestIDBytes;
				break;
				}
			default:{
				break;
				}
			}
		return null;
		}
	
	//in_getorset:1:get,2:set
	public synchronized Long getOrSetRegisterTime(int in_getorset) {
		switch(in_getorset){
			case 1:{//get
				return this.registertime;
				}
			case 2:{//set
				this.registertime = System.currentTimeMillis();
				break;
				}
			default:{
				break;
				}
			}
		return null;
		}
}


