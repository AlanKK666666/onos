package nnnmc.p4.controller.p4multicast;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.math.BigInteger;

public class HexUtil {

    private static final Logger log = LoggerFactory.getLogger(HexUtil.class);

    public static String zeros(int num) {
        StringBuilder stringBuilder = new StringBuilder("");
        for (int i = 0; i < num; i++) {
            stringBuilder.append("0");
        }
        return stringBuilder.toString();
    }
	
    public static String longToHex(long value) 
    {
	    StringBuffer sb = new StringBuffer();
	    for(int i=0;i<4;i++)
	    {
	        String tmp = Long.toHexString((value>>((3-i)*8)) & 0xFF);  
	        if(tmp.length() < 2)
	        {  
	        	sb.append(0);
	        }  
	        sb.append(tmp);
	    }        
	    return sb.toString();  
	}

    public static String intToEidHex(int value) 
    {
        StringBuilder stringBuilder = new StringBuilder("");
		String strHex = String.format("%040x",value);
		stringBuilder.append(strHex);

        return stringBuilder.toString();
	}

    public static String int2HexString(int i, int totalLen) {
        if (i < 0) {
            return null;
        }
        String intHex = Integer.toHexString(i);
        int paddingLen = totalLen - intHex.length();
        if (paddingLen < 0) {
            //log.debug("The int's hex string is longer than expect.inthex:{},totalen:{}",String.valueOf(intHex.length()),String.valueOf(totalLen));
            return intHex.substring(intHex.length() - totalLen);
        } else {
            return zeros(paddingLen) + intHex;
        }
	}
	
     public static byte charToByte(char c) 
    {   
        return (byte) "0123456789ABCDEF".indexOf(c);   
    }    

    public static byte[] hexStringToBytes(String hexString)
    {   
        if (hexString == null || hexString.equals("")) 
        {   
            return null;   
        }   
        hexString = hexString.toUpperCase();   
        int length = hexString.length() / 2;   
        char[] hexChars = hexString.toCharArray();   
        byte[] d = new byte[length];   
        for (int i = 0; i < length; i++) 
        {   
            int pos = i * 2;   
            d[i] = (byte) (charToByte(hexChars[pos]) << 4 | charToByte(hexChars[pos + 1]));   
        }   
        return d;   
    } 
	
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
	
    public static String bytesToHexString(byte[] src, int begin, int count) {
        StringBuilder stringBuilder = new StringBuilder("");
        if (begin > src.length || (begin + count) > src.length) {
            log.info("wrong convert range begin:{},count:{}",begin,count);
            return null;
        }
        for (int i = 0; i < count; i++) {
            int v = src[begin + i] & 0xFF;
            String hv = Integer.toHexString(v);
            if (hv.length() < 2) {
                stringBuilder.append(0);
            }
            stringBuilder.append(hv);
        }
        return stringBuilder.toString();
    }

	public static String shortToHex(long value) {
	    StringBuffer sb = new StringBuffer();  
        String b1 = Long.toHexString((value>>8) & 0xFF);  
        if(b1.length() < 2){  
        	sb.append(0);
        }  
        sb.append(b1);
        String b0 = Long.toHexString(value & 0xFF);  
        if(b0.length() < 2){  
        	sb.append(0);
        }  
        sb.append(b0);       
        
	    return sb.toString();  
	} 

    public static String ipv42HexString(String ip, int totalLen) {
        String[] ipStrings = ip.split("\\.");
        if (ipStrings.length != 4) {
            return zeros(totalLen);
        }
        StringBuilder hexIp = new StringBuilder();
        for (int i = 0; i < ipStrings.length; i++) {
            int intIp = Integer.parseInt(ipStrings[i]);
            if (intIp > 255) {
                return zeros(totalLen);
            }
            String hexTemp = int2HexString(intIp, 2);
            hexIp.append(hexTemp);
        }
        return zeros(totalLen - 8) + hexIp.toString();
    }

    public static String ipv62HexString(String ip) {
        StringBuilder stringBuilder = new StringBuilder();
        String[] splited = ip.split(":");
        for (String part : splited) {
            int partLen = part.length();
            if (partLen > 4) {
                part = part.substring(0, 4);
            }
            stringBuilder.append(zeros(4 - partLen)).append(part);
        }
        return stringBuilder.toString();
    }
	
    public static String ip2HexString(String ip, int totalLen) {
        String NA = "";
        if (ip.contains(".")) {
            NA = ipv42HexString(ip, totalLen);
        } else if (ip.contains(":")) {
            NA = ipv62HexString(ip);
        } else {
        }
        return NA;
    }

	public static String  strSEAHASH(String str, int length){
	    //log.info("str:{}",str);
        MessageDigest sha = null;
        try {
            sha = MessageDigest.getInstance("SHA-1");
			byte[] byteArray = str.getBytes();
			byte[] md5Bytes = sha.digest(byteArray);
			StringBuffer hexValue = new StringBuffer();
			for (int i = 0; i < md5Bytes.length; i++) {
				int val = ((int) md5Bytes[i]) & 0xff;
				if (val < 16) {
					hexValue.append("0");
				}
				hexValue.append(Integer.toHexString(val));
			}
			return hexValue.toString();
        } catch (Exception e) {
            System.out.println(e.toString());
            e.printStackTrace();
            return "";
        }
 		
	}

	public static int byteArrayToInt(byte in_byte) {
		int value=0;
		int shift= (3-0) * 8;
		value = (in_byte & 0xFF) << shift;
		return value;
	}

    public static short byte2short(byte[] b){
        short l = 0;
        for (int i = 0; i < 2; i++) {
            l<<=8;
            l |= (b[i] & 0xff);
        }
        return l;
    }
}
