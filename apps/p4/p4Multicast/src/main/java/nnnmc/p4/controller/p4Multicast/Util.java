package nnnmc.p4.controller.p4multicast;

import nnnmc.p4.controller.p4multicast.HexUtil;
import java.util.regex.Pattern;

public class Util {

    public static String getIpv6Netmask(int prefixLength){
		StringBuffer sb = new StringBuffer();
		
		if(prefixLength<=32){
			sb.append(HexUtil.longToHex((0x0FFFFFFFF*1L)<<(32-prefixLength)));
			sb.append("00000000");
			sb.append("00000000");
			sb.append("00000000");
		}else if(prefixLength<=64){
			sb.append("ffffffff");		
			sb.append(HexUtil.longToHex((0x0FFFFFFFF*1L)<<(64-prefixLength)));
			sb.append("00000000");
			sb.append("00000000");
		}else if(prefixLength<=96){
			sb.append("ffffffff");		
			sb.append("ffffffff");
			sb.append(HexUtil.longToHex((0x0FFFFFFFF*1L)<<(96-prefixLength)));
			sb.append("00000000");
		}else{
			sb.append("ffffffff");
			sb.append("ffffffff");
			sb.append("ffffffff");
			sb.append(HexUtil.longToHex((0x0FFFFFFFF*1L)<<(128-prefixLength)));
		}		
		return sb.toString();
	}

    public static boolean checkEid(String eid) {
        String pattern = "[0-9a-fA-F]{40}";
        return true;//Pattern.matches(pattern, eid);
    }

    public static boolean checkNa(String na) {
        String pattern = "[0-9a-fA-F]{32}";
        return Pattern.matches(pattern, na);
    }

}
