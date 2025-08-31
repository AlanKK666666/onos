/*_############################################################################
  _## 
  _##  SNMP4J-Agent - MOTableSubIndex.java  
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

public class MOTableSubIndex {

  private int smiSyntax;
  private int minLength = 1;
  private int maxLength = 1;

  public MOTableSubIndex(int smiSyntax) {
    this.smiSyntax = smiSyntax;
  }

  public MOTableSubIndex(int smiSyntax, int minLength, int maxLength) {
    this(smiSyntax);
    this.minLength = minLength;
    this.maxLength = maxLength;
  }

  public int getSmiSyntax() {
    return smiSyntax;
  }

  public int getMinLength() {
    return minLength;
  }

  public int getMaxLength() {
    return maxLength;
  }

}
