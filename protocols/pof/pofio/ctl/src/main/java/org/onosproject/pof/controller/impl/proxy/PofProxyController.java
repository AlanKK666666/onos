package org.onosproject.pof.controller.impl.proxy;

import static org.onlab.util.Tools.get;
import static org.onlab.util.Tools.groupedThreads;

import java.util.ArrayList;
import java.util.Dictionary;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.onosproject.net.driver.DriverService;
import org.onosproject.pof.controller.driver.PofAgent;
import org.onosproject.pof.controller.impl.IController;
import org.onosproject.pof.controller.impl.OsgiPropertyConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.base.Strings;



public class PofProxyController implements IController{
    protected static final Logger log = LoggerFactory.getLogger(PofProxyController.class);
    protected int workerThreads = 1;       
    private List<String> proxyUrlList=new ArrayList<String>();
    
	@Override
	public void setConfigParams(Dictionary<?, ?> properties) {
		String threads = get(properties, OsgiPropertyConstants.PROXY_WORKER_THREADS);
        if (!Strings.isNullOrEmpty(threads)) {
            this.workerThreads = Integer.parseInt(threads);
        }
        log.info("Number of worker threads set to {}", this.workerThreads);

        String proxyUrls = get(properties, "proxyUrls");
        if (!Strings.isNullOrEmpty(proxyUrls)) {
        	this.proxyUrlList = Stream.of(proxyUrls.split(";")).collect(Collectors.toList());        	
        }
        log.info("proxyUrls set to {}", this.proxyUrlList);
        
        
        if(this.workerThreads<this.proxyUrlList.size()){
        	this.workerThreads=this.proxyUrlList.size();
        	log.info("Number of worker threads set to {}", this.workerThreads);
        }
        
        //max 16 threads per proxy
        if(this.workerThreads>16){
        	this.workerThreads=16;
        	log.info("Number of worker threads set to {}", this.workerThreads);
        }
	}

	@Override
	public void init() {		
	}


	private List<PofProxyWorker> workerList=new ArrayList<PofProxyWorker>();
	private ExecutorService executor=null;
	
	private static final String[][] TOPICS={
			{""},
			{"",""},
			{"0","1"},
			{"0","10","11"},
			{"00","01","10","11"},
			{"00","01","10","110","111"},
			{"00","01","100","101","110","111"},
			{"00","010","011","100","101","110","111"},
			{"000","001","010","011","100","101","110","111"},
			{"000","001","010","011","100","101","110","1110","1111"},
			{"000","001","010","011","100","101","1100","1101","1110","1111"},
			{"000","001","010","011","100","1010","1011","1100","1101","1110","1111"},
			{"000","001","010","011","1000","1001","1010","1011","1100","1101","1110","1111"},
			{"000","001","010","0110","0111","1000","1001","1010","1011","1100","1101","1110","1111"},
			{"000","001","0100","0101","0110","0111","1000","1001","1010","1011","1100","1101","1110","1111"},
			{"000","0010","0011","0100","0101","0110","0111","1000","1001","1010","1011","1100","1101","1110","1111"},
			{"0000","0001","0010","0011","0100","0101","0110","0111","1000","1001","1010","1011","1100","1101","1110","1111"},
			};
	@Override
	public void start(PofAgent agent, DriverService driverService) {
        log.info("Starting POF IO");
        
        executor=Executors.newFixedThreadPool(workerThreads,groupedThreads("onos/pof-proxy", "worker-%d", log));
        
        //load balance
        int threadPerUrl=workerThreads/proxyUrlList.size();
        for(int i=0;i<proxyUrlList.size();i++){
        	String url=proxyUrlList.get(i);
    		String[] args = url.split(",");
    		if (args.length != 2) {
    			log.error("Error url {} !", url);
    			continue;
    		}
    		String recvQuene=args[0];
    		String sendQuene=args[1];
    		
        	for(int j=0;j<threadPerUrl;j++){
        		PofProxyWorker worker=new PofProxyWorker(recvQuene,sendQuene,TOPICS[threadPerUrl][j],agent,driverService);
        		workerList.add(worker);
        		executor.execute(worker);	
        	}        		
        }        	

	}

	@Override
	public void stop() {
        log.info("Stopping POF IO");
        
        for(PofProxyWorker worker:workerList) {
        	worker.shutdown();
        }
        workerList.clear();
        
		if (executor != null) {			
			try {				
				executor.shutdown();
				if (!executor.awaitTermination(10000, TimeUnit.MILLISECONDS)) {
					executor.shutdownNow();
				}
			} catch (InterruptedException e) {
				executor.shutdownNow();
			}
			executor = null;
		}
		
		
	}

}
