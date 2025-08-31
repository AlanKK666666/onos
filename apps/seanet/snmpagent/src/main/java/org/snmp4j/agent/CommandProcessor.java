/*_############################################################################
  _##
  _##  SNMP4J-Agent - CommandProcessor.java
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

import java.util.Arrays;
import java.util.EventObject;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Vector;

import org.snmp4j.CommandResponder;
import org.snmp4j.CommandResponderEvent;
import org.snmp4j.MessageDispatcher;
import org.snmp4j.MessageException;
import org.snmp4j.PDU;
import org.snmp4j.ScopedPDU;
import org.snmp4j.agent.request.Request;
import org.snmp4j.agent.request.RequestFactory;
import org.snmp4j.agent.request.SnmpRequest;
import org.snmp4j.agent.request.SubRequest;
import org.snmp4j.agent.request.SubRequestIterator;
import org.snmp4j.agent.security.VACM;
import org.snmp4j.agent.util.TemporaryList;
import org.snmp4j.event.CounterEvent;
import org.snmp4j.event.CounterListener;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.mp.StatusInformation;
import org.snmp4j.smi.Null;
import org.snmp4j.smi.OID;
import org.snmp4j.smi.OctetString;
import org.snmp4j.smi.VariableBinding;
import org.snmp4j.util.ThreadPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author Frank Fock
 * @version 1.0
 */

public class CommandProcessor implements CommandResponder {
	private final Logger logger = LoggerFactory.getLogger(getClass());


  protected ThreadPool threadPool = null;
  protected VACM vacm = null;
  protected Vector moServers;
  protected OctetString contextEngineID;
  protected Vector pduHandler;
  protected TemporaryList requestList;
  protected RequestFactory requestFactory;
  protected NotificationOriginator notificationOriginator;

  transient Vector counterListeners;

  public CommandProcessor(OctetString contextEngineID) {
    this.contextEngineID = contextEngineID;
    moServers = new Vector();
    requestList = new TemporaryList();
    pduHandler = new Vector();
    pduHandler.add(new GetHandler());
    pduHandler.add(new GetNextHandler());
    pduHandler.add(new SetHandler());
    pduHandler.add(new GetBulkHandler());
    requestFactory = new DefaultRequestFactory();
  }

  public void processPdu(CommandResponderEvent event) {
    if (event.getPDU() != null) {
      /**@todo Use community mib here*/
      if ((!(event.getPDU() instanceof ScopedPDU)) ||
          (contextEngineID.equals(((ScopedPDU)
                                   event.getPDU()).getContextEngineID()))) {
        event.setProcessed(true);
        Command command = new Command(event);
        if (threadPool != null) {
          threadPool.execute(command);
        }
        else {
          command.run();
        }
      }
      else {
        fireIncrementCounter(new CounterEvent(this, SnmpConstants.snmpSilentDrops));
      }
    }
  }

  public void setThreadPool(ThreadPool threadPool) {
    this.threadPool = threadPool;
  }

  public VACM getVacm() {
    return vacm;
  }

  public void setVacm(VACM vacm) {
    this.vacm = vacm;
  }
  public OctetString getContextEngineID() {
    return contextEngineID;
  }
  public void setContextEngineID(OctetString contextEngineID) {
    this.contextEngineID = contextEngineID;
  }

  /**
   * Sends notification/inform messages to all registered targets. This method
   * uses the internal {@link ThreadPool} to send the message(s) via the
   * <code>NotificationOriginator</code>
   * (see {@link #getNotificationOriginator}) to the targets specified by the
   * SnmpTargetMIB and SnmpNotificationMIB instances supplied to the
   * notification originator.
   *
   * @param context
   *    the context name of the context on whose behalf this notification has
   *    been generated.
   * @param notificationID
   *    the object ID that uniquely identifies this notification. For SNMPv1
   *    traps, the notification ID has to be build using the rules provided
   *    by RFC 2576.
   * @param vbs
   *    an array of <code>VariableBinding</code> instances representing the
   *    payload of the notification.
   */
  public void notify(final OctetString context,
                     final OID notificationID, final VariableBinding[] vbs) {
    if (notificationOriginator != null) {
      Runnable notifyTask = new Runnable() {
        public void run() {
          notificationOriginator.notify(context, notificationID, vbs);
        }
      };
      if (threadPool != null) {
        threadPool.execute(notifyTask);
      }
      else {
        notifyTask.run();
      }
    }
    else {
      logger.warn("Could not sent notification '"+notificationID+"'="+
                  Arrays.asList(vbs)+" because NotificationOriginator not set");
    }
  }

