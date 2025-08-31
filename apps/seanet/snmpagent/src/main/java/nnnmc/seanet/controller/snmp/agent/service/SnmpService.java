package nnnmc.seanet.controller.snmp.agent.service;

import nnnmc.seanet.controller.snmp.agent.INetworkManagerAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snmp4j.MessageDispatcherImpl;
import org.snmp4j.Snmp;
import org.snmp4j.agent.CommandProcessor;
import org.snmp4j.agent.DefaultMOContextScope;
import org.snmp4j.agent.DefaultMOQuery;
import org.snmp4j.agent.DefaultMOServer;
import org.snmp4j.agent.MOQuery;
import org.snmp4j.agent.ManagedObject;
import org.snmp4j.agent.mo.MOAccessImpl;
import org.snmp4j.agent.mo.MOScalar;
import org.snmp4j.agent.mo.snmp.NotificationOriginatorImpl;
import org.snmp4j.agent.mo.snmp.SNMPv2MIB;
import org.snmp4j.agent.mo.snmp.SnmpNotificationMIB;
import org.snmp4j.agent.mo.snmp.SnmpTargetMIB;
import org.snmp4j.agent.mo.snmp.StorageType;
import org.snmp4j.agent.mo.snmp.TransportDomains;
import org.snmp4j.agent.mo.snmp.VacmMIB;
import org.snmp4j.mp.MPv1;
import org.snmp4j.mp.MPv2c;
import org.snmp4j.mp.MessageProcessingModel;
import org.snmp4j.security.SecurityLevel;
import org.snmp4j.security.SecurityModel;
import org.snmp4j.smi.Integer32;
import org.snmp4j.smi.OID;
import org.snmp4j.smi.OctetString;
import org.snmp4j.smi.UdpAddress;
import org.snmp4j.smi.Variable;
import org.snmp4j.smi.VariableBinding;
import org.snmp4j.transport.DefaultUdpTransportMapping;

import java.io.IOException;

/**
 * snmp相关服务类
 *
 * @date 2023年3月20日
 * @author luliangwei
 *
 */
public class SnmpService implements INetworkManagerAgent {

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(SnmpService.class);

    /**
     * snmp notication
     */
    private NotificationOriginatorImpl notificationOriginator;
    private MessageDispatcherImpl dispatcher;
    private Snmp session;
    private CommandProcessor agent;
    private DefaultMOServer server;
    private SnmpTargetMIB targetMIB;
    private SNMPv2MIB snmpv2MIB;
    private VacmMIB vacmMIB;
    private SnmpNotificationMIB notificationMIB;
    private static final String DEFAULT_AGENT_ADDR = "0.0.0.0/161";

    private String networkManagerServer;

    public SnmpService(String networkManagerServer) {
        this.networkManagerServer = networkManagerServer;
    }

    private void initVacmMIB() {
        vacmMIB = new VacmMIB(server);

        vacmMIB.addGroup(SecurityModel.SECURITY_MODEL_SNMPv2c, new OctetString("public"), new OctetString("v2group"),
                StorageType.nonVolatile);

        vacmMIB.addAccess(new OctetString("v2group"), new OctetString(), SecurityModel.SECURITY_MODEL_SNMPv2c,
                SecurityLevel.NOAUTH_NOPRIV, VacmMIB.vacmExactMatch, new OctetString("v2ReadView"),
                new OctetString("v2WriteView"), new OctetString("v2NotifyView"), StorageType.nonVolatile);
        vacmMIB.addViewTreeFamily(new OctetString("v2ReadView"), new OID("1.3.6"), new OctetString(),
                VacmMIB.vacmViewIncluded, StorageType.nonVolatile);
        vacmMIB.addViewTreeFamily(new OctetString("v2WriteView"), new OID("1.3.6"), new OctetString(),
                VacmMIB.vacmViewIncluded, StorageType.nonVolatile);
        vacmMIB.addViewTreeFamily(new OctetString("v2NotifyView"), new OID("1.3.6"), new OctetString(),
                VacmMIB.vacmViewIncluded, StorageType.nonVolatile);
    }

