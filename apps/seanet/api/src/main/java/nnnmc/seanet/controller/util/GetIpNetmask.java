package nnnmc.seanet.controller.util;

public class GetIpNetmask {
    
	public static String getIpv4Netmask(int prefixLength){
		return GetHexStr.intToHex((0x0FFFFFFFF*1L)<<(32-prefixLength));
	}
	
	public static String getIpv6Netmask(int prefixLength){
		StringBuffer sb = new StringBuffer();
		
		if(prefixLength<=32){
			sb.append(GetHexStr.intToHex((0x0FFFFFFFF*1L)<<(32-prefixLength)));
			sb.append("00000000");
			sb.append("00000000");
			sb.append("00000000");
		}else if(prefixLength<=64){
			sb.append("ffffffff");		
			sb.append(GetHexStr.intToHex((0x0FFFFFFFF*1L)<<(64-prefixLength)));
			sb.append("00000000");
			sb.append("00000000");
		}else if(prefixLength<=96){
			sb.append("ffffffff");		
			sb.append("ffffffff");
			sb.append(GetHexStr.intToHex((0x0FFFFFFFF*1L)<<(96-prefixLength)));
			sb.append("00000000");
		}else{
			sb.append("ffffffff");
			sb.append("ffffffff");
			sb.append("ffffffff");
			sb.append(GetHexStr.intToHex((0x0FFFFFFFF*1L)<<(128-prefixLength)));
		}		
		return sb.toString();
	}
	
}
