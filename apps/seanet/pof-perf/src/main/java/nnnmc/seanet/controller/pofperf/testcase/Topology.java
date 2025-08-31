package nnnmc.seanet.controller.pofperf.testcase;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Executors;

import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;

import nnnmc.seanet.controller.pofperf.Host;
import nnnmc.seanet.controller.pofperf.PofChannelHandler;
import nnnmc.seanet.controller.pofperf.PofMessageDecoder;
import nnnmc.seanet.controller.pofperf.PofMessageEncoder;
import nnnmc.seanet.controller.pofperf.PofPerfConfig;
import nnnmc.seanet.controller.pofperf.PofSwitch;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;
import nnnmc.seanet.controller.pofperf.util.GetRandomIP;
import nnnmc.seanet.controller.pofperf.util.topo.GrigTopologySimulator;
import nnnmc.seanet.controller.pofperf.util.topo.LeafSpineTopologySimulator;
import nnnmc.seanet.controller.pofperf.util.topo.LinearOrRingTopologySimulator;
import nnnmc.seanet.controller.pofperf.util.topo.TopoHostConnection;
import nnnmc.seanet.controller.pofperf.util.topo.TreeTopologySimulator;

public class Topology {
	private static List<PofSwitchSimulator> switchList = new ArrayList<PofSwitchSimulator>();
	private static List<Host> hostList = new ArrayList<Host>();
	
	public static String CONTROLLER_IP = "192.168.186.11";
	public static String DEFAULT_TOPO = "linear,100,0";
	public static int DEFAULT_PORT = 6643;
	public static int DEFAULT_THREADS = 2;
	

