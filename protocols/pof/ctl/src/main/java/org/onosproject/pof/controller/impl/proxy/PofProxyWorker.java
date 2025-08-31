package org.onosproject.pof.controller.impl.proxy;

import static org.onosproject.pof.controller.Dpid.uri;


import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.UnknownHostException;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;
import org.onlab.packet.IpAddress;
import org.onlab.util.ItemNotFoundException;
import org.onosproject.floodlightpof.protocol.OFEchoReply;
import org.onosproject.floodlightpof.protocol.OFEchoRequest;
import org.onosproject.floodlightpof.protocol.OFError;
import org.onosproject.floodlightpof.protocol.OFExperimenter;
import org.onosproject.floodlightpof.protocol.OFFeaturesReply;
import org.onosproject.floodlightpof.protocol.OFGetConfigReply;
import org.onosproject.floodlightpof.protocol.OFGetConfigRequest;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFPhysicalPort;
import org.onosproject.floodlightpof.protocol.OFPortStatus;
import org.onosproject.floodlightpof.protocol.OFSetConfig;
import org.onosproject.floodlightpof.protocol.OFSwitchConfig;
import org.onosproject.floodlightpof.protocol.OFType;
import org.onosproject.floodlightpof.protocol.factory.BasicFactory;
import org.onosproject.floodlightpof.protocol.factory.MessageParseException;
import org.onosproject.floodlightpof.protocol.factory.OFMessageFactory;
import org.onosproject.floodlightpof.protocol.statistics.OFDescriptionStatistics;
import org.onosproject.floodlightpof.protocol.table.OFFlowTableResource;
import org.onosproject.net.DeviceId;
import org.onosproject.net.driver.DefaultDriverData;
import org.onosproject.net.driver.DefaultDriverHandler;
import org.onosproject.net.driver.Driver;
import org.onosproject.net.driver.DriverService;
import org.onosproject.pof.controller.Dpid;
import org.onosproject.pof.controller.driver.PofAgent;
import org.onosproject.pof.controller.driver.PofSwitchDriver;
import org.onosproject.pof.controller.driver.SwitchStateException;
import org.onosproject.pof.controller.impl.RoleManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.zeromq.SocketType;
import org.zeromq.ZMQ;
import org.zeromq.ZMQ.Context;
import org.zeromq.ZMQ.Socket;

import org.zeromq.ZMQException;

import zmq.ZError;

import org.onosproject.pof.controller.driver.PofChannel;

/**
 * 
 * @author Administrator
 *
 */
public class PofProxyWorker implements Runnable {
	protected static final Logger log = LoggerFactory.getLogger(PofProxyWorker.class);

	enum STATE {
		INIT,
		STARTING,
		RUNNING,
		STOPPING,
		STOPPED
	}

	private OFMessageFactory factory = new BasicFactory();
	private static final int HEADER_SIZE = 48;
	private static final int TYPE_UP_STRREAM = 0;
	private static final int TYPE_DOWN_STRREAM = 1;
	private static final int TYPE_NORMAL_CLOSE = 2;
	private static final int TYPE_ERROR = 3;
	private static final int TYPE_FORCE_CLOSE = 4;
	
	private static final long KEEP_ALIVE = 20000;

	private PofAgent agent = null;
	private DriverService driverService = null;
	private Context context = null;
	private Socket upstream = null;
	private Socket downstream = null;

	private String recvQuene = null;
	private String sendQuene = null;
	private String topic = null;
	private int maxSegmentSize=4096;


	private ChannelBuffer recvBuffer=null; 
	private ChannelBuffer sendBuffer=null; 

	private Map<Integer, PofClient> map = new HashMap<Integer, PofClient>();
	private static final int MAX_QUEUE_SIZE=100000;
	private LinkedBlockingQueue<ChannelCommand> dispatchQueue = new LinkedBlockingQueue<ChannelCommand>(MAX_QUEUE_SIZE);
	
	
	//statistic
	public static AtomicLong smallestId = new AtomicLong(Long.MAX_VALUE);
	public static AtomicLong msgCount = new AtomicLong(0);
	public static AtomicLong sendZmqMsgCount = new AtomicLong(0);
	public static AtomicLong recvZmqMsgCount = new AtomicLong(0);
	
