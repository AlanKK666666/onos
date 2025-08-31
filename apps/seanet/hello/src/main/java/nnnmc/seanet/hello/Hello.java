package nnnmc.seanet.hello;

import org.onlab.util.Tools;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.cfg.ConfigService;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.task.ScheduleTask;
import org.onosproject.task.TaskExecuteService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Dictionary;


@Component(immediate = true, 
enabled = true,
property = {
        "num:Integer=1000",
    })
public class Hello {
	private final Logger log = LoggerFactory.getLogger(getClass());
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowTableIndexService indexService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService alarmService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected TaskExecuteService executeService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ConfigService configService;

    private ApplicationId appId;

    private TestService testService;

    private ConfigListener listener = new TestConfigListener();
    private ScheduleTask task1 = null;
    private ScheduleTask task2 = null;
    private ScheduleTask task3 = null;
    private ScheduleTask task4 = null;



    int num=1000;
    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        num=Tools.getIntegerProperty(properties, "num", 1000);
        log.info("num = "+num);
    }
    
    @Modified
    public void modified(ComponentContext context) {
    	readComponentConfiguration(context);
    }    	
    
	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.hello");
        configService.addConfigListener("multicast", listener);
		modified(context);
        testService = new TestService(executeService, indexService, alarmService);
        //testService.testOnceDelay();
        //testService.testOneceTask();
        task1 = testService.testScheduleTask();
        task2 = testService.testScheduleTask();
        task3 = testService.testScheduleTask();
        task4 = testService.testScheduleTask();
        testService.testSendAlarm();
		log.info("activate");
	}
	
	@Deactivate
	public void deactivate(ComponentContext context) {	
		componentConfigService.unregisterProperties(getClass(), false);

        cancelTask(task1);
        cancelTask(task2);
        cancelTask(task3);
        cancelTask(task4);
	    configService.removeConfigListener("common", listener);

		log.info("deactivate");
	}

    private void cancelTask(ScheduleTask task) {
        if (task != null) {
            task.cancel();
        }
    }
}