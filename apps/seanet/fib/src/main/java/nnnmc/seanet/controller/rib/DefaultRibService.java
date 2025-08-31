package nnnmc.seanet.controller.rib;

import java.util.ArrayList;

import java.util.Collection;
import java.util.Collections;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.util.GuavaCollectors;
import org.onlab.util.Tools;
import org.onosproject.event.AbstractListenerManager;
import nnnmc.seanet.controller.routing.RouteTableId;
import org.onosproject.net.DeviceId;

import org.onosproject.net.config.NetworkConfigEvent;
import org.onosproject.net.config.NetworkConfigListener;
import org.onosproject.net.config.NetworkConfigRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import com.googlecode.concurrenttrees.common.KeyValuePair;
import com.googlecode.concurrenttrees.common.PrettyPrinter;
import com.googlecode.concurrenttrees.radix.node.concrete.DefaultByteArrayNodeFactory;
import com.googlecode.concurrenttrees.radixinverted.ConcurrentInvertedRadixTree;
import com.googlecode.concurrenttrees.radixinverted.InvertedRadixTree;
import com.googlecode.concurrenttrees.radix.node.util.PrettyPrintable;

import nnnmc.seanet.controller.api.RibEntry;
import nnnmc.seanet.controller.api.RibEvent;
import nnnmc.seanet.controller.api.RibListener;
import nnnmc.seanet.controller.api.RibService;


import static nnnmc.seanet.controller.routing.RouteTools.createBinaryString;
import static org.onlab.util.Tools.groupedThreads;


@Service
@Component(immediate = true)
public class DefaultRibService extends AbstractListenerManager<RibEvent, RibListener> implements RibService{
	private final Logger log = LoggerFactory.getLogger(getClass());
	
//    @Reference(cardinality = ReferenceCardinality.MANDATORY)
//    protected RibAdminService ribAdminService;
	
    private Map<RouteTableId, Map<DeviceId, RouteTable>> routeTables;
    private static final RouteTableId IPV4 = new RouteTableId("ipv4");
    private static final RouteTableId IPV6 = new RouteTableId("ipv6");
    
    private ExecutorService executor;
    
    @Activate
    public void activate() {    	
    	
    	executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/rib", "build-%d", log));
    	
        routeTables = new ConcurrentHashMap<>();
        routeTables.put(IPV4, new ConcurrentHashMap<>());
        routeTables.put(IPV6, new ConcurrentHashMap<>());
        
        
        eventDispatcher.addSink(RibEvent.class, listenerRegistry);
        
        netcfgRegistry.addListener(netcfgListener);
        
        
//        Set<RibEntry> routes =ribAdminService.adminList();        
//        update(routes);
     
        log.info("activate");
    }
    
    private void printRouteTables() {
    	Collection<RibEntry> list=getRouteTableList();
    	for(RibEntry ribEntry:list) {
    		log.debug("{}",ribEntry);
    	}
    }
    
    @Deactivate
    public void deactivate() {
        netcfgRegistry.removeListener(netcfgListener);        
        
        eventDispatcher.removeSink(RibEvent.class);
        
        executor.shutdown();
        log.info("deactivate");
    }
    
    @Override
	public synchronized Collection<RibEntry> getRouteTableList(){
    	Collection<RibEntry> result=new ArrayList<>();
    	result.addAll(getRoutes(IPV4));
    	result.addAll(getRoutes(IPV6));
    	return result;
    }
    
	@Override
    public synchronized Collection<RibEntry> getRouteTableList(DeviceId deviceId){
    	Collection<RibEntry> result=new ArrayList<>();
    	result.addAll(getRoutes(IPV4,deviceId));
    	result.addAll(getRoutes(IPV6,deviceId));
    	return result;    	
	}

    
    private synchronized RouteTable getRouteTable(RibEntry route) {
        RouteTableId routeTableId = (route.prefix().isIp4()) ? IPV4 : IPV6;
        Map<DeviceId, RouteTable> dmap = routeTables.get(routeTableId);  
        RouteTable routeTable=dmap.get(route.deviceId());
        if(routeTable==null){
        	routeTable=new RouteTable();
        	dmap.put(route.deviceId(), routeTable);
        }
        return routeTable;
    }
    
