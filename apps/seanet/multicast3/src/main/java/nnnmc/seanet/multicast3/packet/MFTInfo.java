package nnnmc.seanet.multicast3.packet;

import java.util.ArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class MFTInfo {
	byte mcast_mess_type;
	byte mcast_mess_version;
	short seq_number;
	short mcast_mess_action;
	short mcast_mess_len;
	//mcast mfib info
	byte[] mcasteid;
	byte[] previp;
	short ouportNum;
	String deviceip;//the device ip which is the src ip in MFTinfo's packet
	int status;//0:hasn't been added to entry,1:has been added to entry
	ArrayList<String> nxtipList = new ArrayList<String>();
	ArrayList<Short> outportList = new ArrayList<Short>();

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

	public MFTInfo(byte[] sig) {
		//if (sig.length < 48) {
			//return;
		//}
		//log.info("MFTInfo112:{}",System.currentTimeMillis());
		String srcToString = bytesToHexString(sig);
		//log.debug("MFTInfo:"+srcToString+",len:"+sig.length);
		int pos = 0;
		mcast_mess_type = sig[pos];//0
		//log.debug("MFTInfo mcast_mess_type:"+mcast_mess_type);
		pos = pos+1;
		mcast_mess_version = sig[pos];//1
		pos = pos+1;
		seq_number = (short)sig[pos++];//(short)((sig[pos++]<<8 & 0xff00) | (short)sig[pos]);//2,3
		pos = pos+1;
		//log.info("MFTInfo11211:{}",System.currentTimeMillis());
		mcast_mess_action = (short)( (short)sig[pos++] |(sig[pos]<<8 & 0xff00));//sig[pos]
		//log.debug("MFTInfo mcast_mess_action:"+mcast_mess_action+";sig[4]"+sig[4]+";sig[5]"+sig[5]);
		pos = pos+1;
		//log.info("MFTInfo11212:{}",System.currentTimeMillis());
		//CHECK
		mcast_mess_len = (short)((short)sig[pos++] | (sig[pos]<<8 & 0xff00));
		//log.debug("MFTInfo mcast_mess_len:"+mcast_mess_len+";sig[6]"+sig[6]+";sig[7]"+sig[7]);
		pos = pos+1;
		//log.info("MFTInfo1121:{}",System.currentTimeMillis());
		//mcast mfib info
		mcasteid = new byte[20];
        System.arraycopy(sig, pos, mcasteid, 0, 20);
		//log.info("MFTInfo1122:{}",System.currentTimeMillis());
		pos = pos+20;
		String dstEidByteHexString = bytesToHexString(mcasteid);
		//log.debug("MFTInfo dstEidByteHexString:"+dstEidByteHexString);
			
        previp = new byte[16];
       	System.arraycopy(sig, pos, previp, 0, 16);
		pos = pos+16;
		String previpString = bytesToHexString(previp);
		//log.debug("MFTInfo previp:"+previpString);
		
        ouportNum = (short)( (short)sig[pos++]|(sig[pos]<<8 & 0xff00));
		//log.debug("MFTInfo pos:"+pos+";ouportNum:"+ouportNum);
		pos = pos+1;
		
		//log.info("MFTInfo113:{}",System.currentTimeMillis());
        for (int i = 0; i < ouportNum; i++) {
			byte[] outip = new byte[16];
			System.arraycopy(sig, pos, outip, 0, 16);
			pos = pos+16;
        	nxtipList.add(bytesToHexString(outip));
			byte outportlow = sig[pos++];
			byte outporthigh = sig[pos++];
        	short outport = (short)((short)outportlow|(outporthigh<<8 & 0xff00) );
			outportList.add(outport);
			//log.debug("MFTInfo nxtip:"+bytesToHexString(outip)+";ouportNum:"+outport);
        }
		//log.info("MFTInfo114:{}",System.currentTimeMillis());

		status = 0;
	}

	
	public short getAction(){ 
		return mcast_mess_action;
		}

	public byte[] getPrevIp() {
		return previp;
	}

	public byte[] getEid() {
		return mcasteid;
	} 

	public short getOutportNum() {
		return ouportNum;
	}

	public ArrayList<String> getNxtIPList() {
		return nxtipList;
	}

	public ArrayList<Short> getOutportList() {
		return outportList;
	}

	public int getStatus(){
		return status;
		}

	public void setStatus(int in_status){
		status = in_status;
		}

	public String getDeviceIP(){
		return deviceip;
		}

	public void setDeviceIP(String in_deviceip){
		deviceip = in_deviceip;
		}
}

