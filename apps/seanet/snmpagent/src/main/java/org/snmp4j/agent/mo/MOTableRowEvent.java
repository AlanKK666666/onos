/*_############################################################################
  _## 
  _##  SNMP4J-Agent - MOTableRowEvent.java  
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

import org.snmp4j.mp.SnmpConstants;

public class MOTableRowEvent extends EventObject {

  public static final int CHANGE = 0;
  public static final int CREATE = 1;
  public static final int ADD    = 2;
  public static final int DELETE = 3;

  public static final int UPDATED = 4;


  private MOTable table;
  private MOTableRow row;
  private MOTableRow preparedChanges;
  private int type;
  private int vetoStatus = SnmpConstants.SNMP_ERROR_SUCCESS;
  private int vetoColumn = -1;

  public MOTableRowEvent(Object source,
                         MOTable table, MOTableRow row,
                         int type) {
    super(source);
    this.table = table;
    this.row = row;
    this.type = type;
  }

  public MOTableRowEvent(Object source,
                         MOTable table,
                         MOTableRow row,
                         MOTableRow preparedChanges,
                         int type) {
    super(source);
    this.table = table;
    this.row = row;
    this.preparedChanges = preparedChanges;
    this.type = type;
  }

  public MOTableRow getRow() {
    return row;
  }

  public MOTable getTable() {
    return table;
  }

  public int getType() {
    return type;
  }

  public int getVetoStatus() {
    return vetoStatus;
  }

  public MOTableRow getPreparedChanges() {
    return preparedChanges;
  }

  public int getVetoColumn() {
    return vetoColumn;
  }

  public void setVetoStatus(int denyReason) {
    this.vetoStatus = denyReason;
  }

  public void setVetoColumn(int vetoColumn) {
    this.vetoColumn = vetoColumn;
  }
}
