/*_############################################################################
  _##
  _##  SNMP4J-Agent - BaseAgent.java
  _##
  _##  Copyright 2005  Frank Fock (SNMP4J.org)
  _##
  _##  Licensed under the Apache License, Version 2.0 (the "License");
  _##  you may not use this file except in compliance with the License.
  _##  You may obtain a copy of the License at
  _##
  _##      http://www.apache.org/licenses/LICENSE-2.0
  _##
  _##  Unless required by applicable law or agreed to in writing, software
  _##  distributed under the License is distributed on an "AS IS" BASIS,
  _##  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
  _##  See the License for the specific language governing permissions and
  _##  limitations under the License.
  _##
  _##########################################################################*/

package org.snmp4j.agent;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import org.snmp4j.MessageDispatcherImpl;
import org.snmp4j.Snmp;
import org.snmp4j.TransportMapping;
import org.snmp4j.agent.io.DefaultMOInput;
import org.snmp4j.agent.io.DefaultMOOutput;
import org.snmp4j.agent.io.MOServerPersistence;
import org.snmp4j.agent.mo.snmp.NotificationOriginatorImpl;
import org.snmp4j.agent.mo.snmp.SNMPv2MIB;
import org.snmp4j.agent.mo.snmp.SnmpFrameworkMIB;
import org.snmp4j.agent.mo.snmp.SnmpNotificationMIB;
import org.snmp4j.agent.mo.snmp.SnmpTargetMIB;
import org.snmp4j.agent.mo.snmp.UsmMIB;
import org.snmp4j.agent.mo.snmp.VacmMIB;
import org.snmp4j.log.LogAdapter;
import org.snmp4j.log.LogFactory;
import org.snmp4j.mp.MPv1;
import org.snmp4j.mp.MPv2c;
import org.snmp4j.mp.MPv3;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.security.SecurityModel;
import org.snmp4j.security.SecurityModels;
import org.snmp4j.security.SecurityProtocols;
import org.snmp4j.security.USM;
import org.snmp4j.smi.Integer32;
import org.snmp4j.smi.OID;
import org.snmp4j.smi.OctetString;
import org.snmp4j.smi.UdpAddress;
import org.snmp4j.smi.VariableBinding;
import org.snmp4j.transport.DefaultUdpTransportMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BaseAgent implements Runnable {
	private final Logger logger = LoggerFactory.getLogger(getClass());

  protected OctetString localEngineID;

  protected SNMPv2MIB snmpv2MIB;
  protected SnmpFrameworkMIB snmpFrameworkMIB;
  protected DefaultMOServer server;
  protected Snmp session;
  protected TransportMapping[] transportMappings;
  protected MessageDispatcherImpl dispatcher;
  protected CommandProcessor agent;

  protected MPv3 mpv3;
  protected USM usm;

  protected File configFile;
  protected File bootCounterFile;
  protected NotificationOriginator notificationOriginator;

  public BaseAgent(File bootCounterFile, File configFile,
                   OctetString localEngineID) {
    this.configFile = configFile;
    this.bootCounterFile = bootCounterFile;
    this.localEngineID = localEngineID;
  }

  public void init() throws IOException {
    initTransportMappings();
    initMessageDispatcher();
    agent = new CommandProcessor(localEngineID);
    server = new DefaultMOServer();
    server.addContext(new OctetString());
    snmpv2MIB = new SNMPv2MIB(new OctetString("SNMP4J Test-Agent"),
                              new OID("1.3.6.1.4.1.4976"),
                              new Integer32(10));
    // register Snmp counters for updates
    dispatcher.addCounterListener(snmpv2MIB);
    snmpFrameworkMIB =
        new SnmpFrameworkMIB((USM)
                             mpv3.getSecurityModel(SecurityModel.SECURITY_MODEL_USM),
                             dispatcher.getTransportMappings());
    UsmMIB usmMIB = new UsmMIB(usm, SecurityProtocols.getInstance());
    usm.addUsmUserListener(usmMIB);

    VacmMIB vacmMIB = new VacmMIB(server);
    SnmpTargetMIB targetMIB = new SnmpTargetMIB(session);
    SnmpNotificationMIB notificationMIB = new SnmpNotificationMIB();
    notificationOriginator =
        new NotificationOriginatorImpl(session, vacmMIB,
                                       snmpv2MIB.getSysUpTime(),
                                       targetMIB, notificationMIB);

    // add USM users
    addUsmUser(usm);

    try {
      targetMIB.registerMOs(server, null);
      notificationMIB.registerMOs(server, null);
      vacmMIB.registerMOs(server, null);
      usmMIB.registerMOs(server, null);
      snmpv2MIB.registerMOs(server, null);
      snmpFrameworkMIB.registerMOs(server, null);
      registerManagedObjects();
    }
    catch (DuplicateRegistrationException ex) {
      ex.printStackTrace();
    }
    finishInit(vacmMIB, targetMIB, notificationMIB, notificationOriginator);
  }



  public void loadConfig(int importMode) {
    FileInputStream fis = null;
    try {
      fis = new FileInputStream(configFile);
      ObjectInputStream ois = new ObjectInputStream(fis);
      DefaultMOInput is = new DefaultMOInput(ois);
      is.setOverwriteMode(importMode);
      MOServerPersistence p = new MOServerPersistence(server);
      p.loadData(is);
      ois.close();
      fis.close();
    }
    catch (FileNotFoundException ex) {
      logger.error(ex.getMessage(),ex);
    }
    catch (IOException ex) {
      logger.error(ex.getMessage(),ex);
    }
  }

  protected void addShutdownHook() {
    Runtime.getRuntime().addShutdownHook(new Thread() {
      public void run() {
        FileOutputStream fos = null;
        try {
          fos = new FileOutputStream(configFile);
          ObjectOutputStream oos = new ObjectOutputStream(fos);
          DefaultMOOutput os = new DefaultMOOutput(oos);
          MOServerPersistence p = new MOServerPersistence(server);
          p.saveData(os);
          oos.flush();
          fos.flush();
          fos.close();
        }
        catch (FileNotFoundException ex) {
          logger.error(ex.getMessage(),ex);
        }
        catch (IOException ex) {
          logger.error(ex.getMessage(),ex);
        }
      }
    });
  }

  protected void finishInit(VacmMIB vacmMIB, SnmpTargetMIB targetMIB,
                          SnmpNotificationMIB notificationMIB,
                          NotificationOriginator notificationOriginator) {
    agent.addMOServer(server);
    addViews(vacmMIB);
    addNotificationTargets(targetMIB, notificationMIB);
    agent.setVacm(vacmMIB);
    dispatcher.addCommandResponder(agent);

    notificationOriginator.notify(new OctetString(), SnmpConstants.coldStart,
                                  new VariableBinding[0]);
  }

  public void run() {
    try {
      session.listen();
    }
    catch (IOException iox) {
      logger.error(iox.getMessage(),iox);
    }
  }

  protected void registerManagedObjects() {
  }

  protected void initMessageDispatcher() {
    dispatcher = new MessageDispatcherImpl();
    session = new Snmp(dispatcher);
    mpv3 = new MPv3(localEngineID.getValue());
    usm = new USM(SecurityProtocols.getInstance(),
                  localEngineID,
                  updateEngineBoots());
    SecurityModels.getInstance().addSecurityModel(usm);
    SecurityProtocols.getInstance().addDefaultProtocols();
    dispatcher.addMessageProcessingModel(new MPv1());
    dispatcher.addMessageProcessingModel(new MPv2c());
    dispatcher.addMessageProcessingModel(mpv3);
    for (int i=0; i<transportMappings.length; i++) {
      session.addTransportMapping(transportMappings[i]);
    }
  }

  protected int updateEngineBoots() {
    int boots = getEngineBoots();
    boots++;
    if (boots <= 0) {
      boots = 1;
    }
    setEngineBoots(boots);
    return boots;
  }

  protected int getEngineBoots() {
    FileInputStream fis = null;
    try {
      fis = new FileInputStream(bootCounterFile);
      ObjectInputStream ois = new ObjectInputStream(fis);
      int boots = ois.readInt();
      if (logger.isInfoEnabled()) {
        logger.info("Engine boots is: "+boots);
      }
      return boots;
    }
    catch (FileNotFoundException ex) {
      logger.warn("Could not find conig file: "+configFile);
    }
    catch (IOException iox) {
      if (logger.isDebugEnabled()) {
        iox.printStackTrace();
      }
      logger.error("Failed to read boot counter: "+iox.getMessage());
    }
    finally {
      if (fis != null) {
        try {
          fis.close();
        }
        catch (IOException ex1) {
          logger.warn(ex1.getMessage(),ex1);
        }
      }
    }
    return 0;
  }

  protected void setEngineBoots(int engineBoots) {
    FileOutputStream fos = null;
    try {
      fos = new FileOutputStream(bootCounterFile);
      ObjectOutputStream oos = new ObjectOutputStream(fos);
      oos.writeInt(engineBoots);
      oos.close();
      if (logger.isInfoEnabled()) {
        logger.info("Wrote boot counter: " + engineBoots);
      }
    }
    catch (FileNotFoundException fnfex) {
      logger.error("Boot counter configuration file not found: "+
                   fnfex.getMessage());
    }
    catch (IOException iox) {
      logger.error("Failed to write boot counter: "+iox.getMessage());
    }
    finally {
      if (fos != null) {
        try {
          fos.close();
        }
        catch (IOException ex1) {
          logger.warn(ex1.getMessage(),ex1);
        }
      }
    }
  }

  protected void addUsmUser(USM usm) {
  }

  protected void addNotificationTargets(SnmpTargetMIB targetMIB,
                                        SnmpNotificationMIB notificationMIB) {
  }

  protected void addViews(VacmMIB vacmMIB) {
  }

  protected void initTransportMappings() throws IOException {
    transportMappings = new TransportMapping[1];
    transportMappings[0] =
        new DefaultUdpTransportMapping(new UdpAddress("0.0.0.0/161"));
  }

  public NotificationOriginator getNotificationOriginator() {
    return notificationOriginator;
  }
}
