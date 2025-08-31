package nnnmc.seanet.controller.hca;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimerTask;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.Channel;
import org.jboss.netty.channel.ChannelFuture;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.jboss.netty.handler.timeout.IdleStateHandler;
import org.jboss.netty.util.HashedWheelTimer;
import org.jboss.netty.util.Timer;
import org.onosproject.floodlightpof.protocol.OFMessage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import nnnmc.seanet.controller.hca.event.ClusterEvent;
import nnnmc.seanet.controller.hca.event.CtlEvent;
import nnnmc.seanet.controller.hca.event.CtlMsgEvent;
import nnnmc.seanet.controller.hca.event.DeviceEvent;
import nnnmc.seanet.controller.hca.event.MasterEvent;
import nnnmc.seanet.controller.hca.event.PofMsgEvent;
import nnnmc.seanet.controller.hca.protocol.CtlMessage;
import nnnmc.seanet.controller.hca.event.AbstractListener;
import com.google.common.collect.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 连接到本地控制器和中心控制器
 *
 * @author onos
 */
public class ChannelManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(ChannelManager.class);

    private ClientBootstrap controllerBootstrap = null;
    private ClientBootstrap bootstrap = null;
    private static CtlChannelHandler handler;
    private static PofChannelHandler pofHandler;

    private static Set<Channel> centerControllerChannels = new HashSet<Channel>();
    private static Set<SocketAddress> totalAddr = new HashSet<SocketAddress>();
    private Channel ctlChannel;
    private Channel masterChannel;
    private MasterEvent masterEvent;
    private ClusterEvent clusterEvent;
    private CtlEvent ctlEvent;
    private PofMsgEvent pofMsgEvent;
    private CtlMsgEvent ctlMsgEvent;
    private DeviceEvent deviceEvent;
    private ObjectNode deviceInfo = new ObjectMapper().createObjectNode();


    private ScheduledExecutorService executor;
    private TimerTask reconnectTask = new ReconnectTask();

    private static final int SEND_BUFFER_SIZE = 64 * 1024 * 1024;

    private int workerCount;

    public ScheduledExecutorService getExecutor() {
        return executor;
    }

    public ChannelManager setExecutor(ScheduledExecutorService executor) {
        this.executor = executor;
        return this;
    }

    public MasterEvent getMasterEvent() {
        return masterEvent;
    }

    public ChannelManager setMasterEvent(MasterEvent masterEvent) {
        this.masterEvent = masterEvent;
        return this;
    }

    public DeviceEvent getDeviceEvent() {
        return deviceEvent;
    }

    public ChannelManager setDeviceEvent(DeviceEvent deviceEvent) {
        this.deviceEvent = deviceEvent;
        deviceEvent.addListener(new DeviceListener());
        return this;
    }

    public void start() {
        LOGGER.info("start ChannelManager");
        if (Runtime.getRuntime().availableProcessors() > 1) {
            workerCount = Runtime.getRuntime().availableProcessors() / 2;
        } else {
            workerCount = 1;
        }
        clusterEvent = new ClusterEvent();
        ctlEvent = new CtlEvent();
        pofMsgEvent = new PofMsgEvent();
        ctlMsgEvent = new CtlMsgEvent();

        handler = new CtlChannelHandler().setCtlEvent(ctlEvent).setCtlMsgEvent(ctlMsgEvent);
        clusterEvent.addListener(new ClusterListener());
        ctlEvent.addListener(new CtlListener());
        pofMsgEvent.addListener(new PofMsgListener());
        ctlMsgEvent.addListener(new CtlMsgListener());
        masterEvent.addListener(new MasterListener());
        for (String controllerIp : Config.getControllerIps()) {
            totalAddr.add(new InetSocketAddress(controllerIp, Config.getControllerPort()));
        }

        //connect
        controllerBootstrap = new ClientBootstrap(
				new NioClientSocketChannelFactory(Executors.newCachedThreadPool(),
						Executors.newCachedThreadPool(), workerCount));

        controllerBootstrap.setOption("reuseAddr", true);
        controllerBootstrap.setOption("child.keepAlive", true);
        controllerBootstrap.setOption("child.tcpNoDelay", true);
        controllerBootstrap.setOption("child.sendBufferSize", SEND_BUFFER_SIZE);
        controllerBootstrap.setOption("child.receiveBufferSize", SEND_BUFFER_SIZE);

        controllerBootstrap.setPipelineFactory(new ChannelPipelineFactory() {
            @Override
            public ChannelPipeline getPipeline() throws Exception {
                ChannelPipeline pipeline = Channels.pipeline();
                pipeline.addLast("ofmessagedecoder", new CtlMessageDecoder());
                pipeline.addLast("ofmessageencoder", new CtlMessageEncoder());
                Timer timer = new HashedWheelTimer();
                IdleStateHandler idleHandler = new IdleStateHandler(timer, 25, 30, 0);
                pipeline.addLast("idle", idleHandler);
                pipeline.addLast("handler", handler);
                return pipeline;
            }
        });


        bootstrap = new ClientBootstrap(
				new NioClientSocketChannelFactory(Executors.newCachedThreadPool(),
						Executors.newCachedThreadPool(), workerCount));
        bootstrap.setOption("reuseAddr", true);
        bootstrap.setOption("child.keepAlive", true);
        bootstrap.setOption("child.tcpNoDelay", true);
        bootstrap.setOption("child.sendBufferSize", SEND_BUFFER_SIZE);
        bootstrap.setOption("child.receiveBufferSize", SEND_BUFFER_SIZE);

        bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
            @Override
            public ChannelPipeline getPipeline() throws Exception {
                ChannelPipeline pipeline = Channels.pipeline();
                pipeline.addLast("ofmessagedecoder", new PofMessageDecoder());
                pipeline.addLast("ofmessageencoder", new PofMessageEncoder());
                Timer timer = new HashedWheelTimer();
                IdleStateHandler idleHandler = new IdleStateHandler(timer, 25, 30, 0);
                pipeline.addLast("idle", idleHandler);
                pofHandler = new PofChannelHandler()
						.setClusterEvent(clusterEvent)
						.setMasterEvent(masterEvent)
						.setPofMsgEvent(pofMsgEvent)
						.setDeviceEvent(deviceEvent);
                pipeline.addLast("handler", pofHandler);
                return pipeline;
            }
        });

        //reconnect
        executor.scheduleWithFixedDelay(reconnectTask, 0, 3, TimeUnit.SECONDS);
    }


    public class ClusterListener extends AbstractListener {
        @Override
        public void updateCluster(Set<Channel> channel) {
            centerControllerChannels = channel;
            LOGGER.info("centerControllerChannels : " + centerControllerChannels.toString());
        }
    }

    public class MasterListener extends AbstractListener {
        @Override
        public void updateMaster(Channel channel) {
            masterChannel = channel;
            LOGGER.info("masterChannel : " + masterChannel.toString());
        }
    }

    public class PofMsgListener extends AbstractListener {
        @Override
        public void sendToCtlMsg(CtlMessage msg) {
            if (ctlChannel != null && ctlChannel.isConnected()) {
                LOGGER.debug("pofmessage = " + msg.toString());
                ctlChannel.write(Collections.singletonList(msg));
            }

        }
    }

    public class CtlListener extends AbstractListener {
        @Override
        public void updateCtl(Channel channel) {
            ctlChannel = channel;

            LOGGER.info("ctlChannel : " + ctlChannel.toString());

        }
    }

    public class CtlMsgListener extends AbstractListener {
        @Override
        public void sendToPoflMsg(OFMessage msg) {
            if (masterChannel != null && masterChannel.isConnected()) {
                LOGGER.debug("ctlmessage = " + msg.toString());
                masterChannel.write(Collections.singletonList(msg));

            }
        }

    }

    public class DeviceListener extends AbstractListener {
        @Override
        public void updateDevice(ObjectNode device) {
            deviceInfo = device;
        }
    }


    public void connectController() {
        //controller module
        ChannelFuture future = null;
        try {
            future = controllerBootstrap.connect(new InetSocketAddress(Config.getLocalIp(), Config.getLocalPort()))
										.awaitUninterruptibly();
            if (future.isSuccess()) {
				LOGGER.info("hca connect to local controller success, start connect to center controller.");
                connectCenterController();
            } else {
                Channel ca = future.getChannel();
                ca.disconnect();
                LOGGER.info("hca connect to  local contrller failed, close connection : " + future.getCause());
            }
        } catch (Exception e) {
            if (future != null) {
                Channel ca = future.getChannel();
                if (ca != null) {
                    ca.close();
                }
            }
            LOGGER.error("connectController2 : ", e);
        }
    }

	/**
	 * 连接到中心控制器
	 */
    public void connectCenterController() {
        List<String> ipStrings = Config.getControllerIps();
        for (int i = 0; i < ipStrings.size(); i++) {
            String controllerIp = ipStrings.get(i);
            ChannelFuture future = null;
            try {
                future = bootstrap.connect(new InetSocketAddress(controllerIp, Config.getControllerPort())).awaitUninterruptibly();
                if (future != null && !future.isSuccess()) {
                    Channel ca = future.getChannel();
                    if (ca != null) {
                        ca.close();
					}
					LOGGER.warn("connect to center controller failed, connect failed cause info:{}", future.getCause().toString());
				} else {
                    LOGGER.info(" connect to center controller success, connected channel:{}", future.getChannel());
                }
            } catch (Exception e) {
                if (future != null) {
                    Channel ca = future.getChannel();
                    if (ca != null) {
                        ca.close();
                    }
                }
                LOGGER.error("connect to center controller exception:", e);
            }
        }
    }

    ;

    /**
     * 定时重新连接任务，hca和中心以及hca和本地是建立的http长连接
     */
    class ReconnectTask extends TimerTask {
        public ReconnectTask() {
        }

        ;

        @Override
        public void run() {
            Set<SocketAddress> reconnectAddr;
            if (!deviceInfo.isEmpty()) {
                // 本地控制器连接失败，或连接为空，关闭中心控制器连接
                if ((ctlChannel == null || !ctlChannel.isConnected()) && !centerControllerChannels.isEmpty()) {
                    LOGGER.info(" ctlChannel disconnect , close centerControllerChannels");
                    if (ctlChannel != null) {
                        LOGGER.info(" ctlChannelconnect = " + ctlChannel.toString());
                    }
                    List<Channel> toBeCloseChannels = new ArrayList<Channel>(centerControllerChannels);
                    for (Channel ca : toBeCloseChannels) {
                        ca.close().awaitUninterruptibly();
                    }
                    return;
                }
                // 本地控制器连接和中心控制器连接都为空或连接失败，重新连接
                if ((ctlChannel == null && centerControllerChannels.isEmpty()) ||
                        (!ctlChannel.isConnected() && centerControllerChannels.isEmpty())) {
                    LOGGER.info(" ctlChannel disconnect , centerControllerChannels disconnect");
                    connectController();
                } else if (centerControllerChannels.size() != totalAddr.size()) {
                    Set<SocketAddress> centerControllerAddr = new HashSet<SocketAddress>();
                    for (Channel ca : centerControllerChannels) {
                        centerControllerAddr.add(ca.getRemoteAddress());
                    }
                    reconnectAddr = Sets.difference(totalAddr, centerControllerAddr);
                    LOGGER.info(" reconnect center controllers, reconnectAddr = " + reconnectAddr.toString());
                    for (SocketAddress addr : reconnectAddr) {
                        try {
                            ChannelFuture future = bootstrap.connect(addr).sync();
                            future.awaitUninterruptibly();
                        } catch (Exception e) {
                            LOGGER.error("getReconnect : ", e);
                        }
                    }
                    return;
                }
            } else {
                LOGGER.info("devices is empty, close ctlChannel and centerControllerChannels.");
                if (ctlChannel != null && ctlChannel.isConnected()) {
                    ctlChannel.close();
                    ctlChannel = null;
                }
                List<Channel> toBeDeleted = new ArrayList<Channel>(centerControllerChannels);
                for (Channel ca : toBeDeleted) {
                    if (ca.isConnected()) {
                        ca.close().awaitUninterruptibly();
                    }
                }
            }
        }
    }
}
