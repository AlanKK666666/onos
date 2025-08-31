package nnnmc.seanet.controller.pofperf.util;

import java.util.Random;

public class RandomUtil {
    
//	c0:64:05:fe:10:01
    public static String getRandomMac() {
    	StringBuffer sb = new StringBuffer();
    	sb.append("C0:");
    	Random random = new Random();
    	for(int i = 0; i < 5; i++) {
    		sb.append(String.format("%02x", random.nextInt(0xff)));
    		if(i != 4) {
    			sb.append(':');
    		}
    	}
        return sb.toString();
    }
}