  public void setNotificationOriginator(NotificationOriginator
                                        notificationOriginator) {
    this.notificationOriginator = notificationOriginator;
  }

  protected void dispatchCommand(CommandResponderEvent command) {
    boolean handlerFound = false;
    for (int i=0; i<pduHandler.size(); i++) {
      RequestHandler handler = (RequestHandler) pduHandler.get(i);
      if (handler.isSupported(command.getPDU().getType())) {

        Request req = requestFactory.createRequest(command);
        requestList.add(req);

        MOServer server = null;
        OctetString context = req.getContext();
        OctetString viewName = getViewName(command, context, req.getViewType());
        if (viewName == null) {
          setAuthorizationError(req, VACM.VACM_NO_SUCH_VIEW);
        }
        else {
          req.setViewName(viewName);

          server = getServer(context);
          if (server == null) {
            req.setErrorStatus(SnmpConstants.SNMP_ERROR_GENERAL_ERROR);
          }
          else {
            handler.processPdu(req, server);
          }
        }
        if (req.isComplete()) {
          requestList.remove(req);
          // send response
          sendResponse(command, req);
        }
        if (server != null) {
          release(server, req);
        }
        handlerFound = true;
        break;
      }
    }
    if (!handlerFound) {
      /**@todo send report */
    }
  }

  protected void release(MOServer server, Request req) {
    for (Iterator it = req.iterator(); it.hasNext();) {
      SubRequest sreq = (SubRequest)it.next();
      if (sreq.getTargetMO() != null) {
        server.unlock(req, sreq.getTargetMO());
      }
    }
  }

  protected void sendResponse(CommandResponderEvent requestEvent,
                              Request processedRequest) {
    MessageDispatcher disp = requestEvent.getMessageDispatcher();
    try {
      /**@todo BER encoded length checking*/
      /**@todo SNMP counter incrementation*/
      StatusInformation status = new StatusInformation();
      requestEvent.getStateReference().
          setTransportMapping(requestEvent.getTransportMapping());
      disp.returnResponsePdu(requestEvent.getMessageProcessingModel(),
                             requestEvent.getSecurityModel(),
                             requestEvent.getSecurityName(),
                             requestEvent.getSecurityLevel(),
                             (PDU) processedRequest.getResponse(),
                             requestEvent.getMaxSizeResponsePDU(),
                             requestEvent.getStateReference(),
                             status);
    }
    catch (MessageException ex) {
      ex.printStackTrace();
      /**@todo implement send error handling */
    }
  }

  protected void setAuthorizationError(Request req, int vacmStatus) {
    req.setErrorStatus(PDU.authorizationError);
  }

  public void addPduHandler(RequestHandler handler) {
    pduHandler.add(handler);
  }

  public void removePduHandler(RequestHandler handler) {
    pduHandler.remove(handler);
  }

  public void addMOServer(MOServer server) {
    moServers.add(server);
  }

  public void removeMOServer(MOServer server) {
    moServers.remove(server);
  }

  public MOServer getServer(OctetString context) {
    for (int i=0; i<moServers.size(); i++) {
      MOServer s = (MOServer)moServers.get(i);
      if (s.isContextSupported(context)) {
        return s;
      }
    }
    return null;
  }

  public TemporaryList getRequestList() {
    return requestList;
  }

  public NotificationOriginator getNotificationOriginator() {
    return notificationOriginator;
  }

  class Command implements Runnable {

    private CommandResponderEvent request;

    public Command(CommandResponderEvent event) {
      this.request = event;
    }

    public void run() {
      dispatchCommand(request);
    }

  }

  protected OctetString getViewName(CommandResponderEvent req,
                                    OctetString context,
                                    int viewType) {
    OctetString viewName =
        vacm.getViewName(context,
                         new OctetString(req.getSecurityName()),
                         req.getSecurityModel(),
                         req.getSecurityLevel(),
                         viewType);
    return viewName;
  }

