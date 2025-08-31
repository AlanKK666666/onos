package nnnmc.seanet.controller.pofperf;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;



import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.controller.pofperf.testcase.Topology;

import java.util.Dictionary;
import java.util.concurrent.Executors;

@Component(immediate = true, enabled = true,
service=PofPerfApp.class,
property = {
        "threads:Integer=2",
	"ip:String=127.0.0.1",
	"port:Integer=6643",
	"topo:String=single,2",
        "enablePacketIn:Boolean=false",

})
public class PofPerfApp {
	private final Logger log = LoggerFactory.getLogger(getClass());

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected ComponentConfigService configService;

	protected ApplicationId appId;

	private static final int DEFAULT_THREADS=2;
	private static final String DEFAULT_IP="127.0.0.1";
	private static final int DEFAULT_PORT=6643;
	private static final String DEFAULT_TOPO="single,2";
	private static final boolean DEFAULT_ENABLE_PACKET_IN=false;
	
	
	protected int threads = DEFAULT_THREADS;

	protected String ip = DEFAULT_IP;

	protected int port = DEFAULT_PORT;

	protected String topo = DEFAULT_TOPO;

	protected boolean enablePacketIn = DEFAULT_ENABLE_PACKET_IN;


	private ClientBootstrap bootstrap = null;
	private Topology topology=null;

    @Modified
    public void modified(ComponentContext context) {
    	readComponentConfiguration(context);
    	stop();
    	start();
    }
    
    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();

        threads=Tools.getIntegerProperty(properties, "threads", DEFAULT_THREADS);
		ip=Tools.get(properties, "ip");
		port=Tools.getIntegerProperty(properties, "port", DEFAULT_PORT);
		topo=Tools.get(properties, "topo");
		enablePacketIn=Tools.isPropertyEnabled(properties, "enablePacketIn", DEFAULT_ENABLE_PACKET_IN);        
		
    }
    
	private void start() {
		System.out.println("start begin");
		
		try {
			PofPerfConfig config=new PofPerfConfig();
			config.setThreads(threads);
			config.setIp(ip);
			config.setPort(port);
			config.setTopo(topo);
			config.setEnablePacketIn(enablePacketIn);
			
			System.out.println("config = " + config);
			
			bootstrap = new ClientBootstrap(new NioClientSocketChannelFactory(Executors.newCachedThreadPool(), Executors.newCachedThreadPool(), config.getThreads()));
			bootstrap.setOption("tcpNoDelay", true);

			bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
				@Override
				public ChannelPipeline getPipeline() throws Exception {
					return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
				}
			});

			// Start the connection attempt.
			topology=new Topology(bootstrap,config);
			topology.init();

			
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
		
		System.out.println("start end");

	}

	private void stop() {
		System.out.println("stop begin");
		
		try {
			topology.destroy();
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
		
		try {
			// Shut down thread pools to exit.
			bootstrap.releaseExternalResources();
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
		
		System.out.println("stop end");
	}

	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("nnnmc.seanet.controller.pofperf");
		configService.registerProperties(getClass());


		start();
		log.info("Started");
	}

	@Deactivate
	public void deactivate(ComponentContext context) {
		stop();

		configService.unregisterProperties(getClass(), false);
		log.info("Stopped.");
	}

}
