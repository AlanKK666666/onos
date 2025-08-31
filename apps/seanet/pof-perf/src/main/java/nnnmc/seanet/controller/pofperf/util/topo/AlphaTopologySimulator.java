package nnnmc.seanet.controller.pofperf.util.topo;

import java.util.ArrayList;
import java.util.List;
import org.jboss.netty.bootstrap.ClientBootstrap;
import nnnmc.seanet.controller.pofperf.Host;
import nnnmc.seanet.controller.pofperf.PofPerfConfig;
import nnnmc.seanet.controller.pofperf.PofSwitch;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;

public class AlphaTopologySimulator {
	
	public static String ACCESS_SWITCH_HOST1_IP = "192.168.11.2";
	public static String ACCESS_SWITCH_HOST2_IP = "192.168.14.2";
	public static String ACCESS_SWITCH_HOST3_IP = "192.168.3.9";
	public static String ACCESS_SWITCH_HOST1_MAC = "c0:64:05:fe:84:7b";
	public static String ACCESS_SWITCH_HOST2_MAC = "21:b7:52:b9:78:f3";
	public static String ACCESS_SWITCH_HOST3_MAC = "5c:8e:09:f3:16:82";

	public static List<PofSwitchSimulator> subSwitchConn(ClientBootstrap bootstrap, PofPerfConfig config) {
		int switchNum = 4;
		
    	try {  
    		List<PofSwitchSimulator> switchList=new ArrayList<PofSwitchSimulator>(); 
    		
    		for(int n=0; n<switchNum; n++) {
    			PofSwitchSimulator s = new PofSwitchSimulator(bootstrap,config);
				switchList.add(s);
			}

			for(int j=0; j<switchNum; j++) {
				PofSwitchSimulator s = switchList.get(j);
				
				if(j==0) {
					s.setId(0000000000000002);
					s.getPort(1).setObj(switchList.get(1).getPort(1));
					s.getPort(2).setObj(switchList.get(2).getPort(1));
				}else if(j==1){
					s.setId(0000000000000003);
					s.getPort(1).setObj(switchList.get(0).getPort(1));
					s.getPort(2).setObj(switchList.get(3).getPort(1));
				}else if(j==2){
					s.setId(0000000000000010);
					s.getPort(1).setObj(switchList.get(0).getPort(2));
				}else if(j==3){
					s.setId(0000000000000005);
					s.getPort(1).setObj(switchList.get(1).getPort(2));
				}else {
					System.out.println("alpha topology ERROR!!!"+"\n");
				}
			}

    		return switchList;
			
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
    }
	
	
	
	public static List<Host> subHostConn(List<PofSwitchSimulator> switchList) {
		List<Host> hostList = new ArrayList<Host>();
		
		Host h1 = new Host(ACCESS_SWITCH_HOST1_IP, ACCESS_SWITCH_HOST1_MAC);
		Host h2 = new Host(ACCESS_SWITCH_HOST2_IP, ACCESS_SWITCH_HOST2_MAC);
		Host h3 = new Host(ACCESS_SWITCH_HOST3_IP, ACCESS_SWITCH_HOST3_MAC);
		
		h1.connect(switchList.get(3).getPort(2));
		h2.connect(switchList.get(2).getPort(2));
		h3.connect(switchList.get(0).getPort(3));
		
		hostList.add(h1);
		hostList.add(h2);
		hostList.add(h3);
		
		return hostList;
	}
	
	
}