  protected void processNextSubRequest(Request request, MOServer server,
                                       OctetString context,
                                       SubRequest sreq)
      throws NoSuchElementException
  {
    OID oid = sreq.getVariableBinding().getOid();
    VACMQuery query = new VACMQuery(context, oid, false, null, false,
                                    request.getViewName());
    do {
      ManagedObject mo = server.lookup(query);
      if (mo == null) {
        if (logger.isDebugEnabled()) {
          logger.debug("EndOfMibView at OID="+oid);
        }
        sreq.getVariableBinding().setVariable(Null.endOfMibView);
        sreq.getStatus().setPhaseComplete(true);
        continue;
      }
      try {
        if (!mo.next(sreq)) {
          // We can be sure to have a default context scope here because
          // the inner class SnmpSubRequest creates it!
          DefaultMOContextScope scope =
              (DefaultMOContextScope)sreq.getScope();
          scope.substractScope(mo.getScope());
          // don't forget to update VACM query:
          query.substractScope(mo.getScope());
        }
      }
      catch (Exception moex) {
        if (logger.isDebugEnabled()) {
          moex.printStackTrace();
        }
        logger.warn(moex.getMessage(),moex);
        if (sreq.getStatus().getErrorStatus() == PDU.noError) {
          sreq.getStatus().setErrorStatus(PDU.genErr);
        }
      }
    }
    while (!sreq.getStatus().isPhaseComplete());
  }

  public synchronized void addCounterListener(CounterListener l) {
    if (counterListeners == null) {
      counterListeners = new Vector(2);
    }
    counterListeners.add(l);
  }

  public synchronized void removeCounterListener(CounterListener l) {
    if (counterListeners != null) {
      counterListeners.remove(l);
    }
  }

  protected void fireIncrementCounter(CounterEvent event) {
    if (counterListeners != null) {
      Vector listeners = counterListeners;
      int count = listeners.size();
      for (int i = 0; i < count; i++) {
        ((CounterListener) listeners.elementAt(i)).incrementCounter(event);
      }
    }
  }

  class GetNextHandler implements RequestHandler {

    public void processPdu(Request request, MOServer server) {
      OctetString context = request.getContext();
      try {
        SubRequestIterator it = (SubRequestIterator) request.iterator();
        while (it.hasNext()) {
          SubRequest sreq =  it.nextSubRequest();
          processNextSubRequest(request, server, context, sreq);
        }
      }
      catch (NoSuchElementException nsex) {
        if (logger.isDebugEnabled()) {
          nsex.printStackTrace();
        }
        logger.error("SubRequest not found");
        request.setErrorStatus(PDU.genErr);
      }
    }


    public boolean isSupported(int pduType) {
      return (pduType == PDU.GETNEXT);
    }

  }

  class SetHandler implements RequestHandler {

    public void prepare(OctetString context,
                        Request request, MOServer server) {
      try {
        SubRequestIterator it = (SubRequestIterator) request.iterator();
        while ((!request.isComplete()) && (it.hasNext())) {
          SubRequest sreq =  it.nextSubRequest();
          if (sreq.isComplete()) {
            continue;
          }
          OID oid = sreq.getVariableBinding().getOid();
          do {
            VACMQuery query = new VACMQuery(context, oid, true, oid, true,
                                            request.getViewName());
            if (!query.isCovered(new DefaultMOContextScope(context, oid, true,
                                                           oid, true))) {
              sreq.getStatus().setErrorStatus(PDU.noAccess);
            }
            else {
              ManagedObject mo = server.lookup(query);
              if (mo == null) {
                sreq.getStatus().setErrorStatus(PDU.noSuchName);
                break;
              }
              sreq.setTargetMO(mo);
              server.lock(sreq.getRequest(), mo);
              try {
                mo.prepare(sreq);
                sreq.getStatus().setPhaseComplete(true);
              }
              catch (Exception moex) {
                moex.printStackTrace();
                if (sreq.getStatus().getErrorStatus() == PDU.noError) {
                  sreq.getStatus().setErrorStatus(PDU.genErr);
                }
                /**@todo implement error handling */
              }
            }
          }
          while (!sreq.getStatus().isPhaseComplete());
        }
      }
      catch (NoSuchElementException nsex) {
        if (logger.isDebugEnabled()) {
          nsex.printStackTrace();
        }
        logger.error("Cannot find sub-request: ", nsex);
        request.setErrorStatus(PDU.genErr);
      }
    }

    public void processPdu(Request request, MOServer server) {
      OctetString context = request.getContext();
      try {
        while (request.getPhase() < Request.PHASE_2PC_CLEANUP) {
          int phase = request.nextPhase();
          switch (phase) {
            case Request.PHASE_2PC_PREPARE: {
              prepare(context, request, server);
              break;
            }
            case Request.PHASE_2PC_COMMIT: {
              commit(context, request, server);
              break;
            }
            case Request.PHASE_2PC_UNDO: {
              undo(context, request, server);
              break;
            }
          }
        }
      }
      catch (Exception ex) {
        logger.error(ex.getMessage(),ex);
      }
      cleanup(context, request, server);
    }

