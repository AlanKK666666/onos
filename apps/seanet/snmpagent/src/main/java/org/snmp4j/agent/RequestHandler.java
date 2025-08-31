/*_############################################################################
  _##
  _##  SNMP4J-Agent - RequestHandler.java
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

import org.snmp4j.agent.request.Request;

/**
 * @author Frank Fock
 * @version 1.0
 */
public interface RequestHandler {

  boolean isSupported(int pduType);

  void processPdu(Request request, MOServer server);

}