	public PofProxyWorker(Context context,String recvQuene,String sendQuene, String topic, int maxSegmentSize,PofAgent agent, DriverService driverService) {
		log.info("recvQuene is {}, sendQuene is {}, topic is {}", recvQuene, sendQuene, topic);
		this.context=context;
		this.recvQuene = recvQuene;
		this.sendQuene = sendQuene;
		this.topic = topic;		
		this.maxSegmentSize=maxSegmentSize;
		
		this.agent = agent;
		this.driverService = driverService;
		
		recvBuffer=ChannelBuffers.buffer(ByteOrder.BIG_ENDIAN, HEADER_SIZE+maxSegmentSize*2);
		sendBuffer= ChannelBuffers.buffer(ByteOrder.BIG_ENDIAN, HEADER_SIZE+maxSegmentSize*2);
	}

	public void send(PofClient client, OFMessage message) {
		//log.info("send {} to {}", message, client);
		sendBuffer.clear();
		
		sendBuffer.writeLong(client.getSignature());
		sendBuffer.writeByte(TYPE_DOWN_STRREAM);
		sendBuffer.writeByte(client.getIpVersion());
		sendBuffer.writeShort(0);
		sendBuffer.writeInt(client.getHash());
		sendBuffer.writeBytes(client.getIp());
		sendBuffer.writeShort(client.getPort());
		sendBuffer.writeShort(0);
		sendBuffer.writeInt(0);
		sendBuffer.writeLong(0);

		message.writeTo(sendBuffer);

		int msgLen = sendBuffer.readableBytes();
		sendBuffer.setShort(10, msgLen);

		//System.out.println("Send["+topic+"]:");
		//print(sendBuffer.array(), 0, msgLen);
		
		try{
			downstream.send(sendBuffer.array(), 0, msgLen, 0);
		}catch(Exception e){
			log.error(e.getMessage(),e);
		}
	}

	public void disconnect(PofClient client) {
		log.info("disconnect client={} recvQuene={} topic={}", client, recvQuene, topic);
		
		
		sendBuffer.clear();

		sendBuffer.writeLong(client.getSignature());
		sendBuffer.writeByte(TYPE_FORCE_CLOSE);
		sendBuffer.writeByte(client.getIpVersion());
		sendBuffer.writeShort(48);
		sendBuffer.writeInt(client.getHash());
		sendBuffer.writeBytes(client.getIp());
		sendBuffer.writeShort(client.getPort());
		sendBuffer.writeShort(0);
		sendBuffer.writeInt(0);
		sendBuffer.writeLong(0);

		//System.out.println("Send["+topic+"]:");
		//print(sendBuffer.array(), 0, sendBuffer.readableBytes());

		try{
			downstream.send(sendBuffer.array(), 0, sendBuffer.readableBytes(), 0);
		}catch(Exception e){
			log.error(e.getMessage(),e);
		}

		
		//remove client
		if (client.getSw() != null) {
			client.getSw().removeConnectedSwitch();
        }
		map.remove(client.getHash());
	}
	
	public void errorState(PofClient client, OFMessage m) {
		log.error("recv {} {}", m, client);
		disconnect(client);
	}

	private STATE state=STATE.INIT;

	public void shutdown() {
		state=STATE.STOPPING;

		while(!state.equals(STATE.STOPPED)){
			try{
				Thread.sleep(100);
			}catch(Exception e){

			}
			log.info("waiting for stop");
		}
		
		smallestId.set(Long.MAX_VALUE);
	}
	
	
	private long lastKeepAlive=0;
	
	private long lastSendZmqMsgCount=0;
	private long lastRecvZmqMsgCount=0;
	private long lastMsgCount=0;
	
