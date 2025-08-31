package nnnmc.seanet.controller.pofperf.testcase2;

import nnnmc.seanet.controller.pofperf.*;
import nnnmc.seanet.controller.pofperf.util.topo.AlphaTopologySimulator;
import nnnmc.seanet.controller.pofperf.util.topo.TestTopologySimulator;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onlab.packet.Ethernet;
import org.onosproject.floodlightpof.protocol.OFFlowMod;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * @author puhaiyang
 * @since 2022/9/27 13:43
 * 路由测试
 */
public class RoutingTopologyTest {
	private static List<PofSwitchSimulator> switchList = new ArrayList<PofSwitchSimulator>();
	private static List<Host> hostList = new ArrayList<Host>();
	
//	public static String CONTROLLER_IP = "192.168.20.87";
//	public static String CONTROLLER_IP = "192.168.81.141";
	public static String CONTROLLER_IP = "192.168.20.17";
//	public static String DEFAULT_TOPO = "test";
	public static String DEFAULT_TOPO = "test2";
	public static int DEFAULT_PORT = 6643;
	public static int DEFAULT_THREADS = 2;


	public RoutingTopologyTest(ClientBootstrap bootstrap, PofPerfConfig config) throws UnknownHostException {

		String topo = config.getTopo();
		String[] topos = topo.split(",");
		
		if (topos.length <= 0) {
			System.out.println("Topology type: Error！------topos.length <= 0");
		} else {
			String topoType = topos[0];
			
			switch (topoType) {
			
			case "alpha":
				// switchNum = 5; hostNum = 3
				try {
					switchList = AlphaTopologySimulator.subSwitchConn(bootstrap, config);
					hostList = AlphaTopologySimulator.subHostConn(switchList);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}

				break;

			case "test":
				// switchNum = 2; hostNum = 2
				try {
					switchList = TestTopologySimulator.subSwitchConn(bootstrap, config);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}

				break;
			case "test2":
				// switchNum = 3; hostNum = 2
				try {
					switchList = TestTopologySimulator.subSwitchConn(bootstrap, config);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}

				break;
			case "testISIS":
				try {
					switchList = TestTopologySimulator.getTestISISSwitchs(bootstrap, config, 0x30);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}
				break;
			case "testISISVlan":
				try {
					switchList = TestTopologySimulator.getTestISISSwitchs(bootstrap, config, 0x3a);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}
				break;
			case "testISIS-ipv6":
				try {
					switchList = TestTopologySimulator.getTestISISSwitchs(bootstrap, config, 0x40);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}
				break;
			case "testISISVlan-ipv6":
				try {
					switchList = TestTopologySimulator.getTestISISSwitchs(bootstrap, config, 0x4a);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}
				break;
			case "testMixDr":
				try {
//					switchList = TestTopologySimulator.getTestMixDrSwitchs(bootstrap, config);
					switchList = TestTopologySimulator.getTestOSPFSwitchs(bootstrap, config, 0x50);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}
				break;
			case "testMixDrVlan":
				try {
//					switchList = TestTopologySimulator.getTestMixDrSwitchs(bootstrap, config);
					switchList = TestTopologySimulator.getTestOSPFSwitchs(bootstrap, config, 0x5a);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}
				break;
			case "testOSPF":
				try {
					switchList = TestTopologySimulator.getTestOSPFSwitchs(bootstrap, config, 0x0a);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}
				break;
			case "testOSPFVlan":
				try {
					switchList = TestTopologySimulator.getTestOSPFSwitchs(bootstrap, config, 0x10);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}
				break;
			case "testOSPFv3":
				try {
					switchList = TestTopologySimulator.getTestOSPFSwitchs(bootstrap, config, 0x20);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}
				break;
			case "testOSPFv3Vlan":
				try {
					switchList = TestTopologySimulator.getTestOSPFSwitchs(bootstrap, config, 0x2a);
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException(e);
				}
				break;
			default:
				break;
			}

			System.out.println(">>>>>>>>>> topoType=" + topoType + "; controller IP="+CONTROLLER_IP+" <<<<<<<<<<");
		}

	}

