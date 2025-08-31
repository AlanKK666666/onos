/*_############################################################################
  _## 
  _##  SNMP4J-Agent - MOTable.java  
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

import org.snmp4j.agent.MOScope;
import org.snmp4j.agent.ManagedObject;
import org.snmp4j.smi.OID;
import org.snmp4j.smi.Variable;

public interface MOTable extends ManagedObject {

  /**
   * Finds the object identifier of the first object instance in the specified
   * range.
   * @param range
   *    a <code>MOScope</code> specifying the search range.
   * @return
   *    the OID of the lexicographic first instance in the search range or
   *    <code>null</code> if no such instance exists.
   */
  OID find(MOScope range);

  /**
   * Returns the zero based column index for the specified column
   * sub-identifier.
   * @param id
   *    a column sub-identifier (normally one based) as defined in the MIB
   *    specification.
   * @return
   *    a value greater or equal to zero denoting the column index
   *    of the column associated with <code>id</code>. The column index
   *    points into the column array returned by {@link #getColumns}.
   *    A value less than zero indicates that such a column does not exists
   *    currently but could be inserted at the <code>(-n)-1</code> position
   *    if <code>n</code> is the returned value.
   */
  int getColumnIndex(int id);

  MOColumn[] getColumns();

  MOColumn getColumn(int index);

  /**
   * Returns a <code>MOTableCellInfo</code> instance for the supplied
   * cell OID. The returned object contains the index, column index, and
   * column ID of the specified cell, if available.
   * @param oid
   *    cell instance OID.
   * @return
   *    a <code>MOTableCellInfo</code> instance with the index, column index
   *    and column ID of the specified cell if available.
   */
  MOTableCellInfo getCellInfo(OID oid);

  /**
   * Returns the number of columns in this table.
   * @return
   *    the column count.
   */
  int getColumnCount();

  MOTableIndex getIndexDef();

  MOTableModel getModel();

  OID getOID();

  Variable getValue(OID cellOID);

  Variable getValue(OID index, int col);

  void addMOChangeListener(MOChangeListener l);

  void removeMOChangeListener(MOChangeListener l);

  void addMOTableRowListener(MOTableRowListener l);

  void removeMOTableRowListener(MOTableRowListener l);

  /**
   * Creates a new row for this table with the supplied index and initial
   * values. If one of the {@link MOTableRowListener} deny the row creation
   * attempt then <code>null</code> will be returned.
   * @param index
   *    the index OID of the new row.
   * @param initialValues
   *    the initial values that should be assigned to the new row.
   * @return
   *    the created <code>MOTableRow</code> instance or <code>null</code> if
   *    the row cannot be created.
   */
  MOTableRow createRow(OID index, Variable[] initialValues);

  /**
   * Adds the supplied row to the underlying table model and fires the
   * appropriate {@link MOTableRowEvent}. Since this method is typically
   * called during the commit phase of a SET request that creates a table,
   * it should be avoided to return an error here. Instead error checking
   * should be placed in the
   * @param row
   *    the <code>MOTableRow</code> to add.
   * @return
   *    <code>true</code> if the row has been added or <code>false</code>
   *    if it could not be added.
   */
  boolean addRow(MOTableRow row);

  /**
   * Removes the row with the specified index and returns it if the operation
   * was successful.
   * @param index
   *    the index OID of the row to remove.
   * @return
   *    the removed row or <code>null</code> if the row cannot be found or
   *    cannot be removed.
   */
  MOTableRow removeRow(OID index);
}
