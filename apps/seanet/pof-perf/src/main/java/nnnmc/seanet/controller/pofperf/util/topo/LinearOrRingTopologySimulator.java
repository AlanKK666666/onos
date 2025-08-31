package nnnmc.seanet.controller.pofperf.util.topo;

import java.util.ArrayList;
import java.util.List;

import org.jboss.netty.bootstrap.ClientBootstrap;

import nnnmc.seanet.controller.pofperf.PofPerfConfig;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;

public class LinearOrRingTopologySimulator {
	
	public static List<PofSwitchSimulator> subSwitchConnLinearOrRing(int switchNum, ClientBootstrap bootstrap, PofPerfConfig config) {  
		try {
			List<PofSwitchSimulator> switchList=new ArrayList<PofSwitchSimulator>(); 
			
			PofSwitchSimulator s0 = new PofSwitchSimulator(bootstrap,config);
			s0.setId(0000000000000001);
			switchList.add(s0);
			for(int i=1; i<switchNum; i++) {
				PofSwitchSimulator s = new PofSwitchSimulator(bootstrap,config);
				int dpid = i+1;
				s.setId(dpid);
				switchList.add(s);
				switchList.get(i).getPort(0).setObj(switchList.get(i-1).getPort(1)); //port number from 0
				switchList.get(i-1).getPort(1).setObj(switchList.get(i).getPort(0));
			}
			
			return switchList;
			
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
		
	}

}
