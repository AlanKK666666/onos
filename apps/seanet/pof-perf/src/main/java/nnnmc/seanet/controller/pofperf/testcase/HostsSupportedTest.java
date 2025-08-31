package nnnmc.seanet.controller.pofperf.testcase;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.UnknownHostException;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

import org.apache.mina.util.ConcurrentHashSet;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onlab.packet.Ethernet;
import org.onlab.packet.MacAddress;

import nnnmc.seanet.controller.pofperf.Host;
import nnnmc.seanet.controller.pofperf.PofChannelHandler;
import nnnmc.seanet.controller.pofperf.PofMessageDecoder;
import nnnmc.seanet.controller.pofperf.PofMessageEncoder;
import nnnmc.seanet.controller.pofperf.PofPerfConfig;
import nnnmc.seanet.controller.pofperf.PofSwitch;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;
import nnnmc.seanet.controller.pofperf.util.GetRandomIP;
import nnnmc.seanet.controller.pofperf.util.RandomUtil;

/*
 * 测试最大支持主机数量:
0,控制器屏蔽routingApp中回复arp/ndp时候getHostFromHostService以及下发表项的代码
1,启动init,fib,routing应用
2,所有主机连接在交换机设备的某一个端口上，该端口作为主机的网关所配置的ip为：
interface-add -m A4:23:05:00:50:00 -i 10.0.0.1/8  pof:0000000000000005/5 veth10

3,设置PofSwitchSimulator中DIRECT_PACKET_IN_FLAG=true;
4,Host.java中收到arp reply的打印屏蔽;
5,每台交换机模拟器端口数为8
 * */

public class HostsSupportedTest {
	
	public static Map<Integer, PofSwitchSimulator> switchMap = new ConcurrentHashMap<Integer, PofSwitchSimulator>();
	public static Map<String, Host> hostMap = new ConcurrentHashMap<String, Host>();
	public static Set<String> hostIpSet = new ConcurrentHashSet<String>();
	
	public static int dpid = 5; //0000000000000005
	public static int switchNum = 0;   
	public static int hostNum = 0; 
	
	public static String CONTROLLER_IP = "192.168.186.11";
	
	public static String DEFAULT_TOPO = "test,1000";   
	public static int DEFAULT_PORT = 6643;
	public static int DEFAULT_THREADS = (Runtime.getRuntime().availableProcessors()*2)/3;

	public HostsSupportedTest(ClientBootstrap bootstrap, PofPerfConfig config) throws UnknownHostException {

		String topo = config.getTopo();
		String[] topos = topo.split(",");
		if (topos.length <= 0) {
			System.out.println("Topology type: Error！------topos.length <= 0");
		} else {
			String topoType = topos[0];
			
			try {
				hostNum = Integer.parseInt(topos[1]);
				
				PofSwitchSimulator singleSw = new PofSwitchSimulator(bootstrap, config);
				singleSw.setId(dpid);
				switchMap.put(dpid, singleSw);
				
			} catch (Exception e) {
				e.printStackTrace();
				throw new RuntimeException(e);
			}

			System.out.println(">>>>>>>>>> topoType=" + topoType + "; controller IP="+CONTROLLER_IP+ "; hostNum="+hostNum+" <<<<<<<<<<");
		}

	}
	
	
	private static boolean hasHost(String hostIp, String hostMac) {
		boolean hasHost = false;
		
		Collection<Host> hosts = hostMap.values();
		Set<String> hostMacSet = hostMap.keySet();
		
		if(hosts == null || hosts.isEmpty() || hostMacSet.isEmpty() || hostIpSet.isEmpty()) {
			return false;
		}
		
		
		if(hostMacSet.contains(hostMac) || hostIpSet.contains(hostIp)) {
			hasHost = true;
		}
		
		return hasHost;
	}

	public void init() {
		for(PofSwitch s:switchMap.values()) {
			s.start();
		}
	}

	public void destroy() {
		for(PofSwitch s:switchMap.values()) {
			s.stop();
		}
	}
	

	public static void main(String[] args) {
		System.out.println("start...");
		
		if(args.length >= 3) {
			CONTROLLER_IP = args[0];
			DEFAULT_PORT = Integer.valueOf(args[1]);
			//"test,1000":1000表示设置的主机数量s
			DEFAULT_TOPO = args[2]; 
		}

		System.out.println("CONTROLLER_IP="+CONTROLLER_IP+",DEFAULT_PORT="+DEFAULT_PORT+",DEFAULT_TOPO="+DEFAULT_TOPO);
		
		ClientBootstrap bootstrap = null;
		HostsSupportedTest topology = null;
		//可配置拓扑
		
		try {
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
			topology = new HostsSupportedTest(bootstrap, config);
			topology.init();
			
			readConsole(topology);

		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}

	}


	public static void readConsole(HostsSupportedTest topology) throws InterruptedException {
		
		InputStreamReader is = new InputStreamReader(System.in);
		BufferedReader br = new BufferedReader(is);
		while (true) {
			System.out.println("Please Enter Command:(example:arp)");
			try {
				String name = br.readLine();
				System.out.println("The Command Is:" + name);
				
				if("arp".equals(name)) {
					
					for (int j = 0; j < hostNum; j++) {
						String hostIp = GetRandomIP.getRandomIP();
						String hostMac = RandomUtil.getRandomMac();
						
						MacAddress hostMacAddr = MacAddress.valueOf(hostMac);
						
						//host的ip和mac不能重复,且主机mac不能为广播地址和组播地址
						while(hasHost(hostIp,hostMac) || hostMacAddr.isBroadcast() || hostMacAddr.isMulticast()) {
							hostIp = GetRandomIP.getRandomIP();
							hostMac = RandomUtil.getRandomMac();
						}
						
						Host h=new Host(hostIp,hostMac); 

						//所有主机都连接在交换机的5号端口
						switchMap.get(dpid).getPort(5).setObj(h);
						h.connect(switchMap.get(dpid).getPort(5));
						hostMap.put(hostMac, h);
						hostIpSet.add(hostIp);
						
						h.arp("10.0.0.1", Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
						
						if((j+1)%20000 == 0) {
							//每轮间隔20m
							Thread.sleep(20);
							System.out.printf("------------------- "+(j+1)+" ------------------"+"\n");
						}
					}
				}
				
			} catch (IOException e) {
				e.printStackTrace();
			}

		}
	}
	

}
