package nnnmc.seanet.mobility3;
import nnnmc.seanet.mobility3.utils.Config;
import nnnmc.seanet.mobility3.utils.Utils;
import nnnmc.seanet.mobility3.MobParamConst;

import java.util.Optional;
import org.onosproject.net.flow.TableId;

import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;

import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.*;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.mastership.MastershipEvent;
//import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleOperations;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.criteria.Criterion.Type;
import org.onosproject.net.Host;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.packet.*;
import org.onosproject.net.PortNumber;

import org.onlab.packet.Data;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip4Prefix;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.Ip6Prefix;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpAddress.Version;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.UDP;
import org.onlab.util.Tools;

//import java.net.InetAddress;
//import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.Dictionary;
import java.util.Timer;  
import java.util.TimerTask;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.InstructionTreatment;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.onlab.util.Tools.groupedThreads;

import nnnmc.seanet.controller.api.FibService;
import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.api.RibEntry;
import nnnmc.seanet.controller.api.RibService;
import java.util.Iterator;
import nnnmc.seanet.mobility3.hashmap.*;
import nnnmc.seanet.mobility3.task.MobTask;
import java.util.ArrayList;

public class sendMessage {
    private final Logger log = LoggerFactory.getLogger(getClass());
   
    protected InterfaceService interfaceService;
	
	protected PacketService packetService;

    private final short SIZE_OF_NA_Bytes = MobParamConst.SIZE_OF_NA_Bytes;
    private final short SIZE_OF_ID_Bytes = MobParamConst.SIZE_OF_ID_Bytes;

	sendMessage(PacketService packetService,InterfaceService interfaceService){
		this.packetService  = packetService;
		this.interfaceService = interfaceService;
	}


    // byte[] -> string 
    public String bytesToHexString(byte[] src)
    {
        StringBuilder stringBuilder = new StringBuilder("");
        if (src == null || src.length <= 0) 
        {
            return null;
        }        
        for (int i = 0; i < src.length; i++) 
        {
            int v = src[i] & 0xFF;
            String hv = Integer.toHexString(v);
            if (hv.length() < 2) 
            {
                stringBuilder.append(0);
            }
            stringBuilder.append(hv);
        }
        return stringBuilder.toString();
    }

	private byte charToByte(char c) 
		{
			return (byte) "0123456789ABCDEF".indexOf(c);   
		}

	byte[] HexStringToBytes(String hexString)
		{	
			if (hexString == null || hexString.equals("")) 
			{	
				return null;   
			}	
			hexString = hexString.toUpperCase();   
			int length = hexString.length() / 2;   
			char[] hexChars = hexString.toCharArray();	 
			byte[] d = new byte[length];   
			for (int i = 0; i < length; i++) 
			{	
				int pos = i * 2;   
				d[i] = (byte) (charToByte(hexChars[pos]) << 4 | charToByte(hexChars[pos + 1]));   
			}	
			return d;	
		} 

	
	public boolean GetDeviceInterfaceAddress(DeviceId deviceId,byte[] returnIp){
		long tt10 = System.currentTimeMillis();
		long tt11 = 0;
		//int intf_num=0;
		boolean find = false;
		Set<Interface> intfs=interfaceService.getInterfaces();
		for(Interface intf:intfs)
		{
			DeviceId deviceIdInf=intf.connectPoint().deviceId();
			//intf_num++;
			//log.debug("intf_num ={}",intf_num);
			if((deviceIdInf.toString()).equals(deviceId.toString()))
			{
				//log.debug("find deviceId={}",deviceId.toString());
				List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();				
				if( (!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0) ) 
				{
					//log.debug("intfIpAddresses size ={}",intfIpAddresses.size());
					for(int i=0; i<intfIpAddresses.size(); i++) 
					{
						IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
						if(ipAddress.isIp6()) 
						{
							Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
							String ipv6Dst = bytesToHexString(ip6Prefix.address().toOctets());
							//log.debug("intfIpAddresses ipv6Dst ={}",ipv6Dst);
							byte[] ipv6DstByte = HexStringToBytes(ipv6Dst);
							System.arraycopy(ipv6DstByte, 0, returnIp, 0, SIZE_OF_NA_Bytes);	
							//log.debug("intfIpAddresses returnIp ={}",bytesToHexString(returnIp));
							find = true;
							tt11 = System.currentTimeMillis()-tt10;
							break;
							}
					}
				}	
			}		
		}
		//log.debug("[mob app] [GetDeviceInterfaceAddress] find={} use_time={}",find,tt11);
		return find;
	}


