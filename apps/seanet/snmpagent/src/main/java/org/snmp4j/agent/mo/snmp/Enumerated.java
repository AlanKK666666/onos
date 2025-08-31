/*_############################################################################
  _## 
  _##  SNMP4J-Agent - Enumerated.java  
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

import java.util.Arrays;

import org.snmp4j.agent.MOAccess;
import org.snmp4j.agent.mo.MOMutableColumn;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.smi.Integer32;
import org.snmp4j.smi.SMIConstants;
import org.snmp4j.smi.Variable;

public class Enumerated extends MOMutableColumn {

  private int[] allowedValues;

  public Enumerated(int columnID,
                    MOAccess access,
                    Integer32 defaultValue,
                    boolean mutableInService,
                    int[] allowedValues) {
    super(columnID, SMIConstants.SYNTAX_INTEGER,
          access, defaultValue, mutableInService);
    this.allowedValues = allowedValues;
  }

  public synchronized int validate(Variable newValue, Variable oldValue) {
    int result = super.validate(newValue, oldValue);
    if (result == SnmpConstants.SNMP_ERROR_SUCCESS) {
      if (Arrays.binarySearch(allowedValues,
                              ((Integer32)newValue).getValue()) < 0) {
        return SnmpConstants.SNMP_ERROR_BAD_VALUE;
      }
    }
    return result;
  }

}
