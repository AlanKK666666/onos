/*_############################################################################
  _## 
  _##  SNMP4J-Agent - DefaultMOScope.java  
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

import org.snmp4j.smi.OID;

public class DefaultMOScope implements MOScope {

  protected OID lowerBound;
  protected OID upperBound;
  protected boolean lowerIncluded;
  protected boolean upperIncluded;

  public DefaultMOScope(OID lowerBound, boolean lowerIncluded,
                        OID upperBound, boolean upperIncluded) {
    this.lowerBound = lowerBound;
    this.upperBound = upperBound;
    this.lowerIncluded = lowerIncluded;
    this.upperIncluded = upperIncluded;
  }

  public DefaultMOScope(MOScope other) {
    this.lowerBound = other.getLowerBound();
    this.upperBound = other.getUpperBound();
    this.lowerIncluded = other.isLowerIncluded();
    this.upperIncluded = other.isUpperIncluded();
  }

  public OID getLowerBound() {
    return lowerBound;
  }

  public OID getUpperBound() {
    return upperBound;
  }

  public boolean isLowerIncluded() {
    return lowerIncluded;
  }

  public boolean isUpperIncluded() {
    return upperIncluded;
  }

  public boolean isCovered(MOScope other) {
    return covers(this, other);
  }

  public boolean isOverlapping(MOScope other) {
    return overlaps(this, other);
  }

  public void setLowerBound(OID lowerBound) {
    this.lowerBound = lowerBound;
  }
  public void setLowerIncluded(boolean lowerIncluded) {
    this.lowerIncluded = lowerIncluded;
  }
  public void setUpperBound(OID upperBound) {
    this.upperBound = upperBound;
  }
  public void setUpperIncluded(boolean upperIncluded) {
    this.upperIncluded = upperIncluded;
  }

  public boolean equals(Object obj) {
    if (obj instanceof MOContextScope) {
      MOContextScope other = (MOContextScope)obj;
      return (lowerBound.equals(other.getLowerBound()) &&
              (((upperBound == null) && (other.getUpperBound() == null)) ||
               (upperBound.equals(other.getUpperBound()))) &&
              (lowerIncluded == other.isLowerIncluded()) &&
              (upperIncluded == other.isUpperIncluded()));
    }
    return false;
  }

  public int hashCode() {
    return lowerBound.hashCode();
  }

  public static boolean covers(MOScope scope, MOScope covered) {
    int lowerResult = scope.getLowerBound().compareTo(covered.getLowerBound());
    if ((lowerResult < 0) ||
        ((lowerResult == 0) && (scope.isLowerIncluded()))) {
      if (scope.getUpperBound() == null) {
        return true;
      }
      int upperResult = scope.getUpperBound().compareTo(covered.getLowerBound());
      if ((upperResult > 0) ||
          ((upperResult == 0) && (scope.isUpperIncluded()) &&
           (covered.isLowerIncluded()))) {
        return true;
      }
    }
    return false;
  }

  public static boolean overlaps(MOScope scope, MOScope intersected) {
    OID iUpper = intersected.getUpperBound();
    if (iUpper == null) {
      if (scope.getUpperBound() == null) {
        return true;
      }
      int upperResult =
          scope.getUpperBound().compareTo(intersected.getLowerBound());
      return ((upperResult > 0) ||
              ((upperResult == 0) &&
               (scope.isUpperIncluded() && intersected.isLowerIncluded())));
    }
    int lowerResult = scope.getLowerBound().compareTo(iUpper);
    int upperResult = 1;
    if (scope.getUpperBound() != null) {
      upperResult = scope.getUpperBound().compareTo(intersected.getLowerBound());
    }
    if ((lowerResult == 0) &&
        (scope.isLowerIncluded()) && (intersected.isUpperIncluded())) {
      return true;
    }
    if ((upperResult == 0) &&
        (scope.isUpperIncluded()) && (intersected.isLowerIncluded())) {
      return true;
    }
    return (lowerResult < 0) && (upperResult > 0);
  }


}