	/* PKTOUT + OUTP */
	public void sendToFE(ConnectPoint connectPoint,ByteBuffer packet) {

		TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
		builder.setOutput(connectPoint.port());
		packetService.emit(new DefaultOutboundPacket(connectPoint.deviceId(), builder.build(), packet));
		
	}

	/* PKTOUT + GOTO-TABLE */
	public void sendToFE(DeviceId deviceId, int tableId, ByteBuffer packet) {	 
			 TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
			 InstructionTreatment instructionTreatment = new InstructionTreatment();
			 instructionTreatment.addInstruction(new OFInstructionGotoTable(tableId));
			 trafficTreatmentBuilder.extension(instructionTreatment,deviceId);	 
 			 packetService.emit(new DefaultOutboundPacket(deviceId, trafficTreatmentBuilder.build(), packet));
	}

	public void sendToFE(DeviceId deviceId, int tableId, byte[] packet) {
			 //log.debug("[mob app] sendToFE ={}",bytesToHexString(packet));
			 //log.debug("[mob app] sendToFE packetService={}",packetService);

			 TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
			 InstructionTreatment instructionTreatment = new InstructionTreatment();
			 instructionTreatment.addInstruction(new OFInstructionGotoTable(tableId));
			 trafficTreatmentBuilder.extension(instructionTreatment,deviceId);	 

			 ByteBuffer buf = ByteBuffer.wrap(packet);
			 packetService.emit(new DefaultOutboundPacket(deviceId, trafficTreatmentBuilder.build(), buf));
	
	}

	/* 被发出去的pkt都是纯IPV6，没有vlan头 */ 
	public void sendUdpPacketOutMsgToTable(DeviceId deviceId,int tableId,byte[] srcIp,byte[] dstIp,short srcPort,short dstPort,byte[] udpPayload) {
		 //log.debug("[mob app] sendUdp===srcIp:{},dstIp:{},srcPort={},dstPort={},udpPayload:{}",bytesToHexString(srcIp),bytesToHexString(dstIp),srcPort,dstPort,bytesToHexString(udpPayload));

		 MacAddress srcMac = MacAddress.ZERO;
		 MacAddress dstMac = MacAddress.ZERO;
		 Ethernet eth = new Ethernet();
		 eth.setDestinationMACAddress(dstMac);
		 eth.setSourceMACAddress(srcMac);
		 eth.setEtherType(Ethernet.TYPE_IPV6);
 
		 IPv6 ipv6 = new IPv6();
		 ipv6.setSourceAddress(srcIp);
		 ipv6.setDestinationAddress(dstIp);
		 ipv6.setHopLimit((byte) 255);
		 ipv6.setNextHeader(IPv6.PROTOCOL_UDP);

		 UDP udp = new UDP();
		 udp.setSourcePort(srcPort);
		 udp.setDestinationPort(dstPort);
		 udp.resetChecksum();
	 //  udp.setParent(ipv6);
		 udp.setPayload(new Data(udpPayload));
		
		 ipv6.setPayload(udp);
		 eth.setPayload(ipv6);

		 sendToFE(deviceId,tableId,ByteBuffer.wrap(eth.serialize()));

		 //byte[] ethpkt = eth.serialize();	//test
		 //log.debug("[mob app] before sendToFE ethpkt={}",bytesToHexString(ethpkt));
		 //sendToFE(deviceId,tableId,ethpkt);
 
	 }


	 /* 被发出去的pkt都是纯IPV6，没有vlan头 */ 
	 public void sendIdpPacketOutMsgToTable(DeviceId deviceId,int tableId,byte[] srcIp,byte[] dstIp,byte[] IdpPayload) {
		 //log.debug("[mob app] send-Idp===srcIp:{},dstIp:{},IdpPayload:{}",bytesToHexString(srcIp),bytesToHexString(dstIp),bytesToHexString(IdpPayload));

		 MacAddress srcMac = MacAddress.ZERO;
		 MacAddress dstMac = MacAddress.ZERO;
		 Ethernet eth = new Ethernet();
		 eth.setDestinationMACAddress(dstMac);
		 eth.setSourceMACAddress(srcMac);
		 eth.setEtherType(Ethernet.TYPE_IPV6);
 
		 IPv6 ipv6 = new IPv6();
		 ipv6.setSourceAddress(srcIp);
		 ipv6.setDestinationAddress(dstIp);
		 ipv6.setHopLimit((byte) 255);
		 ipv6.setNextHeader((byte)MobParamConst.Mob_SEANET_HEAD_TYPE);//0x99  
			 
		 ipv6.setPayload(new Data(IdpPayload));
		 eth.setPayload(ipv6);
		 sendToFE(deviceId,tableId,ByteBuffer.wrap(eth.serialize()));
		 
		 //byte[] ethpkt = eth.serialize();  //test
		 //log.debug("[mob app] before sendToFE =",bytesToHexString(ethpkt));
		 //sendToFE(deviceId,tableId,ethpkt);
	 }