	public Topology(ClientBootstrap bootstrap, PofPerfConfig config) {
		/**
		 * single,h h: number of hosts per switch linear,s,h s: number of switches, h:
		 * number of hosts per switch ring,s,h grid,r,c,h r: rows, c: columns tree,d,f,h
		 * d: depth, f: fanout leaf-spine,sp,l,h sp:number of spine switches, l:number
		 * of leaf switches
		 */

		String topo = config.getTopo();

		int switchNum = 0;
		int hostNum = 0;
		int row = 0;
		int columns = 0;
		int depth = 0;
		int fanout = 0;
		int spine = 0;
		int leaf = 0;
		int portNum = PofSwitch.PORT_NUM;

		String[] topos = topo.split(",");
		if (topos.length <= 0) {
			System.out.println("Topology type: Error！------topos.length <= 0");
		} else {
			String topoType = topos[0];

			switch (topoType) {
			case "single":
				try {
					switchNum = 1;
					hostNum = Integer.parseInt(topos[1]);
					PofSwitchSimulator singleSw = new PofSwitchSimulator(bootstrap, config);
					switchList.add(singleSw);

					if (portNum < hostNum) {
						System.out.println(
								"Topolog parameter: Error！-------portNum=" + portNum + " < hostNum=" + hostNum);
					} else if (hostNum == 0) {
						System.out.println("hostNum == 0");
					} else {
						for (int j = 0; j < hostNum; j++) {
							String hostIp = GetRandomIP.getRandomIP();
							System.out.println("hostIp : " + hostIp);

							Host h = new Host(hostIp);
							hostList.add(h);
							singleSw.getPort(1 + j).setObj(h);
						}
					}

				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}

				break;

			case "linear":
				try {
					switchNum = Integer.parseInt(topos[1]);
					hostNum = Integer.parseInt(topos[2]);

					if (switchNum == 0 || (portNum < (hostNum + 2))) {
						System.out.println("Topolog parameter: Error！-----switchNum =" + switchNum + " || (portNum="
								+ portNum + " < (hostNum+2)=" + (hostNum + 2) + " )");
					} else if (switchNum != 0 && hostNum == 0) {
						System.out.println("hostNum == 0");
						switchList = LinearOrRingTopologySimulator.subSwitchConnLinearOrRing(switchNum, bootstrap,
								config);

					} else {
						switchList = LinearOrRingTopologySimulator.subSwitchConnLinearOrRing(switchNum, bootstrap,
								config);
						hostList = TopoHostConnection.subHostConn(switchList, switchNum, hostNum, 3, 0);
					}

				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}

				break;

			case "ring":
				try {
					switchNum = Integer.parseInt(topos[1]);
					hostNum = Integer.parseInt(topos[2]);

					if (switchNum == 0 || (portNum < (hostNum + 2))) {
						System.out.println("Topolog parameter: Error！-------switchNum=" + switchNum + " || (portNum="
								+ portNum + "< (hostNum+2)=" + (hostNum + 2) + ")");
					} else if (switchNum != 0 && hostNum == 0) {
						System.out.println("hostNum == 0");
						switchList = LinearOrRingTopologySimulator.subSwitchConnLinearOrRing(switchNum, bootstrap,
								config);
						switchList.get(0).getPort(0).setObj(switchList.get(switchNum-1).getPort(1));
						switchList.get(switchNum-1).getPort(1).setObj(switchList.get(0).getPort(0));

					} else {
						switchList = LinearOrRingTopologySimulator.subSwitchConnLinearOrRing(switchNum, bootstrap,
								config);
						hostList = TopoHostConnection.subHostConn(switchList, switchNum, hostNum, 3, 0);

						switchList.get(0).getPort(2).setObj(switchList.get(switchNum-1).getPort(2));
						switchList.get(switchNum-1).getPort(2).setObj(switchList.get(0).getPort(2));
					}

				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}

				break;

			case "grid":
				try {
					row = Integer.parseInt(topos[1]);
					columns = Integer.parseInt(topos[2]);
					hostNum = Integer.parseInt(topos[3]);
					switchNum = (row * columns);

					if (switchNum == 0 || (portNum < (hostNum + 4))) {
						System.out.println("Topolog parameter: Error！-------switchNum=" + switchNum + " || (portNum="
								+ portNum + "< (hostNum+4)=" + (hostNum + 4) + ")");
					} else if (switchNum != 0 && hostNum == 0) {
						System.out.println("hostNum == 0");
						switchList = GrigTopologySimulator.subSwitchConnGrid(row, columns, hostNum, bootstrap, config);
					} else {
						switchList = GrigTopologySimulator.subSwitchConnGrid(row, columns, hostNum, bootstrap, config);
						hostList = TopoHostConnection.subHostConn(switchList, switchNum, hostNum, 4, 0);
					}

				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}

				break;

			case "tree":
				try {
					depth = Integer.parseInt(topos[1]);
					fanout = Integer.parseInt(topos[2]);
					hostNum = Integer.parseInt(topos[3]);
					switchNum = (int) ((Math.pow(fanout, depth + 1) - 1) / (fanout - 1));

					if (switchNum == 0 || (portNum < (hostNum + fanout))) {
						System.out.println("Topolog parameter: Error！-------switchNum=" + switchNum + " || (portNum="
								+ portNum + "< (hostNum+fanout+1)=" + (hostNum + fanout + 1) + ")");

					} else if (switchNum != 0 && hostNum == 0) {
						System.out.println("hostNum == 0");
						switchList = TreeTopologySimulator.subSwitchConnTree(depth, fanout, hostNum, switchNum,
								bootstrap, config);
					} else {
						switchList = TreeTopologySimulator.subSwitchConnTree(depth, fanout, hostNum, switchNum,
								bootstrap, config);
						int needConnHostOfSwitchNum = switchNum - (int) Math.pow(fanout, depth);
						hostList = TopoHostConnection.subHostConn(switchList, switchNum, hostNum, (fanout + 1),
								needConnHostOfSwitchNum);

					}

				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}

				break;

			case "leaf-spine":

				try {
					spine = Integer.parseInt(topos[1]);
					leaf = Integer.parseInt(topos[2]);
					hostNum = Integer.parseInt(topos[3]);
					switchNum = spine + leaf;

					int needPortNum = 0;
					if (Math.max(spine, leaf) == spine) {
						needPortNum = spine + hostNum;
					} else {
						needPortNum = leaf > (spine + hostNum) ? leaf : spine + hostNum;
					}

					if (switchNum == 0 || (portNum < needPortNum)) {
						System.out.println("Topolog parameter: Error！--------switchNum =" + switchNum + " || (portNum= "
								+ portNum + "< needPortNum=" + needPortNum + ")");
					} else if (switchNum != 0 && hostNum == 0) {
						System.out.println("hostNum == 0");
						switchList = LeafSpineTopologySimulator.subSwitchConnLeafSpine(spine, leaf, hostNum, switchNum,
								bootstrap, config);
					} else {
						switchList = LeafSpineTopologySimulator.subSwitchConnLeafSpine(spine, leaf, hostNum, switchNum,
								bootstrap, config);
						hostList = TopoHostConnection.subHostConn(switchList, switchNum, hostNum, (spine + 2), spine);
					}

				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}

				break;

			default:
				break;
			}

			System.out.println(">>>>>>>>>> topoType:" + topoType + "; switchNum=" + switchNum + "; hostNum=" + hostNum
					+ "; row=" + row + "; columns=" + columns + "; depth=" + depth + "; fanout=" + fanout + "; spine="
					+ spine + "; leaf=" + leaf + " <<<<<<<<<<");
		}

	}