    private void initTargetMIB() {
        targetMIB = new SnmpTargetMIB(session);
        targetMIB.addDefaultTDomains();

        targetMIB.addTargetAddress(
                new OctetString("notification"),
                TransportDomains.transportDomainUdpIpv4,
                new OctetString(new UdpAddress(networkManagerServer).getValue()),
                200,
                1,
                new OctetString("notify"),
                new OctetString("v2c"), StorageType.permanent);
        targetMIB.addTargetParams(
                new OctetString("v2c"),
                MessageProcessingModel.MPv2c,
                SecurityModel.SECURITY_MODEL_SNMPv2c,
                new OctetString("public"),
                SecurityLevel.NOAUTH_NOPRIV,
                StorageType.permanent);
    }

    private void initNotificationMIB() {
        notificationMIB = new SnmpNotificationMIB();
        notificationMIB.addNotifyEntry(new OctetString("default"), new OctetString("notify"),
                SnmpNotificationMIB.SnmpNotifyTypeEnum.trap, StorageType.permanent);
    }

    public void init() {
        try {
            dispatcher = new MessageDispatcherImpl();
            dispatcher.addMessageProcessingModel(new MPv1());
            dispatcher.addMessageProcessingModel(new MPv2c());

            session = new Snmp(dispatcher);
            session.addTransportMapping(new DefaultUdpTransportMapping(new UdpAddress(DEFAULT_AGENT_ADDR)));
            session.listen();

            server = new DefaultMOServer();
            server.addContext(new OctetString());

            initTargetMIB();
            initVacmMIB();
            initNotificationMIB();

            // default
            snmpv2MIB = new SNMPv2MIB(new OctetString("Controller SysDesc"), new OID("1.3.6.1.2.1.1.1.0"),
                    new Integer32(10));
            snmpv2MIB = new SNMPv2MIB(new OctetString("Controller SysUptime"), new OID("1.3.6.1.2.1.1.3.0"),
                    new Integer32(10));

            dispatcher.addCounterListener(snmpv2MIB);
            notificationOriginator = new NotificationOriginatorImpl(session, vacmMIB, snmpv2MIB.getSysUpTime(), targetMIB,
                    notificationMIB);

            agent = new CommandProcessor(new OctetString());
            agent.addMOServer(server);
            agent.setVacm(vacmMIB);
            dispatcher.addCommandResponder(agent);
        }catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    public void closeSession() {
        try {
            session.close();
        } catch (IOException e) {
            LOGGER.error(e.getMessage() , e);
        }
    }

    /**
     * snmp trap
     *
     * @param oid       .
     * @param value     .
     */
    public void trap(String oid, String value) {
        if ((oid == null) || (value == null)) {
            return;
        }
        VariableBinding[] vb = new VariableBinding[1];
        vb[0] = new VariableBinding(new OID(oid));
        vb[0].setVariable(new OctetString(value));
        try {
            notificationOriginator.notify(new OctetString(), new OID(oid), vb);
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }

    }

    public void setString(String oid, String value) {

        if ((oid == null) || (value == null)) {
            return;
        }

        MOScalar mo = new MOScalar(new OID(oid), MOAccessImpl.ACCESS_READ_WRITE, new OctetString(value));
        try {
            server.unregister(mo, null);
            server.register(mo, null);

        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    public void setInteger(String oid, int value) {
        if (oid == null) {
            return;
        }

        MOScalar mo = new MOScalar(new OID(oid), MOAccessImpl.ACCESS_READ_WRITE, new Integer32(value));

        try {
            server.unregister(mo, null);
            server.register(mo, null);

            server.addContext(new OctetString(new Integer32(value).toString()));

        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    public String getString(String oid) {
        if (oid == null) {
            return null;
        }
        MOQuery query = new DefaultMOQuery(new DefaultMOContextScope(null, new OID(oid), true, new OID(oid), true));
        ManagedObject mo = server.lookup(query);
        if (mo instanceof MOScalar) {
            Variable value = ((MOScalar) mo).getValue();
            if (value instanceof org.snmp4j.smi.OctetString) {
                return value.toString();
            }
        }
        return null;
    }

    public int getInteger(String oid) {
        if (oid == null) {
            return 0;
        }
        MOQuery query = new DefaultMOQuery(new DefaultMOContextScope(null, new OID(oid), true, new OID(oid), true));
        ManagedObject mo = server.lookup(query);
        if (mo instanceof MOScalar) {
            Variable value = ((MOScalar) mo).getValue();
            if (value instanceof org.snmp4j.smi.Integer32) {
                return ((org.snmp4j.smi.Integer32) value).getValue();
            }
        }
        return 0;
    }

}