	public void run() {
		state=STATE.STARTING;

		long threadId=Thread.currentThread().getId();
		if(threadId<smallestId.get()) {
			smallestId.set(threadId);
		}

		try{
			upstream = context.socket(SocketType.SUB);
			upstream.connect(recvQuene);
			upstream.subscribe(topic.getBytes());
			log.info("connect to {} and subscribe {}", recvQuene, topic);
	
			downstream = context.socket(SocketType.PUSH);
			downstream.connect(sendQuene);
			log.info("connect to {}", sendQuene);

			state=STATE.RUNNING;
		}catch(Exception e){
			log.error(e.getMessage(), e);	
		}


		while (state.equals(STATE.RUNNING)) {
			try {
				long current=System.currentTimeMillis();
				
				//keepalive
				List<PofClient> timeoutList=new ArrayList<PofClient>();
				if(Math.abs(current-lastKeepAlive)>KEEP_ALIVE/2) {
					if(threadId==smallestId.get()) {
						long currentMsgCount=msgCount.get();
						if(currentMsgCount-lastMsgCount>0) {
							log.info("msg rate = {} k/s",(currentMsgCount-lastMsgCount)/(current-lastKeepAlive));
						}	
						lastMsgCount=currentMsgCount;
						
						long currentRecvZmqMsgCount=recvZmqMsgCount.get();
						if(currentRecvZmqMsgCount-lastRecvZmqMsgCount>0) {
							log.info("recvZmqMsg rate = {} k/s",(currentRecvZmqMsgCount-lastRecvZmqMsgCount)/(current-lastKeepAlive));	
						}						
						lastRecvZmqMsgCount=currentRecvZmqMsgCount;
						
						long currentSendZmqMsgCount=sendZmqMsgCount.get();
						if(currentSendZmqMsgCount-lastSendZmqMsgCount>0) {
							log.info("sendZmqMsg rate = {} k/s",(currentSendZmqMsgCount-lastSendZmqMsgCount)/(current-lastKeepAlive));	
						}
						lastSendZmqMsgCount=currentSendZmqMsgCount;
					}
					if(map.size()>0) {
						log.info("thread = {} load = {}",Thread.currentThread().getId(),map.size());
					}
					
					for(PofClient client:map.values()) {
						if(Math.abs(current-client.getLastEchoReponse())>2*KEEP_ALIVE) {
							//timeout
							timeoutList.add(client);							
							
						}else if(Math.abs(current-client.getLastEchoRequest())>KEEP_ALIVE) {
							if(client.getState()==PofClient.STATE_ACTIVE) {								
								sendEchoRequestMessage(client);
								client.setLastEchoRequest(current);							
							}							
						}
					}
					lastKeepAlive=current;
				}
				
				//disconnect timeout client
				for(PofClient client:timeoutList) {
					log.error("timeout dpid = {} ip = {} port = {}",client.getDpid(),client.getIpString(),client.getPort());
					disconnect(client);
				}
				
				
				
				//dispatch pending channel command
				//merge save client msgs
				PofClient lastPofClient=null;
				int batchLength=0;
				do {
					ChannelCommand c=dispatchQueue.poll();
					if(c==null) {
						break;
					}
					
					if(c instanceof ChannelClose) {
						disconnect(c.getClient());
					}else {
						ChannelWrite w=(ChannelWrite)c;
						for(OFMessage message:w.getMsgs()) {
							if(!w.getClient().equals(lastPofClient)) {
								
								if(batchLength>0) {
									
									int msgLen = sendBuffer.readableBytes();
									sendBuffer.setShort(10, msgLen);
									//System.out.println("Send["+topic+"]:");
									//print(sendBuffer.array(), 0, msgLen);
									
									//statistic
									sendZmqMsgCount.incrementAndGet();
									
									downstream.send(sendBuffer.array(), 0, msgLen, 0);									
								}
								
								
								lastPofClient=w.getClient();
								
								sendBuffer.clear();
								sendBuffer.writeLong(lastPofClient.getSignature());
								sendBuffer.writeByte(TYPE_DOWN_STRREAM);
								sendBuffer.writeByte(lastPofClient.getIpVersion());
								sendBuffer.writeShort(0);
								sendBuffer.writeInt(lastPofClient.getHash());
								sendBuffer.writeBytes(lastPofClient.getIp());
								sendBuffer.writeShort(lastPofClient.getPort());
								sendBuffer.writeShort(0);
								sendBuffer.writeInt(0);
								sendBuffer.writeLong(0);	
								batchLength=0;
							}
							
							
							if(batchLength>maxSegmentSize) {
								
								int msgLen = sendBuffer.readableBytes();
								sendBuffer.setShort(10, msgLen);
								//System.out.println("Send["+topic+"]:");
								//print(sendBuffer.array(), 0, msgLen);
								
								//statistic
								sendZmqMsgCount.incrementAndGet();

								downstream.send(sendBuffer.array(), 0, msgLen, 0);
								
								sendBuffer.clear();

								sendBuffer.writeLong(lastPofClient.getSignature());
								sendBuffer.writeByte(TYPE_DOWN_STRREAM);
								sendBuffer.writeByte(lastPofClient.getIpVersion());
								sendBuffer.writeShort(0);
								sendBuffer.writeInt(lastPofClient.getHash());
								sendBuffer.writeBytes(lastPofClient.getIp());
								sendBuffer.writeShort(lastPofClient.getPort());
								sendBuffer.writeShort(0);
								sendBuffer.writeInt(0);
								sendBuffer.writeLong(0);
								batchLength=0;		
							}
							
							int writerStart=sendBuffer.writerIndex();
							message.writeTo(sendBuffer);							
							batchLength+=sendBuffer.writerIndex()-writerStart;							
						}
					}
				}while(true);
				
				if(batchLength>0) {
					
					int msgLen = sendBuffer.readableBytes();
					sendBuffer.setShort(10, msgLen);
					//System.out.println("Send["+topic+"]:");
					//print(sendBuffer.array(), 0, msgLen);
					
					//statistic
					sendZmqMsgCount.incrementAndGet();

					downstream.send(sendBuffer.array(), 0, msgLen, 0);
				}
				
				
				byte[] recvBytes = upstream.recv(org.zeromq.ZMQ.DONTWAIT);
				if (recvBytes == null) {
					try {
						Thread.sleep(1);
					}catch(Exception e) {						
					}
					
					continue;
				}
				
				//System.out.println("Recv["+topic+"]:");
				//print(recvBytes,0,recvBytes.length);
				
				if (recvBytes.length < HEADER_SIZE) {
					log.error("msg.length {}", recvBytes.length);
					continue;
				}

				recvBuffer.clear();
				recvBuffer.writeBytes(recvBytes);

				long signature = recvBuffer.readLong();
				byte type = recvBuffer.readByte();
				byte ipVersion = recvBuffer.readByte();
				int msgLen = recvBuffer.readUnsignedShort();
				int hash = recvBuffer.readInt();
				byte[] ip = new byte[16];
				recvBuffer.readBytes(ip);
				int port = recvBuffer.readUnsignedShort();
				int reserved0 = recvBuffer.readUnsignedShort();
				int reserved1 = recvBuffer.readInt();
				long msgId = recvBuffer.readLong();

				if (msgLen != recvBytes.length) {
					log.error("msgLen {} != msg.length {}", msgLen, recvBytes.length);
					continue;
				}
								
				//System.out.println("signature:"+signature);
				//System.out.println("type:"+type);
				//System.out.println("ipVersion:"+ipVersion);
				//System.out.println("msgLen:"+msgLen);
				//System.out.println("hash:"+hash);
				//System.out.println("port:"+port);
				//System.out.println("msgId:"+msgId);
				
				//System.out.println("recvBytes.length:"+recvBytes.length);
				//System.out.println("readerIndex:"+recvBuffer.readerIndex());				
				//System.out.println("writerIndex:"+recvBuffer.writerIndex());


				if (TYPE_UP_STRREAM == type) {
					//statistic
					recvZmqMsgCount.incrementAndGet();

					try {
						
						List<OFMessage> messages = factory.parseOFMessage(recvBuffer);
						if (messages != null) {
							
							//statistic
							msgCount.getAndAdd(messages.size());
							
							for (OFMessage message : messages) {
								PofClient client = map.get(hash);
								if (client == null) {									
									client = new PofClient(signature, ipVersion, ip, port, hash);
									map.put(hash, client);
									
									log.info("add PofClient hash = {} port= {} size = {}",hash,port,map.size());
								}
								
								//log.info("recv {} client={} recvQuene={} topic={}", message,client,recvQuene, topic);
								try {
									client.setLastEchoReponse(current);
									
									handleMessage(client, message);
								} catch (Exception e) {
									log.error(e.getMessage(), e);
									// close connection
									disconnect(client);	
								}
								//log.info("after handleMessage {} client={}", message,client);
							}
						}
					} catch (MessageParseException messageParseException) {
						log.error(messageParseException.getMessage(), messageParseException);
						// close connection
						PofClient client = map.get(hash);
						if(client!=null) {
							disconnect(client);	
						}
					}
				} else {
					// close connection
					PofClient client = map.get(hash);					
					if(client!=null) {
						log.info("connection closed dpid = {} ip = {} port = {}",client.getDpid(),client.getIpString(),client.getPort());
						disconnect(client);	
					}else {
						log.debug("client not found hash = {} port  = {}",hash,port);
					}
				}

			} catch (ZMQException zmqException) {
				if(zmqException.getErrorCode()==ZError.EINTR){
					log.debug("ZError.EINTR");
				}else{
					log.error(zmqException.getMessage(), zmqException);	
				}				
				continue;
			} catch (Exception e) {
				log.error(e.getMessage(), e);
				break;
			}
		}

		//close all client
		{
			List<PofClient> forceDisconnectList=new ArrayList<PofClient>();
			forceDisconnectList.addAll(map.values());
			for(PofClient client:forceDisconnectList) {
				log.warn("force disconnect dpid = {} ip = {} port = {}",client.getDpid(),client.getIpString(),client.getPort());
				disconnect(client);
			}
		}
	
		
		try{
			upstream.close();
			downstream.close();
		}catch(Exception e){
			log.error(e.getMessage(), e);	
		}


		state=STATE.STOPPED;
		log.info("end of loop {} and subscribe {}", recvQuene, topic);

	}


