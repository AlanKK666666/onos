package nnnmc.seanet.controller.util;

public class GetHexStr {
	
	public static String shortToHex(int value) {
		
	    StringBuffer sb = new StringBuffer();  
        String b1 = Integer.toHexString((value>>8) & 0xFF);  
        if(b1.length() < 2){  
        	sb.append(0);
        }  
        sb.append(b1);
        String b0 = Integer.toHexString(value & 0xFF);  
        if(b0.length() < 2){  
        	sb.append(0);
        }  
        sb.append(b0);       
        
	    return sb.toString();  
	}
	
	public static String intToHex(long value) {
	    StringBuffer sb = new StringBuffer();
	    for(int i=0;i<4;i++){
	        String tmp = Long.toHexString((value>>((3-i)*8)) & 0xFF);  
	        if(tmp.length() < 2){  
	        	sb.append(0);
	        }  
	        sb.append(tmp);
	    }        
	    return sb.toString();  
	}
	
	public static String byteToHex(int value) {
	    StringBuffer sb = new StringBuffer();  
        String hex = Integer.toHexString(value & 0xFF);  
        if(hex.length() < 2){  
        	sb.append(0);  
        }  
        sb.append(hex);   
	    return sb.toString();  
	}  
	
	public static String bytesToHex(byte[] bytes) {  
	    StringBuffer sb = new StringBuffer();  
	    for(int i = 0; i < bytes.length; i++) {  
	        String hex = Integer.toHexString(bytes[i] & 0xFF);  
	        if(hex.length() < 2){  
	            sb.append(0);  
	        }  
	        sb.append(hex);  
	    }  
	    return sb.toString();  
	}

}
