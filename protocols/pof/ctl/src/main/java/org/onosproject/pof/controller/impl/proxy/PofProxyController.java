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

import org.zeromq.ZMQ;
import org.zeromq.ZMQ.Context;



public class PofProxyController implements IController{
    protected static final Logger log = LoggerFactory.getLogger(PofProxyController.class);
    protected int workerThreads = OsgiPropertyConstants.DEFAULT_PROXY_WORKER_THREADS;
    protected int ioThreads = OsgiPropertyConstants.DEFAULT_PROXY_IO_THREADS;
    private int maxSegmentSize=OsgiPropertyConstants.DEFAULT_PROXY_MAX_SEGMENT_SIZE;
    private String recvQueueStart="";
    private String sendQueueStart="";
	private Context context = null;
    
	@Override
	public void setConfigParams(Dictionary<?, ?> properties) {
		int oldWorkerThreads=workerThreads;
		int oldIoThreads=ioThreads;
		int oldMaxSegmentSize=maxSegmentSize;
		String oldRecvQueueStart=recvQueueStart;
		String oldSendQueueStart=sendQueueStart;

		String workerThreadsString = get(properties, OsgiPropertyConstants.PROXY_WORKER_THREADS);
        if (!Strings.isNullOrEmpty(workerThreadsString)) {
            this.workerThreads = Integer.parseInt(workerThreadsString);
        }
        log.info("Number of worker threads set to {}", this.workerThreads);

		String ioThreadsString = get(properties, OsgiPropertyConstants.PROXY_IO_THREADS);
        if (!Strings.isNullOrEmpty(ioThreadsString)) {
            this.ioThreads = Integer.parseInt(ioThreadsString);
        }
        log.info("Number of io threads set to {}", this.ioThreads);

        
		String proxyMaxSegmentSizeString = get(properties, OsgiPropertyConstants.PROXY_MAX_SEGMENT_SIZE);
        if (!Strings.isNullOrEmpty(proxyMaxSegmentSizeString)) {
            this.maxSegmentSize = Integer.parseInt(proxyMaxSegmentSizeString);
        }
        log.info("maxSegmentSize set to {}", this.maxSegmentSize);

        
        String proxyQueueStart = get(properties, "proxyQueueStart");
        if (!Strings.isNullOrEmpty(proxyQueueStart)) {
        	String []tmp=proxyQueueStart.split(",");
        	recvQueueStart=tmp[0];
        	sendQueueStart=tmp[1];
        }
        log.info("recvQueueStart set to {}", recvQueueStart);
		log.info("sendQueueStart set to {}", sendQueueStart);
		

		if(
			(oldWorkerThreads!=workerThreads)||
			(oldIoThreads!=ioThreads)||
			(oldMaxSegmentSize!=maxSegmentSize)||
			(!oldRecvQueueStart.equals(recvQueueStart))||
			(!oldSendQueueStart.equals(sendQueueStart))
		){
			//restart
			if(context!=null){
				stop();
				start(this.agent, this.driverService);
			}
		}

	}

	@Override
	public void init() {		
	}


	private List<PofProxyWorker> workerList=new ArrayList<PofProxyWorker>();
	private ExecutorService executor=null;
	
	private PofAgent agent = null;
	private DriverService driverService = null;
	
	@Override
	public void start(PofAgent agent, DriverService driverService) {
        log.info("begin");
		
		this.agent=agent;
		this.driverService=driverService;
		
        executor=Executors.newFixedThreadPool(workerThreads,groupedThreads("onos/pof-proxy", "worker-%d", log));
        
		context = ZMQ.context(ioThreads);
		
        //load balance
        for(int i=0;i<workerThreads;i++){
        	String[] args = recvQueueStart.split(":");        	        	
    		if (args.length != 3) {
    			log.error("Error sendQueueStart {} !", sendQueueStart);
    			continue;
    		}
    		String recvQuene=args[0]+":"+args[1]+":"+(Integer.parseInt(args[2])+i);
    		args = sendQueueStart.split(":");        	        	
    		if (args.length != 3) {
    			log.error("Error sendQueueStart {} !", sendQueueStart);
    			continue;
    		}
    		String sendQuene=args[0]+":"+args[1]+":"+(Integer.parseInt(args[2])+i);

    		
    		PofProxyWorker worker=new PofProxyWorker(context,recvQuene,sendQuene,"",maxSegmentSize,agent,driverService);
    		workerList.add(worker);
    		executor.execute(worker);
        }        	

		log.info("end");
	}

	@Override
	public void stop() {
        log.info("begin");
        
        for(PofProxyWorker worker:workerList) {
        	worker.shutdown();
        }
        workerList.clear();
        
        
        if(context!=null){
            try {	
            	context.close();
            } catch (Exception e) {
    			log.error(e.getMessage(),e);			
    		}        	
            context=null;
        }
		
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
		
		log.info("end");
	}

}