	public void handleMessage(PofClient client, OFMessage m) throws IOException, SwitchStateException {
		if (client.getState() == PofClient.STATE_ACTIVE) {
			switch (m.getType()) {
			case ECHO_REPLY:
				//nothing to do
				return;
			case ROLE_REPLY: {
				client.getSw().handleRole(m);
				return;
			}
            case FEATURES_REPLY:{
            	client.getSw().setFeaturesReply((OFFeaturesReply)m);
            	client.getSw().handleMessage(m);
                return;
            }
			default:
				client.getSw().handleMessage(m);
				return;
			}			
		}else if (client.getState() == PofClient.STATE_WAIT_SWITCH_DRIVER_SUB_HANDSHAKE) {
			if (client.getSw().isDriverHandshakeComplete()) {
				moveToActive(client);
				// continue to process
			} else {
				if (m.getType() == OFType.ECHO_REQUEST) {
					processOFEchoRequest(client, (OFEchoRequest) m);
				} else if (m.getType() == OFType.ECHO_REPLY) {
					// nothing to do
				} else if (m.getType() == OFType.ROLE_REPLY) {
					client.getSw().handleRole(m);
				} else if (m.getType() == OFType.ERROR) {
					if (!client.getSw().handleRoleError((OFError) m)) {
						client.getSw().processDriverHandshakeMessage(m);
						if (client.getSw().isDriverHandshakeComplete()) {
							moveToActive(client);
						}
					}
				} else {
					if (m.getType() == OFType.EXPERIMENTER
							&& ((OFExperimenter) m).getExperimenter() == RoleManager.NICIRA_EXPERIMENTER) {
						client.getSw().handleNiciraRole(m);
					} else {
						client.getSw().processDriverHandshakeMessage(m);
						if (client.getSw().isDriverHandshakeComplete()) {
							moveToActive(client);
						}
					}
				}
				return;
			}
		}

		

		switch (m.getType()) {
		case HELLO: {
			if (client.getState() != PofClient.STATE_INIT) {
				errorState(client, m);
				return;
			}
			client.setRemoteXid(m.getXid());
			sendHandshakeHelloMessage(client);
			sendHandshakeFeaturesRequestMessage(client);
			client.setState(PofClient.STATE_WAIT_FEATURES_REPLY);
		}
			break;
		case FEATURES_REPLY: {
			if (client.getState() != PofClient.STATE_WAIT_FEATURES_REPLY) {
				errorState(client, m);
				return;
			}
			OFFeaturesReply msg = (OFFeaturesReply) m;
			client.setDpid(msg.getDeviceId());
			log.debug("received features reply for switch at {} with dpid {}", getSwitchInfoString(client),
					client.getDpid());
			client.setPortNum(msg.getPortNum());
			client.setFeaturesReply(msg); // temp store
			sendHandshakeSetConfig(client);
			client.setState(PofClient.STATE_WAIT_CONFIG_REPLY);
		}
			break;
		case GET_CONFIG_REPLY: {
			if (client.getState() != PofClient.STATE_WAIT_CONFIG_REPLY) {
				errorState(client, m);
				return;
			}

			OFGetConfigReply msg = (OFGetConfigReply) m;
			if (msg.getMissSendLength() == 0xffff) {
				log.trace("config reply from switch {} confirms " + "miss length set to 0xffff",
						getSwitchInfoString(client));
			} else {
				// FIXME: we can't really deal with switches that don't send
				// full packets. Shouldn't we drop the connection here?
				log.warn("config reply from switch {} has" + "miss length set to {}", getSwitchInfoString(client),
						msg.getMissSendLength());
			}
			client.setState(PofClient.STATE_WAIT_RESOURCE_REPORT);
		}
			break;
		case RESOURCE_REPORT: {
			if (client.getState() != PofClient.STATE_WAIT_RESOURCE_REPORT) {
				errorState(client, m);
				return;
			}

		
			OFDescriptionStatistics drep = new OFDescriptionStatistics();
            drep.setManufacturerDescription(client.getFeaturesReply().getExperimenterName());
            drep.setHardwareDescription(client.getFeaturesReply().getDeviceForwardEngineName());
            drep.setSoftwareDescription(client.getFeaturesReply().getDeviceLookupEngineName());
            

			client.setSw(getOFSwitchInstance(client.getDpid(), drep));
			client.getSw().setFeaturesReply(client.getFeaturesReply());
			client.getSw().setConnected(true);
			client.getSw().setChannel(new ProxyPofChannel(client));
			// Edited by hdy
			/**
			 * Here, we save OFFlowTableResource into a list, because we need to
			 * process portstatus before it.
			 */
			client.getPendingResourceReportMsg().add((OFFlowTableResource) m);
			log.debug("switch {} bound to class {}, description {}", client.getSw(), client.getSw().getClass(), drep);
			client.setState(PofClient.STATE_WAIT_PORT_STATUS);
		}
			break;
		case PORT_STATUS: {
			if (client.getState() != PofClient.STATE_WAIT_PORT_STATUS) {
				errorState(client, m);
				return;
			}

			OFPortStatus msg = (OFPortStatus) m;
			OFPhysicalPort port = msg.getDesc();
			int portNumber = port.getPortId();
			client.getPendingPortStatusMsg().add(msg);
			if (msg.getReason() == (byte) OFPortStatus.OFPortReason.OFPPR_MODIFY.ordinal()) {
				client.getSw().setPort(port);
				log.debug("port #{} modified for {}", portNumber, client.getSw());
			} else if (msg.getReason() == (byte) OFPortStatus.OFPortReason.OFPPR_ADD.ordinal()) {
				client.getSw().setPort(port);
				log.debug("port #{} added for {}", portNumber, client.getSw());
			} else if (msg.getReason() == (byte) OFPortStatus.OFPortReason.OFPPR_DELETE.ordinal()) {
				log.debug("port #{} deleted for {}", portNumber, client.getSw());
			}
			if (client.getPortNum() == client.getPendingPortStatusMsg().size()) {
				// Nothing to processs
				client.getSw().startDriverHandshake();

				if (client.getSw().isDriverHandshakeComplete()) {

					if (!client.getSw().connectSwitch()) {
						disconnectDuplicate(client);
					}
					// this method will initialize some maps in table stores.
					handlePendingResourceReportMessage(client);
					handlePendingPortStatusMessages(client);
					client.setState(PofClient.STATE_ACTIVE);
					client.getSw().handleConnectionUp();
				} else {
					client.setState(PofClient.STATE_WAIT_SWITCH_DRIVER_SUB_HANDSHAKE);
				}
			}
		}
			break;
		default:
			break;
		}
	}

