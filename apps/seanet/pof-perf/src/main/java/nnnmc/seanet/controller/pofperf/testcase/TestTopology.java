package nnnmc.seanet.controller.pofperf.testcase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimerTask;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;

import nnnmc.seanet.controller.pofperf.PofChannelHandler;
import nnnmc.seanet.controller.pofperf.PofMessageDecoder;
import nnnmc.seanet.controller.pofperf.PofMessageEncoder;
import nnnmc.seanet.controller.pofperf.PofPerfConfig;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;

public class TestTopology {
	//配置项
	public static String CONTROLLER_IP = "192.168.186.253";
	public static int DEFAULT_THREADS = 4;
	public static String DEFAULT_TOPO = "single,2";
	public static int DEFAULT_PORT = 6643;
	public static boolean DEFAULT_ENABLE_PACKET_IN = true;
	public static boolean ENABLED_RECORD_FOR_LLDP = true;
	
	public static void main(String[] args) {
		System.out.println("test begin");
		if(args.length == 3) {
			if(args[0].equals("false")) {
				ENABLED_RECORD_FOR_LLDP = false;	
			} else {
				ENABLED_RECORD_FOR_LLDP = true;
			}
			DEFAULT_TOPO = args[1];
			CONTROLLER_IP = args[2];
		}
		
		try {
			PofPerfConfig config = new PofPerfConfig();
			config.setThreads(DEFAULT_THREADS);
			config.setIp(CONTROLLER_IP);
			config.setPort(DEFAULT_PORT);
			config.setTopo(DEFAULT_TOPO);
			config.setEnablePacketIn(DEFAULT_ENABLE_PACKET_IN);
			config.setEnableRecordForLLDP(ENABLED_RECORD_FOR_LLDP);
			
			System.out.println("config = " + config);
			
			ClientBootstrap bootstrap = null;
			Topology topology = null;
			
			bootstrap = new ClientBootstrap(new NioClientSocketChannelFactory(Executors.newCachedThreadPool(), Executors.newCachedThreadPool(), config.getThreads()));
			bootstrap.setOption("tcpNoDelay", true);

			bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
				@Override
				public ChannelPipeline getPipeline() throws Exception {
					return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
				}
			});

			// Start the connection attempt.
			topology = new Topology(bootstrap,config);
			topology.init();
			
			if(config.isEnableRecordForLLDP()) {
				ScheduledExecutorService scheduledExecutorService = Executors.newSingleThreadScheduledExecutor();
				TimerTask task = new TimerTask() {
					private long lastRecord = 0;
					private long lastUpdateTime = 0;
					private long resetTime = 10*1000;
					
					@Override
					public void run() {
						if(PofSwitchSimulator.lastLLDPPacketInTime != 0) {
							long record = PofSwitchSimulator.lastLLDPPacketInTime - PofSwitchSimulator.firstLLDPPacketOutTime;
							if(record != lastRecord) {
								lastRecord = record;
								lastUpdateTime = System.currentTimeMillis();
								
								Date d = new Date();
								SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			            		System.out.println(sdf.format(d) + ",拓扑发现时间：" + record/(float)(1000*1000) + " ms");
							} else {
								long currentTime = System.currentTimeMillis();
								if(Math.abs(currentTime - lastUpdateTime) > resetTime) {
									lastUpdateTime = currentTime;
									System.out.println("重置LLDP计时");
									PofSwitchSimulator.lastLLDPPacketInTime = 0; 
									PofSwitchSimulator.firstLLDPPacketOutTime = 0;
								}
							}
						}
					}
				};
				scheduledExecutorService.scheduleAtFixedRate(task, 0, 1, TimeUnit.SECONDS);
			}
			
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
		System.out.println("test end");
	}
}
