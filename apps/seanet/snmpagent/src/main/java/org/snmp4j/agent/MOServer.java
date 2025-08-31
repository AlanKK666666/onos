/*_############################################################################
  _##
  _##  SNMP4J-Agent - MOServer.java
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

import java.util.Iterator;

import org.snmp4j.smi.OctetString;

/**
 * @author Frank Fock
 * @version 1.0
 */
public interface MOServer {

  void addContext(OctetString context);

  void removeContext(OctetString context);

  void register(ManagedObject mo, OctetString context)
      throws DuplicateRegistrationException;

  void unregister(ManagedObject mo, OctetString context);

  /**
   * Lookups the first (lexicogrphically ordered) managed object that matches
   * the supplied query.
   * @param query
   *    a <code>MOQuery</code> instance.
   * @return
   *    the <code>ManagedObject</code> that matches the query and
   *    <code>null</code> if no such object exists.
   */
  ManagedObject lookup(MOQuery query);

  /**
   * Returns an <code>Iterator</code> over the content of this server.
   * @return
   *    the <code>Iterator</code>.
   */
  Iterator iterator();

  void lock(Object owner, ManagedObject managedObject);

  void unlock(Object owner, ManagedObject managedObject);

  OctetString[] getContexts();

  boolean isContextSupported(OctetString context);
}
