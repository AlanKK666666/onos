package nnnmc.seanet.controller.pofperf.util.topo;

import java.util.ArrayList;
import java.util.List;

import org.jboss.netty.bootstrap.ClientBootstrap;

import nnnmc.seanet.controller.pofperf.PofPerfConfig;
import nnnmc.seanet.controller.pofperf.PofSwitch;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;

public class GrigTopologySimulator {
	
	public static List<PofSwitchSimulator> subSwitchConnGrid(int row, int columns, int hostNum, ClientBootstrap bootstrap, PofPerfConfig config) {
		try {
			List<PofSwitchSimulator> switchList=new ArrayList<PofSwitchSimulator>(); 
			
			int switchNum = (row*columns);
			for(int n=0; n<switchNum; n++) {
				PofSwitchSimulator s = new PofSwitchSimulator(bootstrap,config);
				switchList.add(s);
			}
			
			for(int i=1; i<switchNum;i+=columns) {
				for(int b=0; b<columns-1; b++) {
					switchList.get(i+b).getPort(0).setObj(switchList.get(i+b-1).getPort(1));  //port 0-1
				}
			}

			for(int a=0; (a+columns)<switchNum;a+=(2*columns)) {
				for(int j=0; j<columns;j++) {
					switchList.get(j+a).getPort(2).setObj(switchList.get(j+a+columns).getPort(2));  //port 2-2
				}
				
				if((a+2*columns)<switchNum) {
					for(int k=0; k<columns; k++) {
						switchList.get(k+a+columns).getPort(3).setObj(switchList.get(k+a+2*columns).getPort(3));  //port 3-3
					}
				}
			}
			return switchList;

		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
	}

}