	public void init() {
		for(PofSwitch s:switchList) {
			s.start();
			try {
				Thread.sleep(200);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
	}

	public void destroy() {
		for(PofSwitch s:switchList) {
			s.stop();
		}
	}
	

	public static void main(String[] args) {
		ClientBootstrap bootstrap = null;
		Topology topology = null;
		//可配置拓扑: "single,h"; "linear,s,h"; "ring,s,h"; "grid,r,c,h"; "tree,d,f,h"; "leaf-spine,sp,l,h" 
		
		if(args.length == 2) {
			CONTROLLER_IP = args[0];
			DEFAULT_TOPO = args[1];
		}
		
		try {

			String topoConfig = DEFAULT_TOPO;
			PofPerfConfig config = new PofPerfConfig();
			config.setThreads(DEFAULT_THREADS);
			config.setIp(CONTROLLER_IP);
			config.setPort(DEFAULT_PORT);
			config.setTopo(topoConfig);
			config.setEnablePacketIn(true);
			config.setEnableRecordForLLDP(true);

			bootstrap = new ClientBootstrap(new NioClientSocketChannelFactory(Executors.newCachedThreadPool(),
					Executors.newCachedThreadPool(), config.getThreads()));
			bootstrap.setOption("tcpNoDelay", true);

			bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
				@Override
				public ChannelPipeline getPipeline() throws Exception {
					return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
				}
			});

			// Start the connection attempt.
			topology = new Topology(bootstrap, config);
			topology.init();
			
			readConsole(config);
			
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}

	}
	
	
	public static void readConsole(PofPerfConfig config) throws InterruptedException {

		InputStreamReader is = new InputStreamReader(System.in);
		BufferedReader br = new BufferedReader(is);
		while (true) {
			System.out.println("Please Enter Command:(example:shutdown sw or shutdown link)");
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");

			try {
				String name = br.readLine();
				System.out.println("The Command Is:" + name);
				switch (name) {
				case "shutdown sw":
				{
					PofSwitch s = switchList.get(0);
					s.stop();
					System.out.println("****** shutdown sw time:"+sdf.format(new Date()) + "/s");
				}
					break;
					
				case "shutdown link":
				{
					PofSwitch s0 = switchList.get(0);
					s0.getPort(1).disconnect();
					
					PofSwitch s1 = switchList.get(1);
					s1.getPort(0).disconnect();
					System.out.println("****** shutdown link time:"+sdf.format(new Date()) + "/s");
				}
					break;
				
				default:
					break;

				}
			} catch (IOException e) {
				e.printStackTrace();
			}

		}
	}
	
	

}