	/**
	 * Send hello message to the switch.
	 * 
	 * @throws IOException
	 */
	private void sendHandshakeHelloMessage(PofClient client) throws IOException {
		OFMessage m=factory.getOFMessage(OFType.HELLO);
		m.setXid(client.getRemoteXid());
		send(client, m);
	}

	/**
	 * Send featuresRequest msg to the switch using the handshake transactions
	 * ids.
	 * 
	 * @throws IOException
	 */
	private void sendHandshakeFeaturesRequestMessage(PofClient client) throws IOException {
		OFMessage m=factory.getOFMessage(OFType.FEATURES_REQUEST);		
		m.setXid(client.nextHandshakeXid());
		send(client, m);
	}
	
	private void sendEchoRequestMessage(PofClient client) throws IOException {
		OFMessage m=factory.getOFMessage(OFType.ECHO_REQUEST);
		if(client.getSw()!=null) {
			m.setXid(client.getSw().getNextTransactionId());
		}else {
			m.setXid(client.nextHandshakeXid());
		}
		
		send(client, m);
	}

	/**
	 * Send the configuration requests to tell the switch we want full packets.
	 * 
	 * @throws IOException
	 */
	private void sendHandshakeSetConfig(PofClient client) throws IOException {
		// set configuration
		OFSetConfig config = (OFSetConfig) factory.getOFMessage(OFType.SET_CONFIG);
		config.setMissSendLength((short) 0xffff);
		config.setLength(OFSwitchConfig.minimumLength);
		config.setXid(client.nextHandshakeXid());
		send(client, config);

		OFGetConfigRequest getConfigRequest = (OFGetConfigRequest) factory.getOFMessage(OFType.GET_CONFIG_REQUEST);
		getConfigRequest.setXid(client.nextHandshakeXid());
		send(client, getConfigRequest);
	}
	
	