	public void init() {
		for(PofSwitch s:switchList) {
			s.start();
		}
	}

	public void destroy() {
		for(PofSwitch s:switchList) {
			s.stop();
		}
	}
	

	public static void main(String[] args) {
		ClientBootstrap bootstrap = null;
		RoutingTopologyTest topology = null;
		//可配置拓扑
		
		try {
			//"alpha","test","testISIS","testISISVlan",...
			String topoConfig = DEFAULT_TOPO;
			
			PofPerfConfig config = new PofPerfConfig();
			config.setThreads(DEFAULT_THREADS);
			config.setTopo(topoConfig);
			config.setIp(CONTROLLER_IP);
			config.setPort(DEFAULT_PORT);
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
			topology = new RoutingTopologyTest(bootstrap, config);
			topology.init();
			
			readConsole(config);

		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}

	}

	/*
	 * not vlan & not qinq:short vlanID = Ethernet.VLAN_UNTAGGED;short qinqVID =
	 * Ethernet.VLAN_UNTAGGED; vlan:short vlanID = 3;short qinqVID =
	 * Ethernet.VLAN_UNTAGGED; qinq:short vlanID = 3;short qinqVID = 4;
	 */
	public static void readConsole(PofPerfConfig config) throws InterruptedException {
		String ACCESS_SWITCH_HOST1_MAC = "c0:64:05:fe:10:11";
		String ACCESS_SWITCH_HOST2_MAC = "c0:64:05:fe:20:02";
		String ACCESS_SWITCH_HOST3_MAC = "c0:64:05:fe:30:03";
		String ACCESS_SWITCH_HOST1_IP = "192.168.240.2";
		String ACCESS_SWITCH_HOST2_IP = "192.168.11.2";
		String ACCESS_SWITCH_HOST1_IPV6 = "2001:1::2";
		String ACCESS_SWITCH_HOST2_IPV6 = "2001:3::2";
		Host h1 = null;
		Host h2 = null;
		Host h3 = null;
		if ("testOSPF".equals(config.getTopo()) || "testOSPFVlan".equals(config.getTopo())
				|| "testOSPFv3".equals(config.getTopo()) || "testOSPFv3Vlan".equals(config.getTopo())) {
			h1 = new Host("10.4.1.2", "2001:3::2", ACCESS_SWITCH_HOST1_MAC);
			h2 = new Host("10.5.1.2", "2001:4::2", ACCESS_SWITCH_HOST2_MAC);
			h1.connect(switchList.get(0).getPort(1));
			h2.connect(switchList.get(3).getPort(2));
		}
		if ("testISIS".equals(config.getTopo()) || "testISISVlan".equals(config.getTopo())
				|| "testISIS-ipv6".equals(config.getTopo()) || "testISISVlan-ipv6".equals(config.getTopo())) {
			h1 = new Host("10.1.3.2", "2001:5::2", ACCESS_SWITCH_HOST1_MAC);
			h2 = new Host("10.1.4.2", "2001:6::2", ACCESS_SWITCH_HOST2_MAC);
			h3 = new Host("172.16.0.2", "2001:4::2", ACCESS_SWITCH_HOST3_MAC);
			h1.connect(switchList.get(0).getPort(1));
			h2.connect(switchList.get(1).getPort(1));
			h3.connect(switchList.get(3).getPort(2));
		}
		if("test".equals(config.getTopo())) {
			h1 = new Host(ACCESS_SWITCH_HOST1_IP, ACCESS_SWITCH_HOST1_IPV6, ACCESS_SWITCH_HOST1_MAC);
			h2 = new Host(ACCESS_SWITCH_HOST2_IP, ACCESS_SWITCH_HOST2_IPV6, ACCESS_SWITCH_HOST2_MAC);
			//h1和交换机1的1号端口连接
			h1.connect(switchList.get(0).getPort(1));
			//h2和交换机2的2号端口连接
			h2.connect(switchList.get(1).getPort(2));
		}
		if("test2".equals(config.getTopo())) {
			h1 = new Host(ACCESS_SWITCH_HOST1_IP, ACCESS_SWITCH_HOST1_IPV6, ACCESS_SWITCH_HOST1_MAC);
			h2 = new Host(ACCESS_SWITCH_HOST2_IP, ACCESS_SWITCH_HOST2_IPV6, ACCESS_SWITCH_HOST2_MAC);
			//h1和交换机1的1号端口连接
			h1.connect(switchList.get(0).getPort(1));
			//h2和交换机2的2号端口连接
			h2.connect(switchList.get(1).getPort(2));
		}
		if("testMixDr".equals(config.getTopo()) || "testMixDrVlan".equals(config.getTopo())) {
			h1 = new Host("10.4.1.2", "2001:4::2", ACCESS_SWITCH_HOST1_MAC);
			h2 = new Host("10.5.1.2", "2001:5::2", ACCESS_SWITCH_HOST2_MAC);
			h1.connect(switchList.get(0).getPort(1));
			h2.connect(switchList.get(3).getPort(2));
		}
		InputStreamReader is = new InputStreamReader(System.in);
		BufferedReader br = new BufferedReader(is);
		while (true) {
			System.out.println("Please Enter Command:(example:ospf-ping/table)");
			try {
				String name = br.readLine();
				System.out.println("The Command Is:" + name);
				switch (name) {
				case "ospf-ping":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					h1.arp("10.4.1.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h2.arp("10.5.1.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h1.ping(h2.getIp(), Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					break;
				case "ospf-ping-vlan":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					h1.arp("10.4.1.1", (short) 40, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h2.arp("10.5.1.1", (short) 50, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h1.ping(h2.getIp(), (short) 40, Ethernet.VLAN_UNTAGGED);
					break;
				case "ospfv3-ping":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					h1.ndp("2001:3::1", Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h2.ndp("2001:4::1", Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					System.out.println("----------------h1 ping6 h2");
					h1.ping6(h2.getIpv6(), Ethernet.VLAN_UNTAGGED);
					break;
				case "ospfv3-ping-vlan":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					h1.ndp("2001:3::1", (short)101);
					Thread.sleep(2000);
					h2.ndp("2001:4::1", (short)102);
					Thread.sleep(2000);
					System.out.println("----------------h1 ping6 h2");
					h1.ping6(h2.getIpv6(), (short)100);
					break;
				case "isis-ping":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					System.out.println("h3:" + h3);
					h1.arp("10.1.3.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h3.arp("172.16.0.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					System.out.println("----------------h1 ping h3");
					h1.ping(h3.getIp(), Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					break;
				case "isis-ping-vlan":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					System.out.println("h3:" + h3);
					h1.arp("10.1.3.1", (short)30, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h3.arp("172.16.0.1", (short)60, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					System.out.println("----------------h1 ping h3");
					h1.ping(h3.getIp(), (short)30, Ethernet.VLAN_UNTAGGED);
					break;
				case "isis-ping6":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					System.out.println("h3:" + h3);
					h1.ndp("2001:5::1", Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h3.ndp("2001:4::1", Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					System.out.println("----------------h1 ping6 h3");
					h1.ping6(h3.getIpv6(), Ethernet.VLAN_UNTAGGED);
					break;
				case "isis-ping6-vlan":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					System.out.println("h3:" + h3);
					h1.ndp("2001:5::1", (short) 50);
					Thread.sleep(2000);
					h3.ndp("2001:4::1", (short) 40);
					Thread.sleep(2000);
					System.out.println("----------------h1 ping6 h3");
					h1.ping6(h3.getIpv6(), (short) 50);
					break;
				case "mix-ping":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					h1.arp("10.4.1.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h2.arp("10.5.1.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h1.ping(h2.getIp(), Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					break;
				case "mix-ping6":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					h1.ndp("2001:4::1", Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h2.ndp("2001:5::1", Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					System.out.println("----------------h1 ping6 h2");
					h1.ping6(h2.getIpv6(), Ethernet.VLAN_UNTAGGED);
					break;
				case "mix-ping-vlan":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					h1.arp("10.4.1.1", (short) 40, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h2.arp("10.5.1.1", (short) 50, Ethernet.VLAN_UNTAGGED);
					Thread.sleep(2000);
					h1.ping(h2.getIp(), (short) 40, Ethernet.VLAN_UNTAGGED);
					break;
				case "mix-ping6-vlan":
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);
					h1.ndp("2001:4::1", (short) 40);
					Thread.sleep(2000);
					h2.ndp("2001:5::1", (short) 50);
					Thread.sleep(2000);
					System.out.println("----------------h1 ping6 h2");
					h1.ping6(h2.getIpv6(), (short) 40);
					break;
				case "table":
					for (PofSwitchSimulator sw : switchList) {
						System.out.println("####################table begin");
						System.out.println("**********************sw" + sw.getId());
						Byte[] keyArray = sw.tableMap.keySet().stream().sorted().toArray(Byte[]::new);
						for (Byte item : keyArray) {
							for (OFFlowMod flowMod : sw.tableMap.get(item).values()) {
								System.out.println("----------table" + item);
								sw.printFlowMod(flowMod);
							}
						}
						System.out.println("#################### table end");
					}
					break;
				case "ping":
					System.out.print("host1: ipAddress = " + h1.getIp() + " macAddress = " + h1.getMac() + "\n"
							+ "host2: ipAddress = " + h2.getIp() + " macAddress = " + h2.getMac() + "\n");
					for (int i = 5; i > 0; i--) {
						h1.arp("192.168.240.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
						Thread.sleep(2000);
						h2.arp("192.168.11.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
						Thread.sleep(2000);
						h1.ping(h2.getIp(), Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					}
					break;
				case "pinggate":
					System.out.print("host1: ipAddress = " + h1.getIp() + " macAddress = " + h1.getMac() );
					for (int i = 5; i > 0; i--) {
						h1.arp("192.168.240.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
						Thread.sleep(2000);
						h1.ping("192.168.240.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
					}
					break;
				case "ping6":
					h1.connect(switchList.get(0).getPort(1));
					h2.connect(switchList.get(1).getPort(2));
					System.out.println("h1:" + h1);
					System.out.println("h2:" + h2);

					for (int i = 5; i > 0; i--) {
						h1.ping6("2001:1::1", Ethernet.VLAN_UNTAGGED);
						Thread.sleep(2000);
						h2.ping6("2001:3::1", Ethernet.VLAN_UNTAGGED);
						Thread.sleep(2000);
						System.out.println("----------------h1 ping6 h2");
						h1.ping6(h2.getIpv6(), Ethernet.VLAN_UNTAGGED);
					}
					break;
				case "ip":
					String NEW_HOST1_IP = "192.168.240.3";
					h1 = new Host(NEW_HOST1_IP, ACCESS_SWITCH_HOST1_MAC);
					h2 = new Host(ACCESS_SWITCH_HOST2_IP, ACCESS_SWITCH_HOST2_MAC);
					h1.connect(switchList.get(0).getPort(1));
					h2.connect(switchList.get(1).getPort(2));

					System.out.print("host1: ipAddress = " + h1.getIp() + " macAddress = " + h1.getMac() + "\n"
							+ "host2: ipAddress = " + h2.getIp() + " macAddress = " + h2.getMac() + "\n");

					for (int i = 5; i > 0; i--) {
						h1.arp("192.168.240.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
						h2.arp("192.168.11.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);

						h1.ping(h2.getIp(), Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
						Thread.sleep(2000);
					}

					System.out.print("change Ip of the host1: ipAddress = " + h1.getIp() + " macAddress = "
							+ h1.getMac() + "\n");
					break;
				case "mac":
					String NEW_HOST2_MAC = "5a:8e:09:f3:16:82";
					h1 = new Host(ACCESS_SWITCH_HOST1_IP, ACCESS_SWITCH_HOST1_MAC);
					h2 = new Host(ACCESS_SWITCH_HOST2_IP, NEW_HOST2_MAC);
					h1.connect(switchList.get(0).getPort(1));
					h2.connect(switchList.get(1).getPort(2));

					System.out.print("host1: ipAddress = " + h1.getIp() + " macAddress = " + h1.getMac() + "\n"
							+ "host2: ipAddress = " + h2.getIp() + " macAddress = " + h2.getMac() + "\n");

					for (int i = 5; i > 0; i--) {
						h1.arp("192.168.240.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
						h2.arp("192.168.11.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);

						h1.ping(h2.getIp(), Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
						Thread.sleep(2000);
					}

					System.out.print("change Mac of the host2: ipAddress = " + h2.getIp() + " macAddress = "
							+ h2.getMac() + "\n");
					break;
				case "move":
			    	h1 = new Host(ACCESS_SWITCH_HOST1_IP, ACCESS_SWITCH_HOST2_MAC);
					h2 = new Host(ACCESS_SWITCH_HOST2_IP, ACCESS_SWITCH_HOST1_MAC);
					h1.connect(switchList.get(0).getPort(1));
					h2.connect(switchList.get(1).getPort(2));

					System.out.print("host1: ipAddress = " + h1.getIp() + " macAddress = " + h1.getMac() + "\n"
							+ "host2: ipAddress = " + h2.getIp() + " macAddress = " + h2.getMac() + "\n");

					for (int i = 5; i > 0; i--) {
						h1.arp("192.168.240.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
						h2.arp("192.168.11.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);

						h1.ping(h2.getIp(), Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
						Thread.sleep(2000);
					}

					System.out.print("change Mac of the host2: ipAddress = " + h2.getIp() + " macAddress = "
							+ h2.getMac() + "\n");
					break;
				case "vlanID=3":
					// 控制器cli命令行修改interface的vlanid
			    	h1 = new Host(ACCESS_SWITCH_HOST1_IP, ACCESS_SWITCH_HOST1_MAC);
					h2 = new Host(ACCESS_SWITCH_HOST2_IP, ACCESS_SWITCH_HOST2_MAC);
					
					h1.connect(switchList.get(0).getPort(1));
					h2.connect(switchList.get(1).getPort(2));

					System.out.print("host1: ipAddress = " + h1.getIp() + " macAddress = " + h1.getMac() + "\n"
							+ "host2: ipAddress = " + h2.getIp() + " macAddress = " + h2.getMac() + "\n");

					for (int i = 5; i > 0; i--) {
						h1.arp("192.168.240.1", (short) 3, Ethernet.VLAN_UNTAGGED);
						h2.arp("192.168.11.1", (short) 3, Ethernet.VLAN_UNTAGGED);

						h1.ping(h2.getIp(), (short) 3, Ethernet.VLAN_UNTAGGED);
						Thread.sleep(2000);
					}
					break;
				case "vlanID=4":
			    	h1 = new Host(ACCESS_SWITCH_HOST1_IP, ACCESS_SWITCH_HOST1_MAC);
					h2 = new Host(ACCESS_SWITCH_HOST2_IP, ACCESS_SWITCH_HOST2_MAC);
					h1.connect(switchList.get(0).getPort(1));
					h2.connect(switchList.get(1).getPort(2));

					System.out.print("host1: ipAddress = " + h1.getIp() + " macAddress = " + h1.getMac() + "\n"
							+ "host2: ipAddress = " + h2.getIp() + " macAddress = " + h2.getMac() + "\n");

					for (int i = 5; i > 0; i--) {
						h1.arp("192.168.240.1", (short) 4, Ethernet.VLAN_UNTAGGED);
						h2.arp("192.168.11.1", (short) 4, Ethernet.VLAN_UNTAGGED);

						h1.ping(h2.getIp(), (short) 4, Ethernet.VLAN_UNTAGGED);
						Thread.sleep(2000);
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
