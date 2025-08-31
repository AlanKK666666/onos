package nnnmc.seanet.controller.pofperf;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.Channel;
import org.jboss.netty.channel.ChannelFuture;
import org.onosproject.floodlightpof.protocol.OFControllerRole;
import org.onosproject.floodlightpof.protocol.OFEchoReply;
import org.onosproject.floodlightpof.protocol.OFEchoRequest;
import org.onosproject.floodlightpof.protocol.OFFeaturesReply;
import org.onosproject.floodlightpof.protocol.OFFeaturesRequest;
import org.onosproject.floodlightpof.protocol.OFFlowAdded;
import org.onosproject.floodlightpof.protocol.OFFlowFailed;
import org.onosproject.floodlightpof.protocol.OFFlowMod;
import org.onosproject.floodlightpof.protocol.OFFlowModBody;
import org.onosproject.floodlightpof.protocol.OFFlowRemoved;
import org.onosproject.floodlightpof.protocol.OFGetConfigReply;
import org.onosproject.floodlightpof.protocol.OFGetConfigRequest;
import org.onosproject.floodlightpof.protocol.OFHello;
import org.onosproject.floodlightpof.protocol.OFInstructionBlockMod;
import org.onosproject.floodlightpof.protocol.OFInstructionBlockModBody;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFMultipartRequest;
import org.onosproject.floodlightpof.protocol.OFPacketOut;
import org.onosproject.floodlightpof.protocol.OFPhysicalPort;
import org.onosproject.floodlightpof.protocol.OFPortStatus;
import org.onosproject.floodlightpof.protocol.OFRoleReply;
import org.onosproject.floodlightpof.protocol.OFRoleRequest;
import org.onosproject.floodlightpof.protocol.OFSetConfig;
import org.onosproject.floodlightpof.protocol.table.OFFlowTableResource;
import org.onosproject.floodlightpof.protocol.table.OFTableMod;
import org.onosproject.floodlightpof.protocol.table.OFTableModBody;
import org.onosproject.floodlightpof.protocol.table.OFTableResource;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.net.flow.FlowRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PofChannel {
	private final Logger log = LoggerFactory.getLogger(getClass());

	private PofSwitch sw;
	private String controllerIp;
	private int controllerPort;
	private volatile Channel channel;
	private volatile int state = PofSwitchState.INIT;
	private volatile OFControllerRole role = OFControllerRole.ROLE_EQUAL;
	private ClientBootstrap bootstrap;
	private AtomicBoolean reconnect = new AtomicBoolean(false);

	public PofChannel(PofSwitch sw, String controllerIp, int controllerPort, boolean reconnect,ClientBootstrap bootstrap) {
		this.sw = sw;
		this.controllerIp = controllerIp;
		this.controllerPort = controllerPort;
		this.reconnect.set(reconnect);
		this.bootstrap = bootstrap;
	}

	public boolean isReconnect() {
		return reconnect.get();
	}

	public void setReconnect(boolean reconnect) {
		this.reconnect.set(reconnect);
	}

	public void notifyDisconnected() {
		log.info("notifyDisconnected.");
		state = PofSwitchState.INIT;
		if(reconnect.get()) {
			log.info("reconnect.");
			open();
		}
	}

	public void notifyExceptionCaught(Throwable e) {
		log.error("e = {}", e.getMessage());
		state = PofSwitchState.INIT;
		if(reconnect.get()) {
			log.info("reconnect.");
			open();
		}
	}
	
	public void open() {
		close();
		
		try {
			bootstrap.setOption("tcpNoDelay", true);
			bootstrap.setOption("reuseAddress", true);
			bootstrap.setOption("connectTimeoutMillis", 5000);

			ChannelFuture future = bootstrap.connect(new InetSocketAddress(controllerIp, controllerPort));//.sync();
			// 使用listener 避免死锁问题
			CountDownLatch channelConnected = new CountDownLatch(1);
			future.addListener(futureCallBack -> {
				if (futureCallBack.isCancelled()) {
					// TODO
					log.error("channel cancelled when connect.");
				} else if (!futureCallBack.isSuccess()) {
					// TODO
					log.error("channel connect not success.");
				} else {
					channel = futureCallBack.getChannel();
					channel.setAttachment(this);

					notifyConnected();
				}
				channelConnected.countDown();
			});
			channelConnected.await();

			// System.out.print("--------------open controllerIp="+controllerIp+"\n\n");
		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
	}

	public void close() {
		try {
			if (channel == null || !channel.isOpen()) {
				return;
			}
			synchronized (this) {
				if (channel == null || !channel.isOpen()) {
					return;
				}
				channel.disconnect();
				ChannelFuture closeFuture = channel.getCloseFuture();//.awaitUninterruptibly();
				if (closeFuture == null) {
					channel = null;
					return;
				}
				CountDownLatch channelConnected = new CountDownLatch(1);
				closeFuture.addListener((futureCallBack) -> {
					if (futureCallBack.isSuccess()) {
						channel = null;
					}
					channelConnected.countDown();
				});
				channelConnected.await();
			}
		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
	}

	public void notifyConnected() {
		log.debug("notifyConnected.");
		System.out.println("notifyConnected");
		List<OFMessage> msglist = new ArrayList<OFMessage>();
		OFHello hello = new OFHello();
		msglist.add(hello);
		channel.write(msglist);
		state = PofSwitchState.WAIT_HELLO_REPLY;
	}

	protected void featuresReply(OFMessage msg) {
		List<OFMessage> msglist = new ArrayList<OFMessage>();
		OFFeaturesReply featuresReply = new OFFeaturesReply();
		featuresReply.setDeviceId(this.sw.getId());// uint32_t dev_id;
		featuresReply.setSlotid((short) 0);// uint16_t slotID;
		featuresReply.setPortNum((short) this.sw.portList.size());// uint16_t port_num;
		featuresReply.setTableNum((short) 0x40);// uint16_t table_num;
		// uint8_t pad[2];
		featuresReply.setCapabilities(0x0f);// uint32_t capabilities;
		featuresReply.setExperimenterName("SeaNet");// char vendor_id[POF_NAME_MAX_LENGTH];
		featuresReply.setDeviceForwardEngineName("POF Switch");// char dev_fw_id[POF_NAME_MAX_LENGTH]; /*device
																		// forward engine ID*/
		featuresReply.setDeviceLookupEngineName("2.3.0");// char dev_lkup_id[POF_NAME_MAX_LENGTH]; /*device
																	// lookup engine ID*/

		msglist.add(featuresReply);
		if (channel == null || !channel.isWritable()) {
			return;
		}
		channel.write(msglist);
	}

	public void messageReceived(List<OFMessage> msglist) {
		for (int i = 0; i < msglist.size(); i++) {
			messageReceived(msglist.get(i));
		}
	}

	public void messageReceived(OFMessage msg) {	

		if (msg instanceof OFEchoRequest) {
			List<OFMessage> msglist = new ArrayList<>();
			OFEchoReply echoReply = new OFEchoReply();
			msglist.add(echoReply);
			if (channel != null && channel.isWritable()) {
				channel.write(msglist);
			}
			return;
		} else if (msg instanceof OFRoleRequest) {
			// System.out.println(msg+" ["+controllerIp+"->"+sw.getId()+"]");

			OFRoleRequest roleRequest = (OFRoleRequest) msg;

			List<OFMessage> msglist = new ArrayList<>();
			OFRoleReply roleReply = new OFRoleReply();
			// OFControllerRole.ROLE_MASTER
			// roleRequest.getOfControllerRole()
			roleReply.setXid(roleRequest.getXid());
			roleReply.setOfControllerRole(roleRequest.getOfControllerRole());

			setRole(roleRequest.getOfControllerRole());

			msglist.add(roleReply);
			if (channel != null && channel.isWritable()) {
				log.info("device:{} {} {}", this.sw.getId(), controllerIp, role);
				channel.write(msglist);
			}
			if (Objects.equals(role, OFControllerRole.ROLE_MASTER)) {
				sw.setLitterNodeIp();
				channel.write(getPortStatusMsgList());
			}
			return;
		}

		switch (state) {
		case PofSwitchState.WAIT_HELLO_REPLY:
			if (msg instanceof OFHello) {
				state = PofSwitchState.WAIT_FEATURES_REQUEST;
			} else {
				state = PofSwitchState.ERROR;
			}
			break;
		case PofSwitchState.WAIT_FEATURES_REQUEST:
			if (msg instanceof OFFeaturesRequest) {

				featuresReply(msg);

				state = PofSwitchState.WAIT_SET_CONFIG;
			} else {
				state = PofSwitchState.ERROR;
			}
			break;

		case PofSwitchState.WAIT_SET_CONFIG:
			if (msg instanceof OFSetConfig) {
				state = PofSwitchState.WAIT_GET_CONFIG_REQUEST;
			} else {
				state = PofSwitchState.ERROR;
			}
			break;

		case PofSwitchState.WAIT_GET_CONFIG_REQUEST:
			if (msg instanceof OFGetConfigRequest) {
				List<OFMessage> msglist = new ArrayList<OFMessage>();
				OFGetConfigReply getConfigReply = new OFGetConfigReply();
				getConfigReply.setDeviceId(this.sw.getId());// uint32_t dev_id;
				getConfigReply.setFlags((short) 0);// uint16_t flags;
				getConfigReply.setMissSendLength((short) 0xffff);// uint16_t miss_send_len;

				msglist.add(getConfigReply);

				// RESOURCE_REPORT
				OFFlowTableResource resourceReport = new OFFlowTableResource();
				resourceReport.setResourceType(OFFlowTableResource.OFResourceReportType.OFRRT_FLOW_TABLE);
				resourceReport.setSlotid((short) 0x01);
				resourceReport.setCounterNum(0x03070140);
				resourceReport.setMeterNum(0x1770);
				resourceReport.setGroupNum(0x00);

				Map<OFTableType, OFTableResource> tableResourcesMap = new HashMap<>();

				OFTableType tableTypeMMTable = OFTableType.OF_MM_TABLE;
				OFTableResource tableResourceMMTable = new OFTableResource();
				tableResourceMMTable.setDeviceId(this.sw.getId()); // uint32_t device_id
				tableResourceMMTable.setTableType(tableTypeMMTable); // uint8_t type; /*table type: MM or EM or LPM */
				tableResourceMMTable.setTableNum((byte) 16); // uint8_t tbl_num; /*table number*/
				tableResourceMMTable.setKeyLength((short) 0x0200); // uint16_t key_len; /*key length*/
				tableResourceMMTable.setTotalSize((int) 0x0400); // uint32_t total_size; /*the total number of EM
																	// entry*/
				tableResourcesMap.put(tableTypeMMTable, tableResourceMMTable);

				OFTableType tableTypeLPMTable = OFTableType.OF_LPM_TABLE;
				OFTableResource tableResourceLPMTable = new OFTableResource();
				tableResourceLPMTable.setDeviceId(this.sw.getId());
				tableResourceLPMTable.setTableType(tableTypeLPMTable);
				tableResourceLPMTable.setTableNum((byte) 16);
				tableResourceLPMTable.setKeyLength((short) 0x0200);
				tableResourceLPMTable.setTotalSize((int) 0x0400);
				tableResourcesMap.put(tableTypeLPMTable, tableResourceLPMTable);

				OFTableType tableTypeEMTable = OFTableType.OF_EM_TABLE;
				OFTableResource tableResourceEMTable = new OFTableResource();
				tableResourceEMTable.setDeviceId(this.sw.getId());
				tableResourceEMTable.setTableType(tableTypeEMTable);
				tableResourceEMTable.setTableNum((byte) 16);
				tableResourceEMTable.setKeyLength((short) 0x0200);
				tableResourceEMTable.setTotalSize((int) 0x0400);
				tableResourcesMap.put(tableTypeEMTable, tableResourceEMTable);

				OFTableType tableTypeLINEARTable = OFTableType.OF_LINEAR_TABLE;
				OFTableResource tableResourceLINEARTable = new OFTableResource();
				tableResourceLINEARTable.setDeviceId(this.sw.getId());
				tableResourceLINEARTable.setTableType(tableTypeLINEARTable);
				tableResourceLINEARTable.setTableNum((byte) 16);
				tableResourceLINEARTable.setKeyLength((short) 0x0200);
				tableResourceLINEARTable.setTotalSize((int) 0x0400);
				tableResourcesMap.put(tableTypeLINEARTable, tableResourceLINEARTable);
				
				OFTableType tableTypeTMTable = OFTableType.OF_TM_TABLE;
				OFTableResource tableResourceTMTable = new OFTableResource();
				tableResourceTMTable.setDeviceId(this.sw.getId());  
				tableResourceTMTable.setTableType(tableTypeTMTable); 
				tableResourceTMTable.setTableNum((byte)16);  
				tableResourceTMTable.setKeyLength((short)0x0200); 
				tableResourceTMTable.setTotalSize((int)0x0400); 
				tableResourcesMap.put(tableTypeTMTable, tableResourceTMTable);

				if (tableResourcesMap != null) {
					OFTableResource tableResource;
					for (int j = 0; j < OFTableType.MAX_TABLE_TYPE; j++) {
						tableResource = tableResourcesMap.get(OFTableType.values()[j]);
						if (tableResource != null) {
							if (tableResource.getTableType() != OFTableType.values()[j]) {
								throw new RuntimeException(
										"TableResource[" + j + "] Type = " + OFTableType.values()[j] + " Error!");
							}
						}
					}
				}

				resourceReport.setTableResourcesMap(tableResourcesMap);
				msglist.add(resourceReport);

				msglist.addAll(getPortStatusMsgList());


				if (channel != null && channel.isWritable()) {
					channel.write(msglist);
				}

				state = PofSwitchState.ACTIVE;
				sw.notifyActive();
			} else {
				state = PofSwitchState.ERROR;
			}
			break;

		case PofSwitchState.ACTIVE:
			if (msg instanceof OFPacketOut) {
				sw.notifyPacketOut((OFPacketOut) msg);
			} else if (msg instanceof OFFlowMod) {
				OFFlowMod flowMod = (OFFlowMod) msg;
				byte flowModCommand = flowMod.getCommand();
				OFFlowMod.OFFlowEntryCmd entryCmd = OFFlowMod.OFFlowEntryCmd.values()[flowModCommand];
				switch (entryCmd) {
					case OFPFC_ADD:
						flowAdded(flowMod, OFFlowAdded.OFFlowType.ENTRY);
						// boolean added = flowFailed(flowMod, OFFlowAdded.OFFlowType.ENTRY);
						break;
					case OFPFC_DELETE:
						sendFlowRemovedMsgToCtl(flowMod);
					default:
						break;
				}
				sw.notifyFlowMod((OFFlowMod) msg);
			} else if (msg instanceof OFInstructionBlockMod) {
				OFInstructionBlockMod instructionBlockMod = (OFInstructionBlockMod) msg;
				flowAdded(instructionBlockMod, OFFlowAdded.OFFlowType.BLOCK);
				sw.notifyInstructionBlockMod(instructionBlockMod);
			} else if (msg instanceof OFTableMod) {
				OFTableMod tableMod = (OFTableMod) msg;
				switch (tableMod.getCommand()) {
					case OFPTC_MODIFY:
					case OFPTC_ADD:
						boolean added = flowAdded(tableMod, OFFlowAdded.OFFlowType.TABLE);
						// boolean added = flowFailed(tableMod, OFFlowAdded.OFFlowType.TABLE);
						if (!added) {
							return;
						}
						break;
					case OFPTC_DELETE:
						break;
				}
				sw.notifyTableMod(tableMod);
			} else if (msg instanceof OFMultipartRequest) {
				sw.multipartReply((OFMultipartRequest) msg);
			} else if (msg instanceof OFFeaturesRequest) {
				featuresReply(msg);
			}
			break;

			default:
				state = PofSwitchState.ERROR;
				break;
		}

	}

	private List<OFMessage> getPortStatusMsgList() {
		List<OFMessage> msgList = new ArrayList<>();
		for (int i = 0; i < this.sw.portList.size(); i++) {
			PofSwitchPort port = sw.portList.get(i);
			OFPortStatus portStatus = new OFPortStatus();

			portStatus.setReason((byte) 0x00);
			OFPhysicalPort desc = new OFPhysicalPort();
			desc.setPortId((short) port.getId());// uint16_t slotID;
			desc.setSlotId((short) 0xffff);
			desc.setDeviceId(this.sw.getId());
			byte[] mac = new byte[6];
			mac[0] = (byte) (this.sw.getId() >> 24);
			mac[1] = (byte) (this.sw.getId() >> 16);
			mac[2] = (byte) (this.sw.getId() >> 8);
			mac[3] = (byte) (this.sw.getId() >> 0);
			mac[4] = (byte) (port.getId() >> 8); // Modified by i to port.getId()
			mac[5] = (byte) (port.getId() >> 0);
			desc.setHardwareAddress(mac);
			desc.setName("LINK" + port.getId());
			desc.setConfig(0);
			desc.setState(OFPhysicalPort.OFPortState.OFPPS_LIVE.getValue());
			desc.setCurrentFeatures(0);
			desc.setAdvertisedFeatures(0);
			desc.setSupportedFeatures(0);
			desc.setPeerFeatures(0);

			desc.setCurrentSpeed(0);
			desc.setMaxSpeed(0);
			desc.setOpenflowEnable((byte) 0x01);

			portStatus.setDesc(desc);
			msgList.add(portStatus);
		}
		return msgList;
	}

	private boolean flowAdded(OFMessage msg, OFFlowAdded.OFFlowType type) {
		OFFlowAdded flowAdded = new OFFlowAdded();
		switch (type) {
			case BLOCK: {
				OFInstructionBlockMod instructionBlockMod = (OFInstructionBlockMod) msg;
				OFInstructionBlockModBody ofInstructionBlockModBody = new OFInstructionBlockModBody();

				ofInstructionBlockModBody.setCommand(instructionBlockMod.getCommand());
				ofInstructionBlockModBody.setCookie(instructionBlockMod.getCookie());
				ofInstructionBlockModBody.setInstructionList(instructionBlockMod.getInstructionList());
				ofInstructionBlockModBody.setInstructionNum(instructionBlockMod.getInstructionNum());
				ofInstructionBlockModBody.setInstructionFactory(instructionBlockMod.getInstructionFactory());
				ofInstructionBlockModBody.setCookieMask(instructionBlockMod.getCookieMask());
				ofInstructionBlockModBody.setRelatedTableId(instructionBlockMod.getRelatedTableId());
				ofInstructionBlockModBody.setSlotId(instructionBlockMod.getSlotId());

				flowAdded.setData(ofInstructionBlockModBody);
				flowAdded.setFlowType(OFFlowAdded.OFFlowType.BLOCK);
				break;
			}
			case TABLE: {
				OFTableMod ofTableMod = (OFTableMod) msg;
				OFTableModBody ofTableModBody = new OFTableModBody();

				ofTableModBody.setTableId(ofTableMod.getTableId());
				ofTableModBody.setFlags(ofTableMod.getFlags());
				ofTableModBody.setCookie(ofTableMod.getCookie());
				ofTableModBody.setCookieMask(ofTableMod.getCookieMask());
				ofTableModBody.setDefaultIblockCookie(ofTableMod.getDefaultIblockCookie());
				ofTableModBody.setFlowMetadataLen(ofTableMod.getFlowMetadataLen());
				ofTableModBody.setTableSize(ofTableMod.getTableSize());
				ofTableModBody.setTableName(ofTableMod.getTableName());
				ofTableModBody.setMatchFieldNum(ofTableMod.getMatchFieldNum());
				ofTableModBody.setCommand(OFTableModBody.OFTableModCmd.values()[ofTableMod.getCommand().ordinal()]);
				ofTableModBody.setSlotId(ofTableMod.getSlotId());
				ofTableModBody.setKeyLength(ofTableMod.getKeyLength());
				ofTableModBody.setMatchFieldList(ofTableMod.getMatchFieldList());
				ofTableModBody.setTableType(ofTableMod.getTableType());
				flowAdded.setData(ofTableModBody);
				flowAdded.setFlowType(OFFlowAdded.OFFlowType.TABLE);

				break;
			}
			case ENTRY: {
				OFFlowMod ofFlowMod = (OFFlowMod) msg;
				OFFlowModBody ofFlowModBody = new OFFlowModBody();
				ofFlowModBody.setCookie(ofFlowMod.getCookie());
				ofFlowModBody.setPriority(ofFlowMod.getPriority());
				ofFlowModBody.setFlags(ofFlowMod.getFlags());
				ofFlowModBody.setTableId(ofFlowMod.getTableId());
				ofFlowModBody.setFlowMetadataLen(ofFlowMod.getFlowMetadataLen());
				ofFlowModBody.setIdleTimeout(ofFlowMod.getIdleTimeout());
				ofFlowModBody.setHardTimeout(ofFlowMod.getHardTimeout());
				ofFlowModBody.setMatchFieldNum(ofFlowMod.getMatchFieldNum());
				ofFlowModBody.setCookie(ofFlowMod.getCookie());
				ofFlowModBody.setCookieMask(ofFlowMod.getCookieMask());
				ofFlowModBody.setCounterCookie(ofFlowMod.getCounterCookie());
				ofFlowModBody.setInstructionBlockCookie(ofFlowMod.getInstructionBlockCookie());
				ofFlowModBody.setMatchList(ofFlowMod.getMatchList());
				ofFlowModBody.setFlowMetadata(ofFlowMod.getFlowMetadata());
				ofFlowModBody.setCookieMask(ofFlowMod.getCookieMask());
				ofFlowModBody.setCommand(ofFlowMod.getCommand());
				flowAdded.setData(ofFlowModBody);
				flowAdded.setFlowType(OFFlowAdded.OFFlowType.ENTRY);

				break;
			}

			default:
				break;
		}

		flowAdded.setXid(msg.getXid() + 1);
		channel.write(flowAdded);
		return true;
	}

	private boolean flowFailed(OFMessage msg, OFFlowAdded.OFFlowType type) {
		OFFlowFailed flowFailed = new OFFlowFailed();
		//		flowFailed.setData(msg);
		flowFailed.setXid(msg.getXid() + 1);
		flowFailed.setFlowType(type);
		flowFailed.setCode(0);
		flowFailed.setLength(msg.getLength() + 16);
		channel.write(flowFailed);
		return false;
	}

	protected void sendFlowRemovedMsgToCtl(OFFlowMod flowMod) {
		List<OFMessage> msglist = new ArrayList<>();

		OFFlowRemoved removeflow = new OFFlowRemoved();
		removeflow.setCookie(flowMod.getCookie());
		removeflow.setTableId(flowMod.getTableId());

		removeflow.setReason(FlowRule.FlowRemoveReason.DELETE);
		removeflow.setPriority((short) flowMod.getPriority());
		removeflow.setIdleTimeout((short) flowMod.getIdleTimeout());
		removeflow.setHardTimeout((short) flowMod.getHardTimeout());
		removeflow.setFlowMetadata(new byte[64]);
		msglist.add(removeflow);

		channel.write(msglist);
	}

	public String getControllerIp() {
		return controllerIp;
	}

	public void setControllerIp(String controllerIp) {
		this.controllerIp = controllerIp;
	}

	public int getControllerPort() {
		return controllerPort;
	}

	public void setControllerPort(int controllerPort) {
		this.controllerPort = controllerPort;
	}

	public Channel getChannel() {
		return channel;
	}

	public void setChannel(Channel channel) {
		this.channel = channel;
	}

	public int getState() {
		return state;
	}

	public void setState(int state) {
		this.state = state;
	}

	public OFControllerRole getRole() {
		return role;
	}

	public void setRole(OFControllerRole role) {
		this.role = role;
	}

	public PofSwitch getSw() {
		return sw;
	}

	public void setSw(PofSwitch sw) {
		this.sw = sw;
	}
}