	/**
	 * log an error message for a duplicate dpid and disconnect this channel.
	 * 
	 * @param h
	 *            the IO channel for this switch.
	 */
	protected void disconnectDuplicate(PofClient client) {
		log.error("duplicated dpid or incompleted cleanup - " + "disconnecting channel {}",
				getSwitchInfoString(client));
		disconnect(client);
	}

	protected void handlePendingResourceReportMessage(PofClient client) {
		if (client.getPendingResourceReportMsg().isEmpty()) {
			return;
		} else {
			for (OFFlowTableResource tableResource : client.getPendingResourceReportMsg()) {
				client.getSw().setOFTableResource(tableResource);
				client.getSw().handleMessage(tableResource);
			}
		}
	}

	/**
	 * Handles all pending port status messages before a switch is declared
	 * activated in MASTER or EQUAL role. Note that since this handling precedes
	 * the activation (and therefore notification to IOFSwitchListerners) the
	 * changes to ports will already be visible once the switch is activated. As
	 * a result, no notifications are sent out for these pending portStatus
	 * messages.
	 *
	 * @param h
	 *            the channel handler that received the message
	 */
	protected void handlePendingPortStatusMessages(PofClient client) {
		try {
			handlePendingPortStatusMessages(client, 0);
		} catch (SwitchStateException e) {
			log.error(e.getMessage());
		}
	}

