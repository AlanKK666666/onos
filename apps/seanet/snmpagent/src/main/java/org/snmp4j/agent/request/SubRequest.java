/*_############################################################################
  _## 
  _##  SNMP4J-Agent - SubRequest.java  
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

package org.snmp4j.agent.request;

import org.snmp4j.agent.MOScope;
import org.snmp4j.agent.ManagedObject;
import org.snmp4j.smi.VariableBinding;

/**
 * @author Frank Fock
 * @version 1.0
 */
public interface SubRequest {

  boolean hasError();

  RequestStatus getStatus();

  MOScope getScope();

  VariableBinding getVariableBinding();

  Request getRequest();

  Object getUndoValue();

  void setUndoValue(Object undoInformation);

  /**
   * Marks the sub-request as completed. This is a shortcut for
   * calling {@link #getStatus()} and then
   * {@link RequestStatus#setPhaseComplete} to <code>true</code>.
   */
  void completed();

  boolean isComplete();

  /**
   * Sets the <code>ManagedObject</code> that is determined as the target object
   * of this sub-request by the agent framework. For SET requests the target
   * managed object is locked and referenced here to make sure that all locks
   * are released when a request is answered. In addition, SET requests are
   * processed in multiple phases and referencing the target managed objects
   * increases performance.
   *
   * @param managedObject
   *    the <code>ManagedObject</code> responsible for processing this sub-
   *    request.
   */
  void setTargetMO(ManagedObject managedObject);

  /**
   * Gets the <code>ManagedObject</code> that is responsible for processing
   * this sub-request.
   *
   * @return
   *    <code>ManagedObject</code> instance.
   */
  ManagedObject getTargetMO();
}
