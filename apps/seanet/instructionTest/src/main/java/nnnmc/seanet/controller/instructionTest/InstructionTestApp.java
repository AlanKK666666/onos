package nnnmc.seanet.controller.instructionTest;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;

import org.onlab.packet.ARP;
import org.onlab.packet.Ethernet;
import org.onlab.packet.MacAddress;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionModCommand;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.protocol.action.OFAction;
import org.onosproject.floodlightpof.protocol.action.OFActionOutput;
import org.onosproject.floodlightpof.protocol.instruction.MetadataType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionApplyActions;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionType;
import org.onosproject.floodlightpof.protocol.instruction.OutPutType;
import org.onosproject.floodlightpof.protocol.table.OFFlowTable;
import org.onosproject.floodlightpof.protocol.table.OFTableMod.OFTableModCmd;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.osgi.service.component.ComponentContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;



import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.AbstractExtension;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleProgrammable;
import org.onosproject.net.flow.FlowRuleProvider;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.Criteria;
import org.onosproject.net.flow.criteria.Criterion;

import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.intent.IntentException;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;

import org.onosproject.floodlightpof.protocol.OFAsmMod;
import org.onosproject.floodlightpof.protocol.OFFlowMod;
import org.onosproject.floodlightpof.protocol.table.OFTableMod;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.AsmTreatment;
import org.onosproject.floodlightpof.protocol.OFInstructionBlockMod;
import org.onosproject.pof.DefaultPofInstructions;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;


@Component(immediate = true, enabled = true)
public class InstructionTestApp{
	
	
	private final Logger log = LoggerFactory.getLogger(getClass());
    
    private static final int distributorTableId=0;
    private static final int DEFAULT_TABLE_SIZE=65536;
    private static final int DEFAULT_PRIORITY=40200;
    private static final int MOBILE_PRIORITY=50200;
    private static long cookie;


    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;
    
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;
	
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
    
	private static final boolean INSTALL_FORCE=true;
	protected int DEFAULT_GOTO_TABLE_BASE_ID=32;
	protected int defaultPriority = 40200;
	

	protected ApplicationId appId;
	
	private final InternalDeviceListener deviceListener = new InternalDeviceListener();
	
	
	private NodeId local;

	private Object object;
	
    
	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.instructionTest");
		local = clusterService.getLocalNode().id();