	private void handlePendingPortStatusMessages(PofClient client, int index) throws SwitchStateException {
		if (client.getSw() == null) {
			String msg = "state machine error: switch is null. Should never " + "happen";
			throw new SwitchStateException(msg);
		}
		log.info("processing {} pending port status messages for {}", client.getPendingPortStatusMsg().size(),
				client.getSw().getStringId());

		ArrayList<OFPortStatus> temp = new ArrayList<OFPortStatus>();
		for (OFPortStatus ps : client.getPendingPortStatusMsg()) {
			temp.add(ps);
			handlePortStatusMessage(client, ps, false);
		}
		// expensive but ok - we don't expect too many port-status messages
		// note that we cannot use clear(), because of the reasons below
		client.getPendingPortStatusMsg().removeAll(temp);
		temp.clear();
		// the iterator above takes a snapshot of the list - so while we were
		// dealing with the pending port-status messages, we could have received
		// newer ones. Handle them recursively, but break the recursion after
		// five steps to avoid an attack.
		if (!client.getPendingPortStatusMsg().isEmpty() && ++index < 5) {
			handlePendingPortStatusMessages(client, index);
		}
	}

	/**
	 * Handle a port status message.
	 *
	 * Handle a port status message by updating the port maps in the IOFSwitch
	 * instance and notifying Controller about the change so it can dispatch a
	 * switch update.
	 *
	 * @param h
	 *            The OFChannelHhandler that received the message
	 * @param m
	 *            The PortStatus message we received
	 * @param doNotify
	 *            if true switch port changed events will be dispatched
	 * @throws SwitchStateException
	 *             if the switch is not bound to the channel
	 *
	 */
	protected void handlePortStatusMessage(PofClient client, OFPortStatus m, boolean doNotify)
			throws SwitchStateException {
		if (client.getSw() == null) {
			String msg = getSwitchStateMessage(client, m,
					"state machine error: switch is null. Should never " + "happen");
			throw new SwitchStateException(msg);
		}

		client.getSw().handleMessage(m);
	}

	void processOFEchoRequest(PofClient client, OFEchoRequest m) throws IOException {
		/*
		 * wenjian if (h.ofVersion == null) { log.error(
		 * "No OF version set for {}. Not sending Echo REPLY",
		 * h.channel.getRemoteAddress()); return; }
		 * 
		 * OFFactory factory = (h.ofVersion == OFVersion.OF_13) ?
		 * h.controller.getOFMessageFactory13() :
		 * h.controller.getOFMessageFactory10(); OFEchoReply reply = factory
		 * .buildEchoReply() .setXid(m.getXid()) .setData(m.getData()) .build();
		 * h.channel.write(Collections.singletonList(reply)); wenjian
		 */
		OFEchoReply reply = (OFEchoReply) factory.getOFMessage(OFType.ECHO_REPLY);
		reply.setXid(m.getXid());
		send(client, reply);
	}

