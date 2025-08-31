package nnnmc.seanet.controller.pofperf.util.topo;

import java.util.ArrayList;
import java.util.List;

import org.jboss.netty.bootstrap.ClientBootstrap;

import nnnmc.seanet.controller.pofperf.PofPerfConfig;
import nnnmc.seanet.controller.pofperf.PofSwitch;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;

public class TreeTopologySimulator {
	
	public static List<PofSwitchSimulator> subSwitchConnTree(int depth, int fanout, int hostNum, int switchNum, ClientBootstrap bootstrap, PofPerfConfig config) {

    	try {  
    		List<PofSwitchSimulator> switchList=new ArrayList<PofSwitchSimulator>(); 
    		
    		for(int n=0; n<switchNum; n++) {
    			PofSwitchSimulator s = new PofSwitchSimulator(bootstrap,config);
				switchList.add(s);
			}
    		
    		List<Integer> connSwitchNumList = new ArrayList<Integer>();
    		for(int i=0; i<switchNum; i++) {
    			int k=0;
    			
    			if(i==0) {
    				for(int a=0; a<depth; a++) {
        				for(int j=0; j<fanout; j++) {
            				List<Integer> portNumList = getPortNumList(i);
                			int port = portNumList.get(k);
            				if(k<fanout && ((int)Math.pow(fanout, a)+j+i)<switchNum) {
            					int lastPort = (int)Math.pow(fanout, a)+j+i;
            					switchList.get(i).getPort(port).setObj(switchList.get(lastPort).getPort(port));
            					connSwitchNumList.add(lastPort);
                				k++;
            				}
            			}
        			}
    			}else {
    				for(int a=0; a<depth; a++) {
        				for(int j=0; j<fanout; j++) {
            				List<Integer> portNumList = getPortNumList(i);
                			int port = portNumList.get(k);
            				if(k<fanout && (connSwitchNumList.get(connSwitchNumList.size()-1)+1)<switchNum) {
            					int lastPort = connSwitchNumList.get(connSwitchNumList.size()-1)+1;
            					switchList.get(i).getPort(port).setObj(switchList.get(lastPort).getPort(port));
            					connSwitchNumList.add(lastPort);
                				k++;
            				}
            			}
        			}
				}
    			
    			
    		}
    		return switchList;
			
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
    }
	
	private static List<Integer> getPortNumList(int switchSerialNum){
		List<Integer> portNumList = new ArrayList<Integer>();
		for(int i=0; i<PofSwitch.PORT_NUM; i++) {
			if(i!=switchSerialNum) {
				portNumList.add(i);
			}
		}
		
		return portNumList;
	}

}