	 /* 发送解析查询请求 */
	 /*
	 type(1B)=113
	 remote(1B)=0
	 tlv_length(2B)=0
	 request_id(4B)
	 EID(20B)
	 timestamp(4B)
	 */
	 public void createResRequestMsg(DeviceId deviceId,byte[] dstIp,byte resLevel,byte[] ueEid) {

		 //log.debug("[mob app] [createResRequestMsg] ({})  ueEid={},resLevel={},dstIp={}",deviceId,bytesToHexString(ueEid),resLevel,bytesToHexString(dstIp));

		 if (!((resLevel>0) && (resLevel<4) )){
			 return;
		 }

		 byte[] reqUdpPayload = new byte[12+SIZE_OF_ID_Bytes];
		
		 reqUdpPayload[0] = 113;				 
		 reqUdpPayload[1] = 0;
		 reqUdpPayload[2] = 0;		//tlv_len=0
		 reqUdpPayload[3] = 0;		//tlv_len=0
		 reqUdpPayload[4] = 0;
		 reqUdpPayload[5] = 0;
		 reqUdpPayload[6] = 0;
		 reqUdpPayload[7] = 0;
		 System.arraycopy(ueEid, 0, reqUdpPayload, 8, SIZE_OF_ID_Bytes);
		 reqUdpPayload[8+SIZE_OF_ID_Bytes] = 0;
		 reqUdpPayload[9+SIZE_OF_ID_Bytes] = 0;
		 reqUdpPayload[10+SIZE_OF_ID_Bytes] = 0;
		 reqUdpPayload[11+SIZE_OF_ID_Bytes] = 0;

		 byte[] nativeIP = new byte[SIZE_OF_NA_Bytes];
		boolean find = GetDeviceInterfaceAddress(deviceId,nativeIP);
		if (find){
			sendUdpPacketOutMsgToTable(deviceId,MobParamConst.PktoutTableID_FIB,nativeIP,dstIp,(short)(MobParamConst.DstPort_ResAck_forMob),(short)(MobParamConst.SrcPort_ResAck_C1-1+resLevel),reqUdpPayload);
		}
		else{
			log.error("[mob app] [createResRequestMsg]++++++++++++++++++++ can not find interface ip ! ");
			return;
		}
	 }	 


/*
M2-udp-payload:
	消息类型(1B)=0x40
	保留（1B）=0x1F
	消息序号（2B）
	消息代码（1B）=0x41（表示M2），0x42（表示M2_ACK）
	消息长度（1B）=Len
	消息体（共Len字节）：本报文发送交换机节点ID（20B）、移动端MN的EID（20B）+新NA（16B）、通信对端CNy的EID（20B）+当前NA（16B）
*/
	public void createM2_Msg(DeviceId deviceId,byte[] dstIp,byte[] mnEid,byte[] mnNewIp,short sn) {

		if(Utils.mob_memcmp(dstIp,mnNewIp,SIZE_OF_NA_Bytes)==0){
			log.error("[mob app] [createM2_Msg] deviceId={}, mnEid={},sn={}  xu-ni-M2, mustn't send M2",deviceId,bytesToHexString(mnEid),sn);
			return;
		}

		/* 根据mnEid，从CNy对端信息表中获取cnNum以及cnInfo */
		int cnNum = 0;
		ArrayList<HashMapData> datamap=null;
		datamap = MobTask.getCnInHashMap(deviceId,mnEid);
		//log.info("[mob app] [createM2_Msg] deviceId={}, mnEid={},sn={}",deviceId,bytesToHexString(mnEid),sn);
	    if(datamap!=null){
            int cnsize = datamap.size();
            cnNum = cnsize>MobParamConst.SIZE_OF_MaxCNx?MobParamConst.SIZE_OF_MaxCNx:cnsize;
			//log.info("[mob app] [createM2_Msg] find CN: deviceId={}, get cnNum={}",deviceId,cnNum);
        }		
        short len = (short)(SIZE_OF_ID_Bytes+(cnNum+1)*(SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes));
        byte[] reqUdpPayload = new byte[len+6];                   
        reqUdpPayload[0] = (byte)0x40;              
        reqUdpPayload[1] = (byte)0x1f;
        reqUdpPayload[2] = (byte)((sn>>8) & 0xff);     
        reqUdpPayload[3] = (byte)(sn & 0xff);      
        reqUdpPayload[4] = MobParamConst.M2_MSG_TYPE_M2; //M2-notify
        reqUdpPayload[5] = (byte)(len);
        int pos=6;
        System.arraycopy(deviceId.toString().getBytes(), 0, reqUdpPayload, pos, SIZE_OF_ID_Bytes); 
        pos = pos+SIZE_OF_ID_Bytes;
        System.arraycopy(mnEid, 0, reqUdpPayload, pos, SIZE_OF_ID_Bytes);
        pos = pos+SIZE_OF_ID_Bytes;
        System.arraycopy(mnNewIp, 0, reqUdpPayload, pos, SIZE_OF_NA_Bytes);
        pos = pos+SIZE_OF_NA_Bytes;
		
		HashMapData hmdata = null;
		if (cnNum > 0){
            if(datamap!=null){
                for(int i = 0; i< datamap.size()&&i<cnNum;i++){                    
                    hmdata = datamap.get(i);
                    System.arraycopy(hmdata.getDstEid(),0, reqUdpPayload, pos, SIZE_OF_ID_Bytes);
                    pos = pos+SIZE_OF_ID_Bytes;
                    System.arraycopy(hmdata.getDstNa(), 0, reqUdpPayload, pos, SIZE_OF_NA_Bytes);
                    pos = pos+SIZE_OF_NA_Bytes;
                }
            }
		}

		byte[] nativeIP = new byte[SIZE_OF_NA_Bytes];
		boolean find = GetDeviceInterfaceAddress(deviceId,nativeIP);
		if (find){
			sendUdpPacketOutMsgToTable(deviceId,MobParamConst.PktoutTableID_FIB,nativeIP,dstIp,(short)(MobParamConst.SrcPort_M2),(short)(MobParamConst.DstPort_M2),reqUdpPayload);
			log.info("[mob app] [createM2_Msg] ({}) : dstIp={}, mnEid={},cnNum={},sn={}",deviceId,bytesToHexString(dstIp),bytesToHexString(mnEid),cnNum,sn);
		}
		else{
			log.error("[mob app] [createM2_Msg] deviceId={} ++++++++++++++++ can not find interface ip ! ",deviceId);
			return;
		}

	}


