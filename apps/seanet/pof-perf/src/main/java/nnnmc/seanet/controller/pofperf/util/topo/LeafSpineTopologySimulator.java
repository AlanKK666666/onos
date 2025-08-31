package nnnmc.seanet.controller.pofperf.util.topo;

import java.util.ArrayList;
import java.util.List;

import org.jboss.netty.bootstrap.ClientBootstrap;

import nnnmc.seanet.controller.pofperf.PofPerfConfig;
import nnnmc.seanet.controller.pofperf.PofSwitch;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;

public class LeafSpineTopologySimulator {
	
	public static List<PofSwitchSimulator> subSwitchConnLeafSpine(int spine, int leaf, int hostNum, int switchNum, ClientBootstrap bootstrap, PofPerfConfig config) {
    	try {  
    		if(Math.max(spine, leaf) > PofSwitch.PORT_NUM) {
    			System.out.println("Topolog parameter: Error！------Math.max(spine, leaf) > PofSwitch.PORT_NUM");
    		}
    		
    		List<PofSwitchSimulator> switchList=new ArrayList<PofSwitchSimulator>(); 
    		
    		for(int n=0; n<switchNum; n++) {
    			PofSwitchSimulator s = new PofSwitchSimulator(bootstrap,config);
				switchList.add(s);
			}
    		  		
    		for(int i=0; i<spine; i++) {
    			int k=0;
    			for(int j=0; j<leaf; j++) {
    				switchList.get(i).getPort(j).setObj(switchList.get(spine+k).getPort(i));
    				System.out.println(i+" 的 "+(j)+" port连接到 "+(spine+k)+" 的 "+i+" port");
    				k++;
    			}
    		}
    		
    		return switchList;
			
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
    }

}
