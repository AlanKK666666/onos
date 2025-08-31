package nnnmc.seanet.controller.packetoutTest;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;
import org.graalvm.compiler.lir.aarch64.AArch64Move.StoreConstantOp;
import org.onlab.packet.ARP;
import org.onlab.packet.Ethernet;
import org.onlab.packet.MacAddress;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;

import org.osgi.service.component.ComponentContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sun.tools.doclint.Checker.Flag;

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
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.instructions.Instructions.ExtensionInstructionWrapper;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.net.flow.TableId;
import org.onosproject.pof.FlowRemovedTreatment;
import org.onosproject.net.flow.criteria.Criterion.Type;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;

import java.awt.desktop.ScreenSleepEvent;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Dictionary;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.nio.ByteBuffer;
import org.onosproject.net.PortNumber;
import static org.onlab.util.Tools.groupedThreads;
import org.onosproject.net.flow.TrafficTreatment;


@Component(immediate = true, enabled = true)
public class packetoutTestApp{
	
	
	private final Logger log = LoggerFactory.getLogger(getClass());
    
    private static final int distributorTableId=0;
    private static final int DEFAULT_TABLE_SIZE=65536;
    private static final int DEFAULT_PRIORITY=40200;
    private static final int MOBILE_PRIORITY=50200;
   
    private ExecutorService executor;

	
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
   
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;
    
    
	private static final boolean INSTALL_FORCE=true;
	protected int DEFAULT_GOTO_TABLE_BASE_ID=32;
	protected int defaultPriority = 40200;
	

	protected ApplicationId appId;
	private InternalDeviceListener deviceListener = new InternalDeviceListener();
	
	private NodeId local;

	private Object object;
	private boolean flag = false;
	
    
	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.packetoutTest");
		local = clusterService.getLocalNode().id();
		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/packetoutTest", "build-%d", log));
		
		deviceService.addListener(deviceListener);
	
        log.info("packetoutTest activate");
	}
	

	@Deactivate
	public void deactivate(ComponentContext context) {

		flag = false;
		
		deviceService.removeListener(deviceListener);
		executor.shutdown();
		log.info("packetoutTestApp deactivate");
	}

    
	private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
        	log.info("+++++++++++ event.type() = "+event.type());
        	DeviceId deviceId = event.subject().id();
        	if(deviceService.isAvailable(deviceId)) {
        		flag = true;
        		switch (event.type()) {
                case DEVICE_AVAILABILITY_CHANGED:
                {
                	
                	if(deviceId.toString().startsWith("pof")) {
                		NodeId master = mastershipService.getMasterFor(deviceId);
                		if(Objects.equals(local, master)) {
                			executor.execute(() -> {
                				packetout(deviceId);
               			 }); 
                		}
                	}
                    
                    log.info("Processed mastership event {} on {}", event.type(), event.subject());
                }
                    break;
                default:
                    break;
            }
        	}else {
        		flag = false;
        	}
            
        }
    }
    
    private void packetout(DeviceId deviceid) {
    	while(flag) {
    		log.info("+++++++++++ +++++++++++++++");
    		TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
    		builder.setOutput(PortNumber.portNumber((long)1));
    		byte[] byt = {(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0x6b,(byte)0x74,(byte)0x1b,(byte)0x2d,(byte)0x92,(byte)80,(byte)0x08,(byte)0x06,
    				(byte)0x00,(byte)0x01,(byte)0x08,(byte)0x00,(byte)0x06,(byte)0x04,(byte)0x00,(byte)0x01,(byte)0x6b,(byte)0x74,(byte)0x1b,
    				(byte)0x2d,(byte)0x92,(byte)0x80,(byte)0xab,(byte)0x0f,(byte)0x0d,(byte)0x77,(byte)0x00,(byte)0x00,(byte)0x00,(byte)0x00,(byte)0x00,(byte)0x00,
    				(byte)0x8b,(byte)0xc5,(byte)0x99,(byte)0x42};
    		ByteBuffer buf = ByteBuffer.wrap(byt);
        	packetService.emit(new DefaultOutboundPacket(deviceid, builder.build(), buf));
    	}
    	
    }

}