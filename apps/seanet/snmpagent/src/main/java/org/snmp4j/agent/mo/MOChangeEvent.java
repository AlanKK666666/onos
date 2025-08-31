/*_############################################################################
  _## 
  _##  SNMP4J-Agent - MOChangeEvent.java  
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

package org.snmp4j.agent.mo;

import java.util.EventObject;

import org.snmp4j.agent.ManagedObject;
import org.snmp4j.smi.OID;
import org.snmp4j.smi.Variable;

public class MOChangeEvent extends EventObject {

  private ManagedObject changedObject;
  private OID oid;
  private int denyReason = 0;
  private Variable oldValue;
  private Variable newValue;

  public MOChangeEvent(Object source, ManagedObject changedObject,
                       OID oid, Variable oldValue, Variable newValue) {
    super(source);
    this.changedObject = changedObject;
    this.oid = oid;
    this.oldValue = oldValue;
    this.newValue = newValue;
  }

  public ManagedObject getChangedObject() {
    return changedObject;
  }

  public OID getOID() {
    return oid;
  }

  public void setDenyReason(int denyReason) {
    this.denyReason = denyReason;
  }

  public void setOldValue(Variable oldValue) {
    this.oldValue = oldValue;
  }

  public void setNewValue(Variable newValue) {
    this.newValue = newValue;
  }

  public int getDenyReason() {
    return denyReason;
  }

  public Variable getOldValue() {
    return oldValue;
  }

  public Variable getNewValue() {
    return newValue;
  }
}
