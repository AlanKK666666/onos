package nnnmc.seanet.controller.pofperf.util.topo;

import java.util.ArrayList;
import java.util.List;
import org.jboss.netty.bootstrap.ClientBootstrap;
import nnnmc.seanet.controller.pofperf.Host;
import nnnmc.seanet.controller.pofperf.PofPerfConfig;
import nnnmc.seanet.controller.pofperf.PofSwitch;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;

public class TestTopologySimulator {
	
	public static String ACCESS_SWITCH_HOST1_IP = "192.168.240.2";
	public static String ACCESS_SWITCH_HOST2_IP = "192.168.11.2";
	public static String ACCESS_SWITCH_HOST1_MAC = "c0:64:05:fe:84:7b";
	public static String ACCESS_SWITCH_HOST2_MAC = "5c:8e:09:f3:16:82";

	public static List<PofSwitchSimulator> subSwitchConn(ClientBootstrap bootstrap, PofPerfConfig config) {

		int switchNum = 2;
		
    	try {  
    		List<PofSwitchSimulator> switchList=new ArrayList<PofSwitchSimulator>(); 
    		
    		for(int n=0; n<switchNum; n++) {
    			PofSwitchSimulator s = new PofSwitchSimulator(bootstrap,config);
				switchList.add(s);
			}

			for(int j=0; j<switchNum; j++) {
				PofSwitch s = switchList.get(j);
				
				if(j==0) {
					s.setId(0000000000000003);
					s.getPort(2).setObj(switchList.get(1).getPort(1));
				}else if(j==1){
					s.setId(0000000000000005);
					s.getPort(1).setObj(switchList.get(0).getPort(2));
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
	
	
	
	public static List<Host> subHostConn(List<PofSwitch> switchList) {
		List<Host> hostList = new ArrayList<Host>();
		
		Host h1 = new Host(ACCESS_SWITCH_HOST1_IP, ACCESS_SWITCH_HOST1_MAC);
		Host h2 = new Host(ACCESS_SWITCH_HOST2_IP, ACCESS_SWITCH_HOST2_MAC);
		
		h1.connect(switchList.get(0).getPort(1));
		h2.connect(switchList.get(1).getPort(2));
		
		hostList.add(h1);
		hostList.add(h2);
		
		return hostList;
	}
	
	public static List<PofSwitchSimulator> getTestISISSwitchs(ClientBootstrap bootstrap, PofPerfConfig config, int beginId) {
		List<PofSwitchSimulator> switchList = new ArrayList<PofSwitchSimulator>(); 
		PofSwitchSimulator s1 = new PofSwitchSimulator(bootstrap,config);
		PofSwitchSimulator s2 = new PofSwitchSimulator(bootstrap,config);
		PofSwitchSimulator s3 = new PofSwitchSimulator(bootstrap,config);
		PofSwitchSimulator s4 = new PofSwitchSimulator(bootstrap,config);
		s1.setId(beginId);
		s2.setId(beginId+1);
		s3.setId(beginId+2);
		s4.setId(beginId+3);
		switchList.add(s1);
		switchList.add(s2);
		switchList.add(s3);
		switchList.add(s4);
		s1.getPort(2).setObj(s3.getPort(1));
		s3.getPort(1).setObj(s1.getPort(2));
		s2.getPort(2).setObj(s3.getPort(2));
		s3.getPort(2).setObj(s2.getPort(2));
		s4.getPort(1).setObj(s3.getPort(3));
		s3.getPort(3).setObj(s4.getPort(1));
		return switchList;
    }
	
	public static List<PofSwitchSimulator> getTestOSPFSwitchs(ClientBootstrap bootstrap, PofPerfConfig config, int beginId) {
		List<PofSwitchSimulator> switchList = new ArrayList<PofSwitchSimulator>(); 
		PofSwitchSimulator s1 = new PofSwitchSimulator(bootstrap,config);
		PofSwitchSimulator s2 = new PofSwitchSimulator(bootstrap,config);
		PofSwitchSimulator s3 = new PofSwitchSimulator(bootstrap,config);
		PofSwitchSimulator s4 = new PofSwitchSimulator(bootstrap,config);
		//OSPF
		s1.setId(beginId);
		s2.setId(beginId+1);
		s3.setId(beginId+2);
		s4.setId(beginId+3);
		switchList.add(s1);
		switchList.add(s2);
		switchList.add(s3);
		switchList.add(s4);
		s1.getPort(2).setObj(s2.getPort(1));
		s2.getPort(1).setObj(s1.getPort(2));
		s2.getPort(2).setObj(s3.getPort(1));
		s3.getPort(1).setObj(s2.getPort(2));
		s3.getPort(2).setObj(s4.getPort(1));
		s4.getPort(1).setObj(s3.getPort(2));
		return switchList;
    }
	
	public static List<PofSwitchSimulator> getTestMixDrSwitchs(ClientBootstrap bootstrap, PofPerfConfig config) {
		List<PofSwitchSimulator> switchList = new ArrayList<PofSwitchSimulator>(); 
		PofSwitchSimulator s1 = new PofSwitchSimulator(bootstrap,config);
		PofSwitchSimulator s2 = new PofSwitchSimulator(bootstrap,config);
		PofSwitchSimulator s3 = new PofSwitchSimulator(bootstrap,config);
		PofSwitchSimulator s4 = new PofSwitchSimulator(bootstrap,config);
		//动态路由id
		s1.setId(5);
		s2.setId(6);
		s3.setId(7);
		s4.setId(8);
		switchList.add(s1);
		switchList.add(s2);
		switchList.add(s3);
		switchList.add(s4);
		//线性
		s1.getPort(1).setObj(s2.getPort(0));
		s2.getPort(0).setObj(s1.getPort(1));
		s2.getPort(1).setObj(s3.getPort(0));
		s3.getPort(0).setObj(s2.getPort(1));
		s3.getPort(1).setObj(s4.getPort(0));
		s4.getPort(0).setObj(s3.getPort(1));
		return switchList;
    }
	
}

