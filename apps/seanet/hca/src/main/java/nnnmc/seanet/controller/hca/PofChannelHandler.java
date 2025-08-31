package nnnmc.seanet.controller.hca;

import java.util.ArrayList;

import java.util.Collections;
import java.util.HashMap;

import java.util.List;
import java.util.Map;

import nnnmc.seanet.controller.hca.util.DateUtil;
import org.jboss.netty.channel.ChannelHandlerContext;
import org.jboss.netty.channel.ChannelStateEvent;
import org.jboss.netty.channel.ExceptionEvent;
import org.jboss.netty.channel.MessageEvent;
import org.jboss.netty.handler.timeout.IdleStateAwareChannelHandler;
import org.jboss.netty.handler.timeout.IdleStateEvent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import nnnmc.seanet.controller.hca.event.AbstractListener;
import nnnmc.seanet.controller.hca.event.ClusterEvent;
import nnnmc.seanet.controller.hca.event.DeviceEvent;
import nnnmc.seanet.controller.hca.event.MasterEvent;
import nnnmc.seanet.controller.hca.event.PofMsgEvent;
import nnnmc.seanet.controller.hca.protocol.CtlMessage;
import nnnmc.seanet.controller.hca.protocol.CtlType;

import com.fasterxml.jackson.databind.node.ArrayNode;

