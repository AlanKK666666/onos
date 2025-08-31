package nnnmc.seanet.controller.pofperf.util.topo;

import java.util.ArrayList;
import java.util.List;

import nnnmc.seanet.controller.pofperf.Host;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;
import nnnmc.seanet.controller.pofperf.util.GetRandomIP;
import nnnmc.seanet.controller.pofperf.util.RandomUtil;

public class TopoHostConnection {
	
	public static List<Host> subHostConn(List<PofSwitchSimulator> switchList, int switchNum, int hostNum, int hostFirstPort, int startSwitchNum) {
		try {
			List<Host> hostList=new ArrayList<Host>();
			
			for(int i=startSwitchNum; i<switchNum; i++) {
				PofSwitchSimulator s = switchList.get(i);
				for(int j=0; j<hostNum; j++) {
					Host h=new Host(GetRandomIP.getRandomIP(),RandomUtil.getRandomMac()); 
					hostList.add(h);
					s.getPort(hostFirstPort+j).setObj(h);
					h.connect(s.getPort(hostFirstPort+j));
				}
			}
			return hostList;
			
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
		
	}

}
