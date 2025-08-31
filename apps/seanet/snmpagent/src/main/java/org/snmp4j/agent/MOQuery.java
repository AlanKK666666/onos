/*_############################################################################
  _## 
  _##  SNMP4J-Agent - MOQuery.java  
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

/**
 * @author Frank Fock
 * @version 1.0
 */
public interface MOQuery {

  /**
   * Gets the search range of this query.
   * @return
   *    a <code>MORange</code> instance denoting upper and lower bound
   *    of this queries scope.
   */
  MOContextScope getScope();

  /**
   * Checks whether a managed object matches the internal query criteria
   * defined by this query.
   *
   * @param managedObject
   *    the <code>ManagedObject</code> instance to check.
   * @return
   *    <code>true</code> if the <code>managedObject</code> matches the query.
   */
  boolean matchesQuery(ManagedObject managedObject);

}
