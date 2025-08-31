/*_############################################################################
  _## 
  _##  SNMP4J-Agent - RowStatusEvent.java  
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

package org.snmp4j.agent.mo.snmp;

import java.util.EventObject;

import org.snmp4j.agent.mo.MOTable;
import org.snmp4j.agent.mo.MOTableRow;

public class RowStatusEvent extends EventObject {

  private MOTable table;
  private MOTableRow row;
  private MOTableRow changeSet;
  private int oldStatus;
  private int newStatus;
  private int denyReason;
  private boolean deniable = false;

  public RowStatusEvent(Object source,
                        MOTable table, MOTableRow row, MOTableRow changeSet,
                        int oldStatus, int newStatus) {
    super(source);
    this.table = table;
    this.row = row;
    this.changeSet = changeSet;
    this.oldStatus = oldStatus;
    this.newStatus = newStatus;
  }

  public RowStatusEvent(Object source,
                        MOTable table, MOTableRow row, MOTableRow changeSet,
                        int oldStatus, int newStatus, boolean deniable) {
    this(source, table, row, changeSet, oldStatus, newStatus);
    this.deniable = deniable;
  }

  public int getNewStatus() {
    return newStatus;
  }

  public int getOldStatus() {
    return oldStatus;
  }

  public MOTableRow getRow() {
    return row;
  }

  public MOTable getTable() {
    return table;
  }

  public int getDenyReason() {
    return denyReason;
  }

  public boolean isDeniable() {
    return deniable;
  }

  public MOTableRow getChangeSet() {
    return changeSet;
  }

  public void setDenyReason(int denyReason) {
    this.denyReason = denyReason;
  }

}