    protected void undo(OctetString context, Request request,
                        MOServer server) {
      try {
        SubRequestIterator it = (SubRequestIterator) request.iterator();
        while (it.hasNext()) {
          SubRequest sreq =  it.nextSubRequest();
          if (sreq.isComplete()) {
            continue;
          }
          OID oid = sreq.getVariableBinding().getOid();
          do {
            ManagedObject mo = sreq.getTargetMO();
            if (mo == null) {
              DefaultMOContextScope scope =
                  new DefaultMOContextScope(context, oid, true, oid, true);
              mo = server.lookup(new DefaultMOQuery(scope));
            }
            if (mo == null) {
              sreq.getStatus().setErrorStatus(PDU.undoFailed);
              continue;
            }
            try {
              mo.undo(sreq);
              sreq.getStatus().setPhaseComplete(true);
            }
            catch (Exception moex) {
              if (logger.isDebugEnabled()) {
                moex.printStackTrace();
              }
              logger.error(moex.getMessage(),moex);
              if (sreq.getStatus().getErrorStatus() == PDU.noError) {
                sreq.getStatus().setErrorStatus(PDU.undoFailed);
              }
            }
          }
          while (!sreq.getStatus().isPhaseComplete());
        }
      }
      catch (NoSuchElementException nsex) {
        if (logger.isDebugEnabled()) {
          nsex.printStackTrace();
        }
        logger.error("Cannot find sub-request: ", nsex);
        request.setErrorStatus(PDU.genErr);
      }
    }

    protected void commit(OctetString context, Request request,
                          MOServer server) {
      try {
        SubRequestIterator it = (SubRequestIterator) request.iterator();
        while ((request.getErrorStatus() == PDU.noError) && (it.hasNext())) {
          SubRequest sreq =  it.nextSubRequest();
          if (sreq.isComplete()) {
            continue;
          }
          OID oid = sreq.getVariableBinding().getOid();
          do {
            ManagedObject mo = sreq.getTargetMO();
            if (mo == null) {
              DefaultMOContextScope scope =
                  new DefaultMOContextScope(context, oid, true, oid, true);
              mo = server.lookup(new DefaultMOQuery(scope));
            }
            if (mo == null) {
              sreq.getStatus().setErrorStatus(PDU.commitFailed);
              continue;
            }
            try {
              mo.commit(sreq);
              sreq.getStatus().setPhaseComplete(true);
            }
            catch (Exception moex) {
              if (logger.isDebugEnabled()) {
                moex.printStackTrace();
              }
              logger.error(moex.getMessage(),moex);
              if (sreq.getStatus().getErrorStatus() == PDU.noError) {
                sreq.getStatus().setErrorStatus(PDU.commitFailed);
              }
            }
          }
          while (!sreq.getStatus().isPhaseComplete());
        }
      }
      catch (NoSuchElementException nsex) {
        if (logger.isDebugEnabled()) {
          nsex.printStackTrace();
        }
        logger.error("Cannot find sub-request: ", nsex);
        request.setErrorStatus(PDU.genErr);
      }
    }

    protected void cleanup(OctetString context, Request request,
                           MOServer server) {
      try {
        SubRequestIterator it = (SubRequestIterator) request.iterator();
        while (it.hasNext()) {
          SubRequest sreq =  it.nextSubRequest();
          if (sreq.isComplete()) {
            continue;
          }
          OID oid = sreq.getVariableBinding().getOid();
          do {
            ManagedObject mo = sreq.getTargetMO();
            if (mo == null) {
              DefaultMOContextScope scope =
                  new DefaultMOContextScope(context, oid, true, oid, true);
              mo = server.lookup(new DefaultMOQuery(scope));
            }
            if (mo == null) {
              sreq.completed();
              continue;
            }
            server.unlock(sreq.getRequest(), mo);
            try {
              mo.cleanup(sreq);
              sreq.getStatus().setPhaseComplete(true);
            }
            catch (Exception moex) {
              if (logger.isDebugEnabled()) {
                moex.printStackTrace();
              }
              logger.error(moex.getMessage(),moex);
            }
          }
          while (!sreq.getStatus().isPhaseComplete());
        }
      }
      catch (NoSuchElementException nsex) {
        if (logger.isDebugEnabled()) {
          nsex.printStackTrace();
        }
        logger.warn("Cannot find sub-request: ", nsex);
      }
    }

