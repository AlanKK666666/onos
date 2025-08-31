package org.onosproject.alarm.impl;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.utils.sender.DataObject;
import nnnmc.seanet.utils.sender.SenderResult;
import nnnmc.seanet.utils.sender.ZabbixSender;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.alarm.CoreAlarmType;
import org.onosproject.alarm.IAlarmType;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.task.TaskPriority;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * <pre>
 *  应用告警服务接口，采用zabbix-sender发送数据到zabbix-server端，
 *  zabbix-server端需要配置trapper接受器，并定义对应的key才能发送
 * </pre>
 * @author luliangwei
 * @date 2023/11/13
 * @since SeaCentralCtl 1.4.0
 **/
@Component(
        immediate = true,
        service = ApplicationAlarmService.class
)
public class ApplicationAlarmManager implements ApplicationAlarmService{

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationAlarmManager.class);

    /**
     * zabbix sender配置文件，配置服务端和本机信息
     */
    private static final String ZABBIX_CONFIG_FILE = "../config/zabbix-sender.json";

    /**
     * zabbix-sender在配置文件中的key
     */
    private static final String ZABBIX_SENDER_CONFIG_KEY = "zabbixSender";

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ConfigService configService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    /**
     * 是否配置了zabbix服务端信息，如果没配置，不会发送告警，仅打印日志
     */
    private boolean zabbixConfigured = false;

    /**
     * 对端主机IP，zabbix-server端IP
     */
    private String remoteHost = "";

    /**
     * 对端监听端口，zabbix-server监听端口
     */
    private int remotePort = 10051;

    /**
     * 本机名称，需要和zabix-server端配置一致
     */
    private String localHostName = "";

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private TaskExecuteService taskExecuteService;

    @Activate
    protected void active() {
        LOGGER.info("application alarm service activated.");
        ObjectNode config = configService.getConfig(ZABBIX_SENDER_CONFIG_KEY);
        // File file = new File(ZABBIX_CONFIG_FILE);
        if (Objects.nonNull(config)) {
            try {
                //JsonNode jsonNode = JsonUtil.readJsonFile(file);
                zabbixConfigured = true;
                remoteHost = config.get("remoteHost").asText();
                remotePort = config.get("port").asInt();
                localHostName = config.get("localHostName").asText();
                LOGGER.info("zabbix-sender.json configured, send alarm info use: zabbix-sender");
            } catch (Exception e) {
                zabbixConfigured = false;
                LOGGER.error("zabbix-sender read json file error, send alarm info use: logger", e);
            }
        } else {
            LOGGER.warn("zabbix-sender.json file not exist, send alarm info use: logger");
        }
        LOGGER.info("send ctl start alarm");
        sendAlarm(new AlarmInfo(CoreAlarmType.CTL_START, AlarmInfo.AlarmLevel.CRITICAL,
                "ctl,id=" + clusterService.getLocalNode().id() + ",ip=" + clusterService.getLocalNode().ip() + " start"));
        LOGGER.info("started");
    }

    @Deactivate
    protected void deactivate() {
        LOGGER.info("send ctl stop alarm");
        sendAlarm(new AlarmInfo(CoreAlarmType.CTL_SHUTDOWN, AlarmInfo.AlarmLevel.CRITICAL,
                "ctl,id=" + clusterService.getLocalNode().id() + ",ip=" + clusterService.getLocalNode().ip() + " shutdown"));
        LOGGER.info("deactivate application alarm service.");
    }

    @Override
    public boolean sendAlarm(AlarmInfo alarmInfo) {
        if (Objects.isNull(alarmInfo)) {
            throw new IllegalArgumentException("alarmInfo parameter can't be null.");
        }
        if (!zabbixConfigured) {
            LOGGER.info("send alarm info success, alarmId={}, alarmCategory={}, alarmTitle={}, alarmLevel={}, content={}",
                    alarmInfo.getType().getAlarmId(), alarmInfo.getType().getAlarmCategory(), alarmInfo.getType().getAlarmTitle(),
                    alarmInfo.getLevel().name(), alarmInfo.getContent());
        } else {
            taskExecuteService.execute( () -> {
                send(alarmInfo);
            }, TaskPriority.LEVEL_9);
        }
        return true;
    }

    /**
     * 发送告警信息到zabbix服务端
     *
     * @param alarmInfo 告警信息
     * @return  true-发送成功，false-发送失败
     */
    private boolean send(AlarmInfo alarmInfo) {
        IAlarmType alarmType = alarmInfo.getType();
        try {
            ZabbixSender sender = new ZabbixSender(remoteHost, remotePort);
            DataObject dataObj = new DataObject();
            dataObj.setHost(localHostName);
            dataObj.setKey(alarmType.getAlarmKey());
            dataObj.setValue(AlarmInfoWrapper.wrap(alarmInfo));

            dataObj.setClock(System.currentTimeMillis()/1000);
            SenderResult result = sender.send(dataObj);
            if (!result.success()) {
                LOGGER.error("send alarm failed, alarmCategory={}, alarmId={}, alarmKey={}, alarmTitle={},content={}",
                        alarmType.getAlarmCategory(), alarmType.getAlarmId(), alarmType.getAlarmKey(),
                        alarmType.getAlarmTitle(), alarmInfo.getContent());
            }
            return result.success();
        } catch (Exception e) {
            LOGGER.error("send alarm error.trace={}, alarmCategory={}, alarmId={}, alarmKey={}, alarmTitle={},content={}",
                    e, alarmType.getAlarmCategory(), alarmType.getAlarmId(), alarmType.getAlarmKey(),
                    alarmType.getAlarmTitle(), alarmInfo.getContent());
            return false;
        }
    }
}