		deviceService.addListener(deviceListener);
	
        
        log.info("InstructionTestApp activate");
	}
	

	@Deactivate
	public void deactivate(ComponentContext context) {

		
		deviceService.removeListener(deviceListener);
		
		log.info("InstructionTestApp deactivate");
	}
	
	
	

	private static String shortToHex(int value) {
	    StringBuffer sb = new StringBuffer();  
        String b1 = Integer.toHexString((value>>8) & 0xFF);  
        if(b1.length() < 2){  
        	sb.append(0);
        }  
        sb.append(b1);
        String b0 = Integer.toHexString(value & 0xFF);  
        if(b0.length() < 2){  
        	sb.append(0);
        }  
        sb.append(b0);       
        
	    return sb.toString();  
	}   
	
	private static String byteToHex(int value) {
	    StringBuffer sb = new StringBuffer();  
        String hex = Integer.toHexString(value & 0xFF);  
        if(hex.length() < 2){  
        	sb.append(0);  
        }  
        sb.append(hex);   
	    return sb.toString();  
	}  
    
    private void createTable(DeviceId deviceId){
    	log.info("{} createTable {} begin",deviceId,distributorTableId);
    	    	
    	if ((deviceService==null) || !deviceService.isAvailable(deviceId)) {  
			log.error("device {} isn't available!",deviceId);
			return;
		}
		
		
		//create MM table
		
		OFMatch20Selector select = new OFMatch20Selector();
		select.addOFMatch20(FieldId.PACKET, 0, 32);
		select.addOFMatch20(FieldId.PACKET, 0, 16);
        
          
    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();  
    	TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();
    	pbuilder.extension(select,deviceId);
    	
        ppbuilder.extension(new TableModTreatment(OFTableType.OF_MM_TABLE,DEFAULT_TABLE_SIZE,"FirstTable"),deviceId);
        TrafficTreatment treatment = ppbuilder.build();
        TrafficSelector selector = pbuilder.build();
        
        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder
        		.forDevice(deviceId)
                .forTable(distributorTableId)               
                .withTreatment(treatment)   
                .withSelector(selector)
        		.makeStored(false)
                .build();
        flowRuleService.applyFlowRules(flowRule); 
  
                
        log.info("{} createTable {} end",deviceId,distributorTableId);
        
        
        

	}
    
    
    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
            switch (event.type()) {
            	case PORT_STATS_UPDATED:
            	{
            		DeviceId deviceId = event.subject().id();
                    NodeId master = mastershipService.getMasterFor(deviceId);
                    if (Objects.equals(local, master)) { 
                    	log.info("InstructionTestApp DeviceListener PORT_STATS_UPDATED");
                    	
                    	createTable(deviceId);
                    	addInstructionBlock(deviceId);
//                    	addOutputBlock2(deviceId);
//                    	addSetFieldBlock(deviceId);
//                    	addSetFieldFromMetadataBlock(deviceId);
//                    	addModifyFieldBlock(deviceId);
//                    	addAddFieldBlock(deviceId);
//                    	addDeleteField(deviceId);
//                    	addCalcCheckSum(deviceId);
//                    	addGroup(deviceId);
//                    	addDrop(deviceId);
//                    	addPacketIn(deviceId);
//                    	addCounter(deviceId);
//                    	addGotoTable(deviceId);
//                    	addWriteMetadata(deviceId);
//                    	addWriteMetadataFromPacket(deviceId);
//                    	addGotoDirectTable(deviceId);
//                    	addConditionalJump(deviceId);
//                    	addcalculateField(deviceId);
//                    	addMovePacketOffset(deviceId);
//                    	addSetPacketOffset(deviceId);
//                    	addCompare(deviceId);
//                    	addBranch(deviceId);
//                    	addRelativeJump(deviceId);
//                    	addAsm(deviceId);                     	
                    	addFlowRule(deviceId);    				
                    	                                  	
                    }                    
                	break;
            	
                	
            	}
                default:
                    break;
            }
        }
    }


    private void addInstructionBlock(DeviceId deviceId) {
    	
    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
    	InstructionBlockModTreatment extend = new InstructionBlockModTreatment();
    	
    	extend.addInstruction(DefaultPofInstructions.packetIn((int)1).instruction());
    	

        
        
        ppbuilder.extension(extend,deviceId);

    	TrafficTreatment treatment = ppbuilder.build();
    	
    	PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder
        		.forDevice(deviceId)
        		.forTable(distributorTableId)
        		.withTreatment(treatment)
                .build();
        cookie = flowRule.id().value();
        log.info("+++++++++++++++++++++++++++++++ addInstructionBlockcookie= "+cookie);
        flowRuleService.applyFlowRules(flowRule);
        
    }
    
