/*_############################################################################
  _## 
  _##  SNMP4J-Agent - MOTableIndex.java  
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

import org.snmp4j.smi.Gauge32;
import org.snmp4j.smi.Integer32;
import org.snmp4j.smi.IpAddress;
import org.snmp4j.smi.OID;
import org.snmp4j.smi.OctetString;
import org.snmp4j.smi.SMIConstants;
import org.snmp4j.smi.TimeTicks;
import org.snmp4j.smi.Variable;


public class MOTableIndex {

  public static final int MAX_INDEX_OID_LENGTH = 127;


  private MOTableSubIndex[] subindexes;
  private boolean impliedLength = false;

  public MOTableIndex(MOTableSubIndex[] subIndexes) {
    this.subindexes = subIndexes;
  }

  public MOTableIndex(MOTableSubIndex[] subIndexes, boolean impliedLength) {
    this(subIndexes);
    this.impliedLength = impliedLength;
  }

  public MOTableSubIndex getIndex(int index) {
    return this.subindexes[index];
  }

  public boolean isImpliedLength() {
    return impliedLength;
  }

  public int size() {
    return subindexes.length;
  }

  private static boolean checkIndexBytes(OID index, long start, long end) {
    if ((start < 0) || (start > MOTableIndex.MAX_INDEX_OID_LENGTH) ||
        (end < 0) || (end > MOTableIndex.MAX_INDEX_OID_LENGTH)) {
      return false;
    }
    for (int i=(int)start; ((i<index.size()) && (i<end)); i++) {
      if (index.getUnsigned(i) > 255) {
        return false;
      }
    }
    return true;
  }

  private static boolean isStringSyntax(int smiSyntax) {
    switch (smiSyntax) {
      case SMIConstants.SYNTAX_OCTET_STRING:
      case SMIConstants.SYNTAX_IPADDRESS:
      case SMIConstants.SYNTAX_OPAQUE: {
        return true;
      }
    }
    return false;
  }

  /**
   * Checks whether an index OID is a valid index for this index definition
   * or not.
   * @param index
   *    an OID (possibly zero length).
   * @return
   *    <code>true</code> if the index is valid or <code>false</code> otherwise.
   */
  public boolean isValidIndex(OID index) {
    if (index.size() > MOTableIndex.MAX_INDEX_OID_LENGTH) {
      return false;
    }
    int l = 0;
    int i;
    for (i=0; ((i<size()) && (l < index.size())); i++) {
      MOTableSubIndex subIndex = getIndex(i);
      if ((i+1 == size()) && (isImpliedLength())) {
        int type = subIndex.getSmiSyntax();
        switch (type) {
          case SMIConstants.SYNTAX_OCTET_STRING:
          case SMIConstants.SYNTAX_IPADDRESS:
            if (!checkIndexBytes(index, l, index.size()))  {
              return false;
            }
            break;
        }
        return true;
      }
      else if ((subIndex.getMinLength() != subIndex.getMaxLength())) {
        if (index.size() < index.get(l)+1) {
          return false;
        }
        if ((index.get(l) < subIndex.getMinLength()) ||
            (index.get(l) > subIndex.getMaxLength())) {
          return false;
        }
        if (isStringSyntax(subIndex.getSmiSyntax())) {
          if (!checkIndexBytes(index, l, l+index.getUnsigned(l)+1)) {
            return false;
          }
        }
        l += index.getUnsigned(l)+1;
      }
      else {
        if (isStringSyntax(subIndex.getSmiSyntax())) {
          if (!checkIndexBytes(index, l, l+subIndex.getMaxLength())) {
            return false;
          }
        }
        // min == max
        l += subIndex.getMaxLength();
      }
    }
    return ((index.size() == l) && (i >= size()));
  }

  private static byte[] getBytes(OID oid) {
    byte[] b = new byte[oid.size()];
    for (int i=0; i<b.length; i++) {
      b[i] = (byte) (oid.get(i) & 0xFF);
    }
    return b;
  }

  private static Variable getIndexVariable(MOTableSubIndex subIndexDef,
                                           OID subIndex,
                                           boolean impliedLength) {
    switch (subIndexDef.getSmiSyntax()) {
      case SMIConstants.SYNTAX_OCTET_STRING: {
        if ((impliedLength) ||
            (subIndexDef.getMinLength() == subIndexDef.getMaxLength())) {
          OctetString s = new OctetString(getBytes(subIndex));
          return s;
        }
        OID suffix = new OID(subIndex.getValue(), 1, subIndex.size() - 1);
        return new OctetString(getBytes(suffix));
      }
      case SMIConstants.SYNTAX_OBJECT_IDENTIFIER: {
        if ((impliedLength) ||
            (subIndexDef.getMinLength() == subIndexDef.getMaxLength())) {
          return subIndex;
        }
        OID suffix = new OID(subIndex.getValue(), 1, subIndex.size() - 1);
        return suffix;
      }
      case SMIConstants.SYNTAX_UNSIGNED_INTEGER32: {
        return new Gauge32(subIndex.get(subIndex.size()-1));
      }
      case SMIConstants.SYNTAX_TIMETICKS: {
        return new TimeTicks(subIndex.get(subIndex.size()-1));
      }
      case SMIConstants.SYNTAX_INTEGER: {
        return new Integer32(subIndex.get(subIndex.size()-1));
      }
      case SMIConstants.SYNTAX_IPADDRESS: {
        return new IpAddress(subIndex.toString());
      }
/*
      case SMIConstants.SYN_NETADDRESS: {
        String id = subIndex.toString();
        return new IpAddress(id.substring(id.indexOf(".") + 1));
      }
*/
    }
    return null;
  }

  /**
   * Split a table index into an array of object IDs each representing the
   * value of its corresponding index object. For example if a table's index
   * would be defined as INDEX { ifIndex, ipAddress } and the index given
   * would be "1.127.0.0.1" the resulting array would be { "1", "127.0.0.1" }
   *
   * @param index
   *    an OID denoting a table's index value.
   * @return
   *    an array of OID instances with the same size as returned by
   *    {@link #size}. If the given index is not a valid object ID
   *    <code>null</code> is returned.
   */
  public OID[] getIndexOIDs(OID index) {
    OID[] r = new OID[size()];
    int[] ind = index.getValue();
    int pos = 0;
    for (int i = 0; i < subindexes.length; i++) {
      if ((i+1 == size()) && (isImpliedLength())) {
        r[i] = new OID(ind, pos, index.size()-pos);
        break;
      }
      else if ((subindexes[i].getMinLength() != subindexes[i].getMaxLength())) {
        r[i] = new OID(ind, pos, index.get(pos) + 1);
      }
      else {
        r[i] = new OID(index.getValue(), pos, subindexes[i].getMaxLength());
      }
      pos += r[i].size();
    }
    return r;
  }

  public Variable[] getIndexValues(OID index) {
    OID[] oids = getIndexOIDs(index);
    Variable[] values = new Variable[oids.length];
    for (int i=0; i<oids.length; i++) {
      boolean implied = ((isImpliedLength()) && (i+1 == size()));
      values[i] = getIndexVariable(subindexes[i], oids[i], implied);
    }
    return values;
  }

  public static OID createSubIndex(OctetString os) {
    return createSubIndex(os, false);
  }

  public static OID createSubIndex(OctetString os, boolean impliedLength) {
    int length = os.length();
    int[] value;
    int offset = 0;
    if (!impliedLength) {
      value = new int[length+1];
      value[offset++] = length;
    }
    else {
      value = new int[length];
    }
    for (int i=0; i<os.length(); i++) {
      value[offset+i] = os.get(i) & 0xFF;
    }
    return new OID(value);
  }

  public static OID createSubIndex(OID oid) {
    return createSubIndex(oid, false);
  }

  public static OID createSubIndex(OID oid, boolean impliedLength) {
    int length = oid.size();
    int[] value;
    int offset = 0;
    if (!impliedLength) {
      value = new int[length+1];
      value[offset++] = length;
    }
    else {
      value = new int[length];
    }
    System.arraycopy(oid.getValue(), 0, value, offset, oid.size());
    return new OID(value);
  }
}
