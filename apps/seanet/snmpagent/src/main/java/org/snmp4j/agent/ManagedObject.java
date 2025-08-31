/*_############################################################################
  _##
  _##  SNMP4J-Agent - ManagedObject.java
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

import org.snmp4j.agent.request.SubRequest;
import org.snmp4j.smi.OID;

/**
 * The <code>ManagedObject</code> interface defines the basic operations
 * for all SNMP(4J) manageable objects.
 *
 * @author Frank Fock
 * @version 1.0
 */
public interface ManagedObject {

  /**
   * Returns the scope of object identifiers this managed object manages.
   * @return
   *    the <code>MOScope</code> that defines a range (possibly also a single
   *    or none instance OID) of object IDs managed by this managed object.
   */
  MOScope getScope();

  /**
   * Finds the first object ID (OID) in the specified search range.
   * @param range
   *    the <code>MOScope</code> for the search.
   * @return
   *    the <code>OID</code> that is included in the search <code>range</code>
   *    and <code>null</code> if no such instances could be found.
   */
  OID find(MOScope range);

  /**
   * Processes a GET request and return the result in the supplied sub-request.
   *
   * @param request
   *    the <code>SubRequest</code> to process.
   */
  void get(SubRequest request);

  /**
   * Finds the successor instance for the object instance ID (OID) given
   * by the supplied sub-request and returns it within the supplied sub-request
   * object.
   *
   * @param request
   *    the <code>SubRequest</code> to process.
   * @return
   *    <code>true</code> if the search request found an appropriate instance,
   *    <code>false</code> otherwise.
   */
  boolean next(SubRequest request);

  void prepare(SubRequest request);

  void commit(SubRequest request);

  void undo(SubRequest request);

  void cleanup(SubRequest request);

}