	private void moveToActive(PofClient client) {
		boolean success = client.getSw().connectSwitch();
		handlePendingPortStatusMessages(client);
		client.setState(PofClient.STATE_ACTIVE);
		if (!success) {
			disconnectDuplicate(client);
		}
	}

	/**
	 * Return a string describing this switch based on the already available
	 * information (DPID and/or remote socket).
	 * 
	 * @return display string
	 */
	private String getSwitchInfoString(PofClient client) {
		if (client.getSw() != null) {
			return client.getSw().toString();
		}
		return String.format("[%s DPID[%d]]", client.getChannelId(), client.getDpid());
	}

	/**
	 * Get a string specifying the switch connection, state, and message
	 * received. To be used as message for SwitchStateException or log messages
	 * 
	 * @param h
	 *            The channel handler (to get switch information_
	 * @param m
	 *            The OFMessage that has just been received
	 * @param details
	 *            A string giving more details about the exact nature of the
	 *            problem.
	 * @return display string
	 */
	// needs to be protected because enum members are actually subclasses
	protected String getSwitchStateMessage(PofClient client, OFMessage m, String details) {
		return String.format("switch: [%s], State: [%s], received: [%s]" + ", details: %s", getSwitchInfoString(client),
				this.toString(), m.getType().toString(), details);
	}

	protected PofSwitchDriver getOFSwitchInstance(long dpid, OFDescriptionStatistics desc) {
		Dpid dpidObj = new Dpid(dpid);

		Driver driver;
		try {
			driver = driverService.getDriver(DeviceId.deviceId(uri(dpidObj)));
		} catch (ItemNotFoundException e) {
			driver = driverService.getDriver(desc.getManufacturerDescription(), desc.getHardwareDescription(),
					desc.getSoftwareDescription());
		}

		if (driver != null && driver.hasBehaviour(PofSwitchDriver.class)) {
			Dpid did = new Dpid(dpid);
			DefaultDriverHandler handler = new DefaultDriverHandler(
					new DefaultDriverData(driver, DeviceId.deviceId(uri(did))));
			PofSwitchDriver pofSwitchDriver = driver.createBehaviour(handler, PofSwitchDriver.class);
			pofSwitchDriver.init(did, desc);
			pofSwitchDriver.setAgent(agent);
			pofSwitchDriver.setRoleHandler(new RoleManager(pofSwitchDriver));
			log.info("handshaker found for device {}: {}", dpid, pofSwitchDriver);
			return pofSwitchDriver;
		}
		log.error("no pof driver for {} : {}", dpid, desc);
		return null;

	}
	
	class ProxyPofChannel implements PofChannel{
		private PofClient client=null;
		ProxyPofChannel(PofClient client){
			this.client=client;
		}
		
	    @Override
		public String channelId(){
	    	if(client==null){	    		
	    		return null;
	    	}
	    	return client.getChannelId();
		}
	    
	    @Override
		public void write(List<OFMessage> msgs){
	    	if(client==null){
	    		log.error("client==null");
	    		return;
	    	}
	    	
			try {
				dispatchQueue.put(new ChannelWrite(client, msgs));
			} catch (Exception e) {
				log.error(e.toString(), e);
			}

	    }
	    
	    @Override
		public void close(){
	    	if(client==null){
	    		log.error("client==null");
	    		return;
	    	}
	    	
			try {
				dispatchQueue.put(new ChannelClose(client));
			} catch (Exception e) {
				log.error(e.toString(), e);
			}

		}
	    
	    @Override
		public boolean isConnected(){
	    	if(client!=null){
	    		return true;
	    	}
	    	return false;
		}
	    
	    @Override
		public String getRemoteAddress(){
	    	if(client==null){
	    		return null;
	    	}
	    	return client.getIpString();			    
		}

		@Override
		public boolean isOpen() {
			return false;
		}
	}
	
	public static void print(byte[] data,int start,int length) {
		int n = 0;
		for (int i=start;i<length;i++) {
			byte b=data[i];
			if (n % 16 == 0)
				System.out.print(String.format("%05X: ", n));
			System.out.print(String.format("%02X ", b));
			n++;
			if (n % 16 == 0)
				System.out.print("\n");
		}

		System.out.print("\n");
	}
}

