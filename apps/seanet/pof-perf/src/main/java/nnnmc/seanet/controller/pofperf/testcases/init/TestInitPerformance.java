package nnnmc.seanet.controller.pofperf.testcases.init;

import nnnmc.seanet.controller.pofperf.*;
import nnnmc.seanet.controller.pofperf.testcase.Topology;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onlab.packet.Ethernet;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimerTask;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class TestInitPerformance {
	//配置项
	public static String CONTROLLER_IP = "192.168.9.13";
	public static int DEFAULT_THREADS = 4;
	public static String DEFAULT_TOPO = "linear,300,0";
	public static int DEFAULT_PORT = 6643;
	public static boolean DEFAULT_ENABLE_PACKET_IN = true;
	public static boolean ENABLED_RECORD_FOR_LLDP = false;

	public static void main(String[] args) {
		System.out.println("TestInitPerformance begin");
		if(args.length == 1) {
			CONTROLLER_IP = args[0];
		}

		PofPerfConfig config = new PofPerfConfig();
		config.setThreads(DEFAULT_THREADS);
		config.setIp(CONTROLLER_IP);
		config.setPort(DEFAULT_PORT);
		config.setTopo(DEFAULT_TOPO);
		config.setEnablePacketIn(DEFAULT_ENABLE_PACKET_IN);
		config.setEnableRecordForLLDP(ENABLED_RECORD_FOR_LLDP);

		System.out.println("config = " + config);

		try {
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
			Thread.sleep(1000L * 30);
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
		System.out.println("test end");
	}
}