import org.jboss.netty.channel.Channel;
import org.onosproject.floodlightpof.protocol.*;
import org.onosproject.floodlightpof.protocol.table.*;
import org.onosproject.floodlightpof.util.HexString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PofChannelHandler extends IdleStateAwareChannelHandler{
	Logger log = LoggerFactory.getLogger(PofChannelHandler.class);
	private int state = PofSwitchState.INIT;
	private OFControllerRole role = OFControllerRole.ROLE_EQUAL;
	public Channel masterChannel;

	private static ObjectNode device;
	private PofMsgEvent pofMsgEvent;
	private MasterEvent masterEvent;
	private ClusterEvent clusterEvent;
	private DeviceEvent deviceEvent;
	private DeviceListener deviceListener;


	public DeviceEvent getDeviceEvent() {
		return deviceEvent;
	}

	public PofChannelHandler setDeviceEvent(DeviceEvent deviceEvent) {
		this.deviceEvent = deviceEvent;
		return this;
	}

	public PofMsgEvent getPofMsgEvent() {
		return pofMsgEvent;
	}

	public PofChannelHandler setPofMsgEvent(PofMsgEvent pofMsgEvent) {
		this.pofMsgEvent = pofMsgEvent;
		return this;
	}

	public MasterEvent getMasterEvent() {
		return masterEvent;
	}

	public PofChannelHandler setMasterEvent(MasterEvent masterEvent) {
		this.masterEvent = masterEvent;
		return this;
	}

	public ClusterEvent getClusterEvent() {
		return clusterEvent;
	}

	public PofChannelHandler setClusterEvent(ClusterEvent clusterEvent) {
		this.clusterEvent = clusterEvent;
		return this;
	}

	public int getState() {
		return state;
	}

	public void setState(int state) {
		this.state = state;
	}

	public Channel getMasterChannel() {
		return masterChannel;
	}

	public void setMasterChannel(Channel masterChannel) {
		this.masterChannel = masterChannel;
	}


	public class DeviceListener extends AbstractListener{
		@Override
		public void updateDevice(ObjectNode deviceInfo) {
//			log.info("pofgetdevice = "+deviceInfo);
			device = deviceInfo;

		}
	}


	@Override
	public void channelIdle(ChannelHandlerContext ctx, IdleStateEvent e)
			throws Exception {
		OFEchoRequest msg = new OFEchoRequest();
		e.getChannel().write(Collections.singletonList(msg));
//    	log.info("PofChannelHandler state = "+state);

	}

	@Override
	public void channelDisconnected(ChannelHandlerContext ctx, ChannelStateEvent e) throws Exception {
		state = PofSwitchState.INIT;
		log.info("  pof channel disconnect, del channel = "+ e.getChannel());
		deviceEvent.deleteListener(deviceListener);
		clusterEvent.delChannel(e.getChannel());

	}

	@Override
	public void exceptionCaught(ChannelHandlerContext ctx, ExceptionEvent e) throws Exception {
		e.getCause().printStackTrace();
	}

	@Override
	public void channelConnected(ChannelHandlerContext ctx,
								 ChannelStateEvent e) throws Exception {
		Channel channel = e.getChannel();

		List<OFMessage> msglist = new ArrayList<OFMessage>();
		OFHello hello = new OFHello();
		msglist.add(hello);
		channel.write(msglist);
		state = PofSwitchState.WAIT_HELLO_REPLY;

		deviceEvent.addListener(new DeviceListener());
		clusterEvent.addChannel(channel);

		log.info(" pof channel connect, channel = "+channel.toString());
	}

	@Override
	public void messageReceived(ChannelHandlerContext ctx, MessageEvent e) throws Exception {
		if(!this.device.isEmpty()) {
			Channel pofChannel = e.getChannel();
			if (e.getMessage() instanceof List) {

				List<OFMessage> msglist = (List<OFMessage>) e.getMessage();

				for (OFMessage ofm : msglist) {
					processOFMessage(pofChannel,ofm);
				}
			} else {
				OFMessage eMessage = (OFMessage) e.getMessage();
				processOFMessage(pofChannel,eMessage);

			}
		}
	}

	public void processOFMessage(Channel channel,OFMessage msg) {

		OFMessage message = (OFMessage)msg;

		if (msg instanceof OFEchoRequest) {
			List<OFMessage> msglist = new ArrayList<OFMessage>();
			OFEchoReply echoReply = new OFEchoReply();
			msglist.add(echoReply);
			channel.write(msglist);
			return;
		} else if (msg instanceof OFRoleRequest) {

			OFRoleRequest roleRequest = (OFRoleRequest) msg;
			List<OFMessage> msglist = new ArrayList<OFMessage>();
			OFRoleReply roleReply = new OFRoleReply();

			roleReply.setXid(roleRequest.getXid());
			roleReply.setOfControllerRole(roleRequest.getOfControllerRole());

			role=roleRequest.getOfControllerRole();
			if(role == OFControllerRole.ROLE_MASTER) {
				masterChannel = channel;
//				log.info("++++++++++++++++++setmaster channel = "+channel.toString());
				masterEvent.setMaster(masterChannel);
				state = PofSwitchState.ACTIVE;

			}

			msglist.add(roleReply);
			channel.write(msglist);

			return;
		}

		switch (state) {
			case PofSwitchState.WAIT_HELLO_REPLY:
				if (msg instanceof OFHello) {
					state = PofSwitchState.WAIT_FEATURES_REQUEST;
				}
				break;
			case PofSwitchState.WAIT_FEATURES_REQUEST:
				if (msg instanceof OFFeaturesRequest) {


					//local onos
//					ObjectMapper mapper = new ObjectMapper();
//					JsonNode info = mapper.readTree(device.get("annotations").get("name").asText());
					JsonNode info = device.get("annotations");

					List<OFMessage> msglist = new ArrayList<OFMessage>();
					OFFeaturesReply featuresReply = new OFFeaturesReply();

					featuresReply.setDeviceId(Integer.parseInt(device.get("id").asText().split(":")[1],16));
					featuresReply.setSlotid((short) -1);// uint16_t slotID;
					featuresReply.setPortNum((short) ((ArrayNode)device.get("ports")).size());
//					log.info("num = "+((ArrayNode)device.get("ports")).size());
					featuresReply.setTableNum((short) info.get("tableNum").asInt());

					// uint8_t pad[2];
					featuresReply.setCapabilities(info.get("capabilities").asInt());
					featuresReply.setExperimenterName(device.get("mfr").asText());// char vendor_id[POF_NAME_MAX_LENGTH];
					featuresReply.setDeviceForwardEngineName(device.get("hw").asText());// char dev_fw_id[POF_NAME_MAX_LENGTH]; /*device
					// forward engine ID*/
					featuresReply.setDeviceLookupEngineName(device.get("sw").asText());// !!!

					msglist.add(featuresReply);
//					log.info("++++++++++++++++++feature = "+featuresReply.toString());
					channel.write(msglist);

					state = PofSwitchState.WAIT_SET_CONFIG;
				}
				break;

			case PofSwitchState.WAIT_SET_CONFIG:
				if (msg instanceof OFSetConfig) {
					state = PofSwitchState.WAIT_GET_CONFIG_REQUEST;
				}
				break;

			case PofSwitchState.WAIT_GET_CONFIG_REQUEST:
				if (msg instanceof OFGetConfigRequest) {
//				try {
					//local onos
//					ObjectMapper mapper = new ObjectMapper();
//					JsonNode info = mapper.readTree(device.get("annotations").get("name").asText());
					JsonNode info = device.get("annotations");

					List<OFMessage> msglist = new ArrayList<OFMessage>();
					OFGetConfigReply getConfigReply = new OFGetConfigReply();
					getConfigReply.setDeviceId(Integer.parseInt(device.get("id").asText().split(":")[1],16));// uint32_t dev_id;
					getConfigReply.setFlags((short) 0);//
					getConfigReply.setMissSendLength((short)-1);// uint16_t miss_send_len;

					msglist.add(getConfigReply);

					// RESOURCE_REPORT
					ArrayNode tableArray = (ArrayNode)info.get("table");
					OFFlowTableResource resourceReport = new OFFlowTableResource();
					resourceReport.setResourceType(OFFlowTableResource.OFResourceReportType.OFRRT_FLOW_TABLE);
					resourceReport.setSlotid((short) -1);
					resourceReport.setCounterNum(0);
					resourceReport.setMeterNum(0);
					resourceReport.setGroupNum(0);

					Map<OFTableType, OFTableResource> tableResourcesMap = new HashMap<>();

					for(int i = 0 ; i < tableArray.size() ; i ++) {
						JsonNode table = tableArray.get(i);
						OFTableType tableTypeMMTable = OFTableType.values()[table.get("type").asInt()];
						OFTableResource tableResourceMMTable = new OFTableResource();
						tableResourceMMTable.setDeviceId(Integer.parseInt(device.get("id").asText().split(":")[1],16)); // uint32_t device_id
						tableResourceMMTable.setTableType(tableTypeMMTable); // uint8_t type; /*table type: MM or EM or LPM */
						tableResourceMMTable.setTableNum((byte) table.get("tableNum").asInt()); // uint8_t tbl_num; /*table number*/
						tableResourceMMTable.setKeyLength((short) table.get("keyLen").asInt()); // uint16_t key_len; /*key length*/
						tableResourceMMTable.setTotalSize((int) table.get("totalSize").asInt()); // uint32_t total_size; /*the total number of EM
						// entry*/
						tableResourcesMap.put(tableTypeMMTable, tableResourceMMTable);
					}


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



					ArrayNode ports = (ArrayNode)device.get("ports");

					for(int i = 0 ; i < ports.size() ; i ++ ) {
						JsonNode port = ports.get(i);
						OFPortStatus portStatus = new OFPortStatus();
						portStatus.setReason((byte) 0x00);
						OFPhysicalPort desc = new OFPhysicalPort();

						desc.setPortId((short) port.get("port").asInt());// uint16_t slotID;
//						log.info("portid = "+ port.get("port").asInt());
						desc.setSlotId((short) 0xffff);
						desc.setDeviceId(Integer.parseInt(device.get("id").asText().split(":")[1],16));

						JsonNode annObject = port.get("annotations");

						desc.setHardwareAddress(HexString.fromHexString(annObject.get("portMac").asText()));
						desc.setName(annObject.get("portName").asText());
						desc.setConfig(0);
						desc.setState(0);
						desc.setCurrentFeatures(0);
						desc.setAdvertisedFeatures(0);
						desc.setSupportedFeatures(0);
						desc.setPeerFeatures(0);

						desc.setCurrentSpeed(0);
						desc.setMaxSpeed(0);
						desc.setOpenflowEnable((byte) 0x01);

						portStatus.setDesc(desc);
						msglist.add(portStatus);
					}
//					log.info("++++++++++++++++++msglist = "+msglist.toString());
					channel.write(msglist);
//				} catch (JsonMappingException e) {
//					log.error(e.getMessage());
//				} catch (JsonProcessingException e) {
//					log.error(e.getMessage());
//				}

					state = PofSwitchState.WAIT_MASTER;
				}
				break;

			case PofSwitchState.ACTIVE:

//				log.info("msg = "+msg.toString());
				CtlMessage controllerMsg = new CtlMessage(Integer.parseInt(device.get("id").asText().split(":")[1],16),message);
				if(msg instanceof OFPacketOut) {
					controllerMsg.setType(CtlType.PACKETOUT);
				}else if(msg instanceof OFFlowMod) {
					controllerMsg.setType(CtlType.FLOWMOD);
				}else if(msg instanceof OFInstructionBlockMod) {
					controllerMsg.setType(CtlType.INSTRMOD);
				}else if(msg instanceof OFTableMod) {
					controllerMsg.setType(CtlType.FLOWMOD);
				}else if(msg instanceof OFMultipartRequest) {
					controllerMsg.setType(CtlType.MULTIPART_REQUEST);
				}
				pofMsgEvent.sendMsg(controllerMsg);


				break;

			default:
				state = PofSwitchState.ERROR;
				break;
		}

	}
}
