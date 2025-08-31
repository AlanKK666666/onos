package nnnmc.seanet.controller.pofperf;

import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.Channel;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onosproject.floodlightpof.protocol.OFControllerRole;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFPacketIn;
import org.onosproject.floodlightpof.protocol.OFPacketIn.OFPacketInReason;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SimplePofSwitch extends PofSwitch {
	private final Logger log = LoggerFactory.getLogger(getClass());

	private AtomicBoolean reconnect = new AtomicBoolean(false);
	private List<String> controllerIps = new ArrayList<String>();
	private int port;
	public List<PofChannel> channels = new CopyOnWriteArrayList<>();
	private ClientBootstrap bootstrap;
	private ScheduledExecutorService executorService=null;

	public static void main(String[] args) {
		List<String> controllerIps = new ArrayList<String>();
		controllerIps.add("192.168.186.152");
		controllerIps.add("192.168.186.153");
		controllerIps.add("192.168.186.154");

		ClientBootstrap bootstrap = null;
		try {
			bootstrap = new ClientBootstrap(new NioClientSocketChannelFactory(Executors.newCachedThreadPool(),
					Executors.newCachedThreadPool(), 1));
			bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
				@Override
				public ChannelPipeline getPipeline() throws Exception {
					return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
				}
			});

			SimplePofSwitch sw = new SimplePofSwitch(1, 2, controllerIps, 6643, true, bootstrap);
			sw.start();

			Thread.sleep(3600000);
			bootstrap.shutdown();
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	public SimplePofSwitch(int id, int portNum, List<String> controllerIps, int port, boolean reconnect,
			ClientBootstrap bootstrap) {		
		super(id,portNum);
		this.controllerIps = controllerIps;
		this.port = port;
		this.reconnect.set(reconnect);
		this.bootstrap = bootstrap;
		
		executorService = newSingleThreadScheduledExecutor();
		executorService.scheduleWithFixedDelay(() -> {
			for (int i = 0; i < channels.size(); i++) {
				PofChannel pofChannel = channels.get(i);
				if (this.reconnect.get() && (pofChannel.getState()==PofSwitchState.INIT)) {
					pofChannel.open();
				}
			}
        }, 3, 3, TimeUnit.SECONDS);		
	}

	public void packetReceived(PofSwitchPort port, byte[] pkt) {
		if (this.getState() != PofSwitchState.ACTIVE) {
			return;
		}
		List<OFMessage> msglist = new ArrayList<OFMessage>();
		OFPacketIn packetIn = new OFPacketIn();
		packetIn.setBufferId(0xffffffff);
		packetIn.setTotalLength((short) pkt.length);
		packetIn.setReason(OFPacketInReason.OFPR_NO_MATCH);
		packetIn.setTableId((byte) 0);
		packetIn.setCookie(System.nanoTime());
		packetIn.setDeviceId(this.getId());
		packetIn.setSlotId((short) 0);
		packetIn.setPortId((short) port.getId());
		packetIn.setPacketData(pkt);

		msglist.add(packetIn);

		for (int i = 0; i < channels.size(); i++) {
			PofChannel pofChannel = channels.get(i);
			if (pofChannel.getRole().equals(OFControllerRole.ROLE_MASTER) && getState() == PofSwitchState.ACTIVE) {
				Channel channel = pofChannel.getChannel();
				if (channel != null && channel.isWritable()){
					channel.write(msglist);
				}
			}
		}
	}

	public int getState() {
		for (int i = 0; i < channels.size(); i++) {
			PofChannel pofChannel = channels.get(i);
			if (pofChannel.getRole().equals(OFControllerRole.ROLE_MASTER)) {
				return pofChannel.getState();
			}
		}
		return PofSwitchState.INIT;
	}
	
	public String getMaster() {
		for (int i = 0; i < channels.size(); i++) {
			PofChannel pofChannel = channels.get(i);
			if (pofChannel.getRole().equals(OFControllerRole.ROLE_MASTER)) {
				return pofChannel.getControllerIp();
			}
		}
		return null;
	}

	private static AtomicInteger rr = new AtomicInteger(0);
	@Override
	public void start() {
		stop();
		channels.clear();
		rr.incrementAndGet();
		for (int i = 0; i < controllerIps.size(); i++) {
			String controllerIp = controllerIps.get((i+rr.get())%controllerIps.size());
			PofChannel pofChannel = new PofChannel(this, controllerIp, port, reconnect.get(), bootstrap);
			channels.add(pofChannel);
			pofChannel.open();
		}
	}

	@Override
	public void stop() {
		for (int i = 0; i < channels.size(); i++) {
			channels.get(i).setReconnect(false);
			channels.get(i).close();
		}
		executorService.shutdownNow();
	}

	public static void init() {
		rr.set(0);
	}

	public void packetInPacket(byte[] pkt, short portId, short tableId) {

	}
}