//    private void addOutputBlock(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//    	
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        OFMatchX fieldSetting = new OFMatchX();
//        fieldSetting = DefaultPofInstructions.addOFMatchX("pof",(short)1,(short)0,(short)(6*8),"a42305000001","ffffffffffff");
//        ofIns.add(DefaultPofInstructions.setField(fieldSetting).instruction());
//        
//        OFMatchX fieldSetting1 = new OFMatchX();
//        fieldSetting1 = DefaultPofInstructions.addOFMatchX("pof",(short)1,(short)48,(short)(6*8),"a42305000004","ffffffffffff");
//        ofIns.add(DefaultPofInstructions.setField(fieldSetting1).instruction());
//        
//        ofIns.add(DefaultPofInstructions.output((short) 0,OutPutType.OUTP, (short) 0, (short) 0, (int)2).instruction());
//        
//        
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        cookie = flowRule.cookie();
//        log.info("+++++++++++++++++++++++++++++++ addInstructionBlockcookie= "+cookie);
//        flowRuleService.applyFlowRules(flowRule);
//        
//    }
//    
//private void addOutputBlock2(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        OFMatchX fieldSetting = new OFMatchX();
//        fieldSetting = DefaultPofInstructions.addOFMatchX("pof",(short)1,(short)0,(short)(6*8),"a42305000004","ffffffffffff");
//        ofIns.add(DefaultPofInstructions.setField(fieldSetting).instruction());
//        
//        OFMatchX fieldSetting1 = new OFMatchX();
//        fieldSetting1 = DefaultPofInstructions.addOFMatchX("pof",(short)1,(short)48,(short)(6*8),"a42305000001","ffffffffffff");
//        ofIns.add(DefaultPofInstructions.setField(fieldSetting1).instruction());
//        
//        ofIns.add(DefaultPofInstructions.output((short) 0,OutPutType.OUTP, (short) 0, (short) 0, (int)1).instruction());
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//        
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        cookie = flowRule.cookie();
//        log.info("+++++++++++++++++++++++++++++++ addInstructionBlockcookie2= "+cookie);
//        flowRuleService.applyFlowRules(flowRule);
//        
//    }
//    
//    private void addSetPacketOffset(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        OFMatch20 field = new OFMatch20();
//        field = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));  
//        ofIns.add(DefaultPofInstructions.setPacketOffset((byte)0,4,field).instruction());
//        
//        
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        cookie = flowRule.cookie();
//      
//        flowRuleService.applyFlowRules(flowRule);
//        
//    }
//    
//
//    
//    private void addSetFieldBlock(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        OFMatchX fieldSetting = new OFMatchX();
//        fieldSetting = DefaultPofInstructions.addOFMatchX("pof",(short)0xff,(short)0,(short)(6*8),"FFFFFFFFFFFF","FFFFFFFFFFFF");
//        ofIns.add(DefaultPofInstructions.setField(fieldSetting).instruction());
//              
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//        		.withSelector(selector)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addSetFieldFromMetadataBlock(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        OFMatch20 field = new OFMatch20();
//        field = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));      
//        ofIns.add(DefaultPofInstructions.setFieldFromMetadata(field, (short)0, MetadataType.GLOBAL_METADATA).instruction());
//              
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addModifyFieldBlock(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//	    OFMatch20 field2 = new OFMatch20();
//	    field2.setFieldId((short)0xff);
//	    field2.setOffset((short)0);
//	    field2.setLength((short)(6*8)); 
//	    ofIns.add(DefaultPofInstructions.modifyField(field2, (int)32).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addAddFieldBlock(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        ofIns.add(DefaultPofInstructions.addField((short)1,(short)0xffff,(int)48,"FFFFFFFFFFFF").instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addDeleteField(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        ofIns.add(DefaultPofInstructions.deleteField((int)32,(int)32).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addCalcCheckSum(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        ofIns.add(DefaultPofInstructions.calcCheckSum((byte)0xff,(byte)0xff,(short)65535,(short)0xffff,(short)0xffff,(short)0xffff).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addGroup(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        ofIns.add(DefaultPofInstructions.group((int)16).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addDrop(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        ofIns.add(DefaultPofInstructions.drop((int)1).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    
//    private void addPacketIn(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        ofIns.add(DefaultPofInstructions.packetIn((int)1).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addCounter(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        ofIns.add(DefaultPofInstructions.counter((int)11).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addGotoTable(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        List<OFMatch20> matchList = new ArrayList<OFMatch20>();
//        OFMatch20 field3 = new OFMatch20();
//        field3 = DefaultPofInstructions.addOFMatch20((short)1,(short)0,(short)(6*8));
//        matchList.add(field3);
//        ofIns.add(DefaultPofInstructions.gotoTable((byte)0xff,(short)1,matchList).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addWriteMetadata(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//       byte[] value= {0x01,0x02,0x03,0x04};
//       ofIns.add(DefaultPofInstructions.writeMetadata((short)0xffff,(short)1,MetadataType.MAX_METADATA,value).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addWriteMetadataFromPacket(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        ofIns.add(DefaultPofInstructions.writeMetadataFromPacket(MetadataType.MAX_METADATA,(short)0xffff,(short)1,(short)0xffff).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addGotoDirectTable(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        OFMatch20 field4 = new OFMatch20();
//        field4 = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));
//        ofIns.add(DefaultPofInstructions.gotoDirectTable((byte)0xff,(byte)1,(short)0xffff,(int)32,field4).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addConditionalJump(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//      OFMatch20 cmpField1 = new OFMatch20();
//      cmpField1 = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));
//  
//      OFMatch20 cmpField2 = new OFMatch20();
//      cmpField2 = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));
//  
//      OFMatch20 offset1Field = new OFMatch20();
//      offset1Field = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));
//  
//      OFMatch20 offset2Field = new OFMatch20();
//      offset2Field = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));
//     
//      OFMatch20 offset3Field = new OFMatch20();
//      offset3Field = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));
//  
//      ofIns.add(DefaultPofInstructions.ConditionalJump((byte)0,(byte)0,(byte)1,(byte)0,(byte)1,(byte)0,(byte)1,cmpField1,1,cmpField2,1,offset1Field,1,offset2Field,1,offset3Field).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addcalculateField(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//      OFMatch20 destField = new OFMatch20();
//      destField = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));
//      OFMatch20 srcField = new OFMatch20();
//      srcField = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));
//      ofIns.add(DefaultPofInstructions.calculateField(OFCalcType.OFPCT_BITWISE_ADD,(byte)0xff,destField,(int)1,srcField).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addMovePacketOffset(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//      OFMatch20 moveField = new OFMatch20();
//      moveField = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));
//      ofIns.add(DefaultPofInstructions.movePacketOffset((byte)0xff,(byte)0,(int)1,moveField).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addCompare(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//      OFMatch20 operand1Field = new OFMatch20();
//      operand1Field = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));      
//      OFMatch20 operand2Field = new OFMatch20();
//      operand2Field = DefaultPofInstructions.addOFMatch20((short)0xff,(short)1,(short)(4*8));   
//      ofIns.add(DefaultPofInstructions.Compare((byte)0,(byte)0,operand1Field,(int)1,operand2Field).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addBranch(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//      OFMatch20 operand13Field = new OFMatch20();
//      operand13Field = DefaultPofInstructions.addOFMatch20((short)0xff,(short)0,(short)(6*8));                
//      OFMatch20 operand24Field = new OFMatch20();
//      operand24Field = DefaultPofInstructions.addOFMatch20((short)0xff,(short)1,(short)(4*8));  
//      ofIns.add(DefaultPofInstructions.Branch((int)0,(byte)0,operand13Field,(int)1,operand24Field).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
//    private void addRelativeJump(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder(); 
//    	
//        List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
//        
//        ofIns.add(DefaultPofInstructions.RelativeJump((byte)1,(int)2).instruction());
//                   
//        ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns),deviceId);
//
//    	TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//        flowRuleService.applyFlowRules(flowRule);      
//    }
//    
    
    
//    private void addAsm(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
//        byte[] asmBinary = new byte[] {0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x20,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x25,0x00,0x00,0x00,0x01,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x03,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00};
//        ppbuilder.extension(new AsmExtentsionTreatment(asmBinary),deviceId);
//        TrafficTreatment treatment = ppbuilder.build();
//        
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//
//        flowRuleService.applyFlowRules(flowRule);
//    }
//    
//   
//    
//    private void delAsm(DeviceId deviceId) {
//    	
//    	TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
//        byte[] asmBinary = new byte[] {0x25,0x00,0x00,0x00,0x01,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x03,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00,0x00};
//        ppbuilder.extension(new AsmExtentsionTreatment(asmBinary),deviceId);
//        TrafficTreatment treatment = ppbuilder.build();
//        FlowRule flowRule = PofFlowRuleBuilder
//        		.forDevice(deviceId)
//        		.forTable(distributorTableId)
//        		.withTreatment(treatment)
//                .build();
//      cookie = flowRule.cookie();
//      
//      
////      log.info("+++++++++++++++++++++++++++++++ cookie= "+cookie);
//        flowRuleService.removeFlowRules(flowRule);
//    }

    
    
    private void addFlowRule(DeviceId deviceId) {

    	log.info("+++++++++++++++++++++++++++++++++ addFlowRule ++++++++++++++ ");

        int entryId = 1;
//        ARP arp = (ARP) ether.getPayload();
        TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
        TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();
       
        OFMatchXSelector match = new OFMatchXSelector();
        match.addOFMatchX("ETH_DST",FieldId.PACKET,(0*8),(2*8),"0000","0000");
        
     


    	byte[] flowMetadata = new byte[64];

        ppbuilder.extension(new FlowModTreatment(cookie,(long)0,flowMetadata),deviceId);     
        
        pbuilder.extension(match,deviceId);
        
        TrafficTreatment treatment = ppbuilder.build();
        TrafficSelector selector = pbuilder.build();
        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder
        		.forDevice(deviceId)
                .forTable(distributorTableId)               
                .withTreatment(treatment)
                .withSelector(selector)
                .withPriority(defaultPriority)
                .makePermanent()
                .build();
        flowRuleService.applyFlowRules(flowRule);     
    }
    
  
}