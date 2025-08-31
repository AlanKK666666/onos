/*_############################################################################
  _##
  _##  SNMP4J-Agent - DefaultMOServer.java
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

import java.util.Collections;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.SortedMap;
import java.util.TreeMap;

import org.snmp4j.log.LogAdapter;
import org.snmp4j.log.LogFactory;
import org.snmp4j.smi.OctetString;

/**
 * @author Frank Fock
 * @version 1.0
 */
public class DefaultMOServer implements MOServer {

  private static final LogAdapter logger = LogFactory.getLogger(DefaultMOServer.class);

  private Hashtable contexts;
  private SortedMap registry;
  private Hashtable lockList;


  public DefaultMOServer() {
    this.registry =
        Collections.synchronizedSortedMap(new TreeMap(new MOScopeComparator()));
    this.contexts = new Hashtable(10);
    this.lockList = new Hashtable(10);
  }

  public ManagedObject lookup(MOQuery query) {
    SortedMap scope = registry.tailMap(query);
    Iterator it = scope.keySet().iterator();
    while (it.hasNext()) {
      ManagedObject mo = (ManagedObject) it.next();
      if (logger.isDebugEnabled()) {
        logger.debug("Scanning managed object: "+
                     mo.getScope().getLowerBound()+"-"+
                     mo.getScope().getUpperBound()+" for "+
                     query);
      }
      MOScope moScope = mo.getScope();
      if ((query.getScope().isOverlapping(moScope)) &&
          (query.matchesQuery(mo))) {
        return mo;
      }
    }
    return null;
  }

  public OctetString[] getContexts() {
    return (OctetString[]) contexts.values().toArray(new OctetString[0]);
  }

  public boolean isContextSupported(OctetString context) {
    if (context == null) {
      return true;
    }
    return contexts.containsKey(context);
  }

  public SortedMap getRegistry() {
    return registry;
  }

  public void register(ManagedObject mo, OctetString context)
      throws DuplicateRegistrationException
  {
    if (context == null) {
      /**@todo Implement correct duplicate registration check*/
      if (registry.get(mo.getScope()) != null) {
        throw new DuplicateRegistrationException(mo.getScope());
      }
      registry.put(mo.getScope(), mo);
    }
    else {
      DefaultMOContextScope scope =
          new DefaultMOContextScope(context, mo.getScope());
      if (registry.get(scope) != null) {
        throw new DuplicateRegistrationException(scope);
      }
      registry.put(scope, mo);
    }
  }

  public void unregister(ManagedObject mo, OctetString context) {
    if (context == null) {
      registry.remove(mo.getScope());
    }
    else {
      registry.remove(new DefaultMOContextScope(context, mo.getScope()));
    }
  }

  public void addContext(OctetString context) {
    contexts.put(context, context);
  }

  public void removeContext(OctetString context) {
    contexts.remove(context);
  }

  public synchronized void lock(Object owner, ManagedObject managedObject) {
    Lock lock;
    do {
      lock = (Lock) lockList.get(managedObject);
      if (lock == null) {
        lockList.put(managedObject, new Lock(owner));
        if (logger.isDebugEnabled()) {
          logger.debug("Acquired lock on "+managedObject+ " for "+owner);
        }
      }
      else if (lock.getOwner() != owner) {
        try {
          if (logger.isDebugEnabled()) {
            logger.debug("Waiting for lock on "+managedObject);
          }
          wait();
        }
        catch (InterruptedException ex) {
          /**@todo logging*/
          break;
        }
      }
      else {
        lock.add();
        if (logger.isDebugEnabled()) {
          logger.debug("Added lock on "+managedObject+ " for "+owner);
        }
        return;
      }
    }
    while (lock != null);
  }

  public synchronized void unlock(Object owner, ManagedObject managedObject) {
    Lock lock = (Lock) lockList.get(managedObject);
    if (lock == null) {
      return;
    }
    if (lock.getOwner() != owner) {
      throw new IllegalStateException("Object '"+owner+
                                      "' is not owner of lock: "+lock);
    }
    if (lock.remove()) {
      lockList.remove(managedObject);
      if (logger.isDebugEnabled()) {
        logger.debug("Removed lock on "+managedObject+ " by "+owner);
      }
      notify();
    }
  }

  public Iterator iterator() {
    return getRegistry().values().iterator();
  }

  class Lock {
    private Object owner;
    private long creationTime;
    private int count = 0;

    Lock() {
      this.creationTime = System.currentTimeMillis();
      this.count = 0;
    }

    Lock(Object owner) {
      this();
      this.owner = owner;
    }

    public long getCreationTime() {
      return creationTime;
    }

    public int getCount() {
      return count;
    }

    public synchronized void add() {
      count++;
    }

    public synchronized boolean remove() {
      return (--count) <= 0;
    }

    public Object getOwner() {
      return owner;
    }
  }

}
