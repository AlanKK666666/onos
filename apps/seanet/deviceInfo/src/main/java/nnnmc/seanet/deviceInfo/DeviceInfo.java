package nnnmc.seanet.deviceInfo;

import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.DeviceId;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component(immediate = true, enabled = true)
public class DeviceInfo implements DeviceInfoService{
	private final Logger log = LoggerFactory.getLogger(getClass());
	private  ObjectNode device =  new ObjectMapper().createObjectNode();
	
	private InternalDeviceListener deviceListener = new InternalDeviceListener();
	protected ApplicationId appId;
	
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;
	
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceService deviceService;
	 
	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.deviceInfo");
		
		deviceService.addListener(deviceListener);
        log.info("deviceInfo activate");
        
	}
	
	@Deactivate
	public void deactivate(ComponentContext context) {
		
		deviceService.removeListener(deviceListener);
		log.info("deviceInfo deactivate");
	}

    @Modified
    public void modified(ComponentContext context) {
    	
    }    
    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
        	DeviceId deviceId = event.subject().id();
            switch (event.type()) {
	        case DEVICE_REMOVED:
		       {
		    	   if(!deviceService.isAvailable(deviceId)) {
//		    		   log.info("++++++++++++++++deviceId.toString() = "+deviceId.toString());
		    		   device.remove(deviceId.toString());
		    	   }
		        }
		          break;
            default:
               break;
            }
        }
    }

	public ObjectNode getDevice() {
		return this.device;
	}

	public void setDevice(ObjectNode device) {
		this.device = device;
	}
    
    
}