    public boolean isSupported(int pduType) {
      return (pduType == PDU.SET);
    }

  }

  class GetHandler implements RequestHandler {

    public boolean isSupported(int pduType) {
      return (pduType == PDU.GET);
    }

    public void processPdu(Request request, MOServer server) {
      OctetString context = request.getContext();
      try {
        SubRequestIterator it = (SubRequestIterator) request.iterator();
        while (it.hasNext()) {
          SubRequest sreq =  it.nextSubRequest();
          OID oid = sreq.getVariableBinding().getOid();

          VACMQuery query = new VACMQuery(context, oid, true, oid, true,
                                          request.getViewName());
          ManagedObject mo = server.lookup(query);
          if (mo == null) {
            sreq.getVariableBinding().setVariable(Null.noSuchObject);
            sreq.getStatus().setPhaseComplete(true);
            continue;
          }
          try {
            mo.get(sreq);
          }
          catch (Exception moex) {
            if (logger.isDebugEnabled()) {
              moex.printStackTrace();
            }
            logger.warn(moex.getMessage(),moex);
            if (sreq.getStatus().getErrorStatus() == PDU.noError) {
              sreq.getStatus().setErrorStatus(PDU.genErr);
            }
          }
        }
      }
      catch (NoSuchElementException nsex) {
        if (logger.isDebugEnabled()) {
          nsex.printStackTrace();
        }
        logger.error("SubRequest not found");
        request.setErrorStatus(PDU.genErr);
      }
    }

  }

  class GetBulkHandler implements RequestHandler {

    public boolean isSupported(int pduType) {
      return (pduType == PDU.GETBULK);
    }

    public void processPdu(Request request, MOServer server) {
      OctetString context = request.getContext();
      SnmpRequest req = (SnmpRequest)request;
      int nonRep = req.getNonRepeaters();
      try {
        SubRequestIterator it = (SubRequestIterator) request.iterator();
        int i = 0;
        // non repeaters
        for (; ((i < nonRep) && it.hasNext()); i++) {
          SubRequest sreq =  it.nextSubRequest();
          processNextSubRequest(request, server, context, sreq);
        }
        // repetitions
        for (; it.hasNext(); i++) {
          SubRequest sreq =  it.nextSubRequest();
          processNextSubRequest(request, server, context, sreq);
        }
      }
      catch (NoSuchElementException nsex) {
        if (logger.isDebugEnabled()) {
          nsex.printStackTrace();
        }
        logger.error("SubRequest not found");
        request.setErrorStatus(PDU.genErr);
      }

    }

  }

  class VACMQuery extends DefaultMOContextScope implements MOQuery {

    private OctetString viewName;

    public VACMQuery(OctetString context,
                     OID lowerBound, boolean isLowerIncluded,
                     OID upperBound, boolean isUpperIncluded,
                     OctetString viewName) {
      super(context, lowerBound, isLowerIncluded, upperBound, isUpperIncluded);
      this.viewName = viewName;
    }

    public MOContextScope getScope() {
      return this;
    }

    public boolean isSearchQuery() {
      return ((!isLowerIncluded()) &&
              ((getUpperBound() == null) ||
               (!getUpperBound().equals(getLowerBound()))));
    }

    public boolean matchesQuery(ManagedObject managedObject) {
      OID oid;
      if (isSearchQuery()) {
         oid = managedObject.find(this);
         if (oid == null) {
           return false;
         }
      }
      else {
        oid = getLowerBound();
      }
      return (vacm.isAccessAllowed(viewName, oid) == VACM.VACM_OK);
    }

    public String toString() {
      return getClass().getName()+"[viewName="+viewName+"]="+
          getScope().getLowerBound()+"<"+
          (getScope().isLowerIncluded() ? "=" : "")+" x <"+
          (getScope().isUpperIncluded() ? "=" : "")+
          getScope().getUpperBound();
    }
  }

/*
  protected int authorizeRequest(Request request) {
    OctetString viewName = new OctetString();
    int result = vacm.getViewName(request.getContext(),
                                  request.getSecurityName(),
                                  request.getSecurityModel(),
                                  request.getSecurityLevel(),
                                  request.getViewType(),
                                  viewName);
    if (result == VACM.VACM_OK) {
      request.setViewName(viewName);
    }
    return result;
  }
*/

  static class DefaultRequestFactory implements RequestFactory {
    public Request createRequest(EventObject initiatingEvent) {
      return new SnmpRequest((CommandResponderEvent)initiatingEvent);
    }

  }
}
