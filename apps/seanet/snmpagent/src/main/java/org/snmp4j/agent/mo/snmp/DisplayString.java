/*_############################################################################
  _## 
  _##  SNMP4J-Agent - DisplayString.java  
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

import org.snmp4j.agent.MOAccess;
import org.snmp4j.agent.mo.MOMutableColumn;
import org.snmp4j.agent.mo.MOScalar;
import org.snmp4j.agent.mo.MOValueValidationEvent;
import org.snmp4j.agent.mo.MOValueValidationListener;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.smi.OID;
import org.snmp4j.smi.OctetString;
import org.snmp4j.smi.SMIConstants;
import org.snmp4j.smi.Variable;

/**
 * The <code>DisplayString</code> class implements the DisplayString textual
 * convention as defined by the SNMPv2-TC MIB specification.
 *
 * @author Frank Fock
 * @version 1.0
 */
public class DisplayString extends MOMutableColumn {

  private int minSize = 0;
  private int maxSize = 255;

  public DisplayString(int columnID,
                       MOAccess access,
                       Variable defaultValue,
                       boolean mutableInService) {
    super(columnID, SMIConstants.SYNTAX_OCTET_STRING,
          access, defaultValue, mutableInService);
  }

  public DisplayString(int columnID,
                       MOAccess access,
                       Variable defaultValue,
                       boolean mutableInService, int minSize, int maxSize) {
    super(columnID, SMIConstants.SYNTAX_OCTET_STRING,
          access, defaultValue, mutableInService);
    this.minSize = minSize;
    this.maxSize = maxSize;
  }

  public synchronized int validate(Variable newValue, Variable oldValue) {
    int status = super.validate(newValue, oldValue);
    if (status == SnmpConstants.SNMP_ERROR_SUCCESS) {
      status = validateDisplayString(newValue, minSize, maxSize);
    }
    return status;
  }


  public static MOScalar createMOScalar(OID oid,
                                        MOAccess access,
                                        OctetString value,
                                        int minSize, int maxSize) {
    MOScalar scalar = new MOScalar(oid, access, value);
    scalar.addMOValueValidationListener(new DisplayStringValidation(minSize,
        maxSize));
    return scalar;
  }

  public static MOScalar createMOScalar(OID oid,
                                        MOAccess access,
                                        OctetString value) {
    return createMOScalar(oid, access, value, 0, 255);
  }

  public static int validateDisplayString(Variable displayString,
                                          int minSize, int maxSize) {
    if (displayString instanceof OctetString) {
      OctetString os = (OctetString)displayString;
      if ((os.length() < minSize) || (os .length() > maxSize)) {
        return SnmpConstants.SNMP_ERROR_WRONG_LENGTH;
      }
      for (int i=0; i<os.length(); i++) {
        if (os.get(i) < 0) {
          return SnmpConstants.SNMP_ERROR_BAD_VALUE;
        }
        if (os.get(i) == '\r') {
          if (i+1 == os.length()) {
            return SnmpConstants.SNMP_ERROR_BAD_VALUE;
          }
          else if ((os.get(i+1) != 0) && (os.get(i+1) != '\n')) {
            return SnmpConstants.SNMP_ERROR_BAD_VALUE;
          }
        }
      }
      return SnmpConstants.SNMP_ERROR_SUCCESS;
    }
    else {
      return SnmpConstants.SNMP_ERROR_WRONG_TYPE;
    }
  }

  /**
   * The <code>DisplayStringValidation</code> can be used to validate the
   * contents of <code>OctetString</code> variables that follow the
   * DisplayString TC rules.
   *
   * @author Frank Fock
   * @version 1.0
   */
  public static class DisplayStringValidation
      implements MOValueValidationListener
  {
    private int minSize = 0;
    private int maxSize = 255;

    public DisplayStringValidation() {
    }

    public DisplayStringValidation(int minSize, int maxSize) {
      this.maxSize = maxSize;
      this.minSize = minSize;
    }

    public void validate(MOValueValidationEvent validationEvent) {
      Variable newValue = validationEvent.getNewValue();
      int status =
          DisplayString.validateDisplayString(newValue, minSize, maxSize);
      validationEvent.setValidationStatus(status);
    }
  }

}
