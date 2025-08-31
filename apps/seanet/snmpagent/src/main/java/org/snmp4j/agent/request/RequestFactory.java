/*_############################################################################
  _##
  _##  SNMP4J-Agent - RequestFactory.java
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

package org.snmp4j.agent.request;

import java.util.EventObject;

import org.snmp4j.CommandResponderEvent;

/**
 *
 * @author Frank Fock
 * @version 1.0
 */
public interface RequestFactory {

  /**
   * Creates a <code>Request</code> from a <code>CommandResponderEvent</code>
   * responder event.
   * @param initiatingEvent
   *    the initiating event instance, which is a
   *    {@link CommandResponderEvent} instance for SNMP4J by default.
   * @return Request
   */
  Request createRequest(EventObject initiatingEvent);

}