	public void createCnRequestMsg(DeviceId deviceId,byte[] ueEid) {

	//log.debug("[mob app] [createCnRequestMsg]  ueEid={}",bytesToHexString(ueEid));

		  byte[] idpPayload = new byte[48+MobParamConst.SIZE_OF_MaxCNx*(SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes)];
		 
		  idpPayload[0] = (byte)(MobParamConst.Mob_SEANET_IDP_TYPE);				  
		  idpPayload[1] = (byte)(48+MobParamConst.SIZE_OF_MaxCNx*(SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes));		//len=228
		  idpPayload[2] = 0; 	 
		  idpPayload[3] = 0; 	
		  int pos=4;
		  System.arraycopy(ueEid, 0, idpPayload, pos, SIZE_OF_ID_Bytes);
		  pos = pos+SIZE_OF_ID_Bytes;
		  System.arraycopy(ueEid, 0, idpPayload, pos, SIZE_OF_ID_Bytes);
		  pos = pos+SIZE_OF_ID_Bytes;
		  
		  idpPayload[pos] = (byte)(MobParamConst.Mob_IDMSG_TYPE_reqCN);//msg_type=0xff
		  pos += 1;
		  idpPayload[pos] = 0;	//Type=0,request
		  pos += 1;
		  idpPayload[pos] = 0;	//code=0
		  pos += 1;
		  idpPayload[pos] = 0;	//cn_num=0

		  byte[] nativeIP = new byte[SIZE_OF_NA_Bytes];
		  boolean find = GetDeviceInterfaceAddress(deviceId,nativeIP);
		  if (find){
				sendIdpPacketOutMsgToTable(deviceId,MobParamConst.PktoutTableID_MobIdp,nativeIP,nativeIP,idpPayload);
		  }
		  else{
				log.error("[mob app] [createCnRequestMsg]++++++++++++++++++++ can not find interface ip ! ");
				return;
		  }
	}

    
}       