	//@Override
	public void update(Collection<RibEntry> entries) {
		log.debug("update {}", entries);
        synchronized (this) {
            entries.forEach(entry -> {                
                RouteTable routeTable=getRouteTable(entry);
                RibEvent event=routeTable.update(entry);
                if(event!=null){
                	post(event);
                }
                
            });
        }
        printRouteTables();
	}

	public void withdraw(Collection<RibEntry> entries) {
		log.debug("withdraw {}", entries);
        synchronized (this) {
            entries.forEach(entry -> {                
                RouteTable routeTable=getRouteTable(entry);
                RibEvent event=routeTable.remove(entry.prefix()); 
                if(event!=null){
                	post(event);
                }                
            });
        }
        printRouteTables();
        
	}

	@Override
	public Optional<RibEntry> longestPrefixMatch(DeviceId deviceId, IpAddress ip) {
		Optional<RibEntry> entry=Optional.empty();
		
        RouteTableId routeTableId = (ip.isIp4()) ? IPV4 : IPV6;
        Map<DeviceId, RouteTable> dmap = routeTables.get(routeTableId);  
        RouteTable routeTable=dmap.get(deviceId);
        if(routeTable!=null){
        	entry=routeTable.longestPrefixMatch(ip);
        }

		return entry;
	}


	public synchronized Collection<RouteTableId> getRouteTables() {
		return routeTables.keySet();
	}


	public synchronized Collection<RibEntry> getRoutes(RouteTableId id) {
		Collection<RibEntry> list=new ArrayList<RibEntry>();
		Map<DeviceId, RouteTable> dmap = routeTables.get(id);
		dmap.forEach((deviceId,routeTable) ->{
			list.addAll(routeTable.getRoutes());
		});
        return list;
	}
	

	public synchronized Collection<RibEntry> getRoutes(Set<IpAddress> nexthops){
		Collection<RibEntry> list=new ArrayList<RibEntry>();
        
        getRouteTables().forEach(routeTableId -> routeTables.get(routeTableId)
        		.forEach((deviceId,routeTable) ->{routeTable.getRoutes()
        			.stream()
        			.filter(deviceRoute -> nexthops.contains(deviceRoute.nextHop()))
        			.forEach(deviceRoute -> list.add(deviceRoute));
		}));
        return list;
	}
	

	public synchronized Collection<RibEntry> getRoutes(RouteTableId id,DeviceId deviceId){
        RouteTable routeTable = routeTables.get(id).get(deviceId);
        if (routeTable == null) {
            return Collections.emptySet();
        }
        return routeTable.getRoutes();
	}
	
	public synchronized void updateRibEntry(RibEntry ribEntry) {
		log.debug("updateRibEntry, ribEntry={}", ribEntry);
        RouteTable routeTable=getRouteTable(ribEntry);
        RibEvent event=routeTable.update(ribEntry);
        if(event!=null){
        	post(event);
        }
	}
	
	public synchronized void deleteRibEntry(RibEntry ribEntry) {
		log.debug("deleteRibEntry, ribEntry={}", ribEntry);
        RouteTable routeTable=getRouteTable(ribEntry);
        RibEvent event=routeTable.remove(ribEntry.prefix()); 
        if(event!=null){
        	post(event);
        }  
	}

	
    /**
     * Route table into which routes can be placed.
     */
    private class RouteTable {
        private final InvertedRadixTree<RibEntry> routeTable;

        public RouteTable() {
            routeTable = new ConcurrentInvertedRadixTree<>(
                    new DefaultByteArrayNodeFactory());
        }

