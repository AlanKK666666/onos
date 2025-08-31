package nnnmc.seanet.controller.rib;

import org.onlab.util.Tools;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.osgi.service.component.ComponentContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;

import nnnmc.seanet.controller.api.RibAdminService;
import nnnmc.seanet.controller.api.RibEntry;
import nnnmc.seanet.controller.api.RibService;

import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.config.ConfigFactory;
import org.onosproject.net.config.NetworkConfigEvent;
import org.onosproject.net.config.NetworkConfigListener;
import org.onosproject.net.config.NetworkConfigRegistry;
import org.onosproject.net.config.NetworkConfigService;
import org.onosproject.net.config.basics.SubjectFactories;
import java.util.Set;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.ExecutorService;

import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;
import static org.onlab.util.Tools.groupedThreads;


@Component(immediate = true, enabled = true)
@Service
public class RibApp implements RibAdminService{
	
	private final Logger log = LoggerFactory.getLogger(getClass());

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;


    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigService netcfgService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigRegistry netcfgRegistry;
    
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;
    
    private static Map<DeviceId, Set<RibEntry>> drRibEntryMap = Maps.newConcurrentMap();

	private ExecutorService executor;

	private static final Class<RibConfig> CONFIG_CLASS = RibConfig.class;
    private final ConfigFactory<ApplicationId, RibConfig> ribConfigFactory =
            new ConfigFactory<ApplicationId, RibConfig>(
                    SubjectFactories.APP_SUBJECT_FACTORY,
                    CONFIG_CLASS, "rib", true) {
                @Override
                public RibConfig createConfig() {
                    return new RibConfig();
                }
            };
    
            
    @Override
	public Set<RibEntry> adminList() {
    	Set<RibEntry> ribEntrySet = Sets.newConcurrentHashSet();
    	RibConfig ribConfig=netcfgService.getConfig(appId, CONFIG_CLASS);
    	if(ribConfig!=null){
    		ribEntrySet.addAll(ribConfig.getAll());
    	}
    	for(Set<RibEntry> set : drRibEntryMap.values()) {
    		ribEntrySet.addAll(set);
    	}
		return ribEntrySet;
	}
    
	@Override
	public void adminAdd(RibEntry entry) {
		log.debug("adminAdd RibEntry {}", entry);
		if(entry.source() != RibEntry.Source.FPM) {
			RibConfig ribConfig=netcfgService.getConfig(appId, CONFIG_CLASS);
	    	if(ribConfig==null){
	    		ribConfig=netcfgService.addConfig(appId, CONFIG_CLASS);
	    	}
	    	ribConfig.add(entry);
	    	netcfgService.applyConfig(appId, CONFIG_CLASS, ribConfig.node());
		} else {
			Set<RibEntry> ribEntrySet = drRibEntryMap.get(entry.deviceId());
			if(ribEntrySet != null) {
				ribEntrySet.add(entry);
			} else {
				ribEntrySet = Sets.newConcurrentHashSet();
				ribEntrySet.add(entry);
				drRibEntryMap.put(entry.deviceId(), ribEntrySet);
			}
			ribService.updateRibEntry(entry);
		}
	}

	@Override
	public void adminDel(RibEntry entry) {
		if(entry.source() != RibEntry.Source.FPM) {
			RibConfig ribConfig=netcfgService.getConfig(appId, CONFIG_CLASS);
	    	if(ribConfig!=null){
	    		ribConfig.del(entry);
	        	netcfgService.applyConfig(appId, CONFIG_CLASS, ribConfig.node());    		
	    	}
		} else {
			Set<RibEntry> ribEntrySet = drRibEntryMap.get(entry.deviceId());
			if(ribEntrySet != null) {
				ribEntrySet.remove(entry);
			}
			ribService.deleteRibEntry(entry);
		}
	}


	protected ApplicationId appId;

	private InternalInterfaceListener interfaceListener = new InternalInterfaceListener();
    
    private InternalNetworkConfigListener internalNetworkConfigListener=new InternalNetworkConfigListener();
    
	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.rib");

        interfaceService.addListener(interfaceListener);
        netcfgRegistry.registerConfigFactory(ribConfigFactory);
        netcfgRegistry.addListener(internalNetworkConfigListener);
		executor = newSingleThreadScheduledExecutor(
				groupedThreads("onos/overlay-rib-initialize", "%d", log));
		executor.execute(() -> {
			Tools.delay(1000);
			Set<RibEntry> routes = adminList();
			ribService.update(routes);
			log.info("activate done");
		});

        
		log.info("activate");
	}
	

	@Deactivate
	public void deactivate(ComponentContext context) {			
        netcfgRegistry.removeListener(internalNetworkConfigListener);
        netcfgRegistry.unregisterConfigFactory(ribConfigFactory);
        interfaceService.removeListener(interfaceListener);
		executor.shutdownNow();
		executor = null;
		log.info("deactivate");
	}
	

    
    private class InternalInterfaceListener implements InterfaceListener {
        @Override
        public void event(InterfaceEvent event) {
        	//proactiveRouting();
        	
            switch (event.type()) {
            case INTERFACE_ADDED:
                break;
            case INTERFACE_UPDATED:
                break;
            case INTERFACE_REMOVED:
                break;
            default:
                break;
            }
        }
    }
    
    private class InternalNetworkConfigListener implements NetworkConfigListener {
    	@Override
    	public void event(NetworkConfigEvent event) {
    	    if (event.configClass().equals(RibConfig.class)) {    	    	
    	        switch (event.type()) {
    	        case CONFIG_ADDED:                	
    	            break;
    	        case CONFIG_UPDATED:
    	            break;
    	        case CONFIG_REMOVED:
    	            break;
    	        default:
    	            break;
    	        }
    	    }
    	}	
    }

	@Override
	public Set<RibEntry> drRibEntryListByDeviceId(DeviceId deviceId) {
		log.debug("drRibEntryListByDeviceId, deviceId={}", deviceId);
		Set<RibEntry> resultSet = new HashSet<RibEntry>();
		if(deviceId == null) {
			log.error("drRibEntryListByDeviceId, deviceId is null");
			return resultSet;
		}
		Set<RibEntry> ribEntrySet = drRibEntryMap.get(deviceId);
		if(ribEntrySet != null) {
			resultSet = ribEntrySet;
		}
		return resultSet;
	}
}