        public RibEvent update(RibEntry entry) {
        	log.debug("update {}", entry);
        	
            synchronized (this) {
            	RibEntry oldEntry = routeTable.put(createBinaryString(entry.prefix()), entry);
                if (!entry.equals(oldEntry)) {
                    if (oldEntry == null) {
                        return new RibEvent(RibEvent.Type.ROUTE_ADDED, entry);
                    } else {
                        return new RibEvent(RibEvent.Type.ROUTE_UPDATED, entry,oldEntry);
                    }
                }
                return null;
            }
        }


        /**
         * Removes the route from the route table.
         *
         * @param prefix prefix to remove
         */
        public RibEvent remove(IpPrefix prefix) {
        	log.debug("remove {}", prefix);
            synchronized (this) {
                String key = createBinaryString(prefix);

                RibEntry entry = routeTable.getValueForExactKey(key);

                if (entry != null) {
                    routeTable.remove(key);
                    return new RibEvent(RibEvent.Type.ROUTE_REMOVED, entry);
                }
                return null;
            }
        }

        /**
         * Returns all routes in the route table.
         *
         * @return all routes
         */
        public Collection<RibEntry> getRoutes() {
            return Tools.stream(routeTable.getKeyValuePairsForKeysStartingWith(""))
                    .map(KeyValuePair::getValue)
                    .collect(GuavaCollectors.toImmutableList());
        }

        /**
         * Performs a longest prefix match with the given IP in the route table.
         *
         * @param ip IP address to look up
         * @return most specific prefix containing the given
         */
        public Optional<RibEntry> longestPrefixMatch(IpAddress ip) {
        	log.debug("longestPrefixMatch {}", ip);
            return Tools.stream(routeTable.getValuesForKeysPrefixing(createBinaryString(ip.toIpPrefix())))
                    .reduce((a, b) -> b); // reduces to the last element in the stream
        }
    }
    
        
    
    ////////////////////////////////////////
    // NetworkConfig
    ///////////////////////////////////////
    private final InternalNetworkConfigListener netcfgListener =
            new InternalNetworkConfigListener();
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigRegistry netcfgRegistry;

    
    private void processRibConfigAdded(NetworkConfigEvent event) {
    	log.debug("processRibConfigAdded {}", event);
        Set<RibEntry> routes = ((RibConfig) event.config().get()).getAll();
        
        update(routes);
    }

    private void processRibConfigUpdated(NetworkConfigEvent event) {
    	log.debug("processRibConfigUpdated {}", event);
        Set<RibEntry> routes = ((RibConfig) event.config().get()).getAll();
        Set<RibEntry> prevRoutes = ((RibConfig) event.prevConfig().get()).getAll();
        
        Set<RibEntry> pendingRemove = prevRoutes.stream()
                .filter(prevRoute -> routes.stream()
                        .noneMatch(route -> (route.deviceId().equals(prevRoute.deviceId()))&&(route.prefix().equals(prevRoute.prefix()))))
                .collect(Collectors.toSet());
        Set<RibEntry> pendingUpdate = routes.stream()
                .filter(route -> !pendingRemove.contains(route)).collect(Collectors.toSet());

        update(pendingUpdate);
        withdraw(pendingRemove);
    }

    private void processRibConfigRemoved(NetworkConfigEvent event) {
    	log.debug("processRibConfigRemoved {}", event);
        Set<RibEntry> prevRoutes = ((RibConfig) event.prevConfig().get()).getAll();

        withdraw(prevRoutes);
    }

    private class InternalNetworkConfigListener implements
            NetworkConfigListener {
        @Override
        public void event(NetworkConfigEvent event) {
        	executor.execute(() -> {
        		processNetworkConfigEvent(event);
        	});
        }
    }
    
    private void processNetworkConfigEvent(NetworkConfigEvent event) {
        if (event.configClass().equals(RibConfig.class)) {
            switch (event.type()) {
            case CONFIG_ADDED:                	
                processRibConfigAdded(event);
                break;
            case CONFIG_UPDATED:
                processRibConfigUpdated(event);
                break;
            case CONFIG_REMOVED:
                processRibConfigRemoved(event);
                break;
            default:
                break;
            }
        }
    }
}
