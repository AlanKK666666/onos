/**
 *    Copyright (c) 2008 The Board of Trustees of The Leland Stanford Junior
 *    University
 *
 *    Licensed under the Apache License, Version 2.0 (the "License"); you may
 *    not use this file except in compliance with the License. You may obtain
 *    a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 *    WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 *    License for the specific language governing permissions and limitations
 *    under the License.
 **/

package nnnmc.seanet.controller.hca.protocol;

import org.onosproject.floodlightpof.protocol.Instantiable;


import java.lang.reflect.Constructor;



/**
 * List of OpenFlow types and mappings to wire protocol value and derived
 * classes.
 *
 *
 */
public enum CtlType {
    /* Immutable messages. */
	LOGIN(0, Login.class, new LoginInstantiable()),
    EHCO(1,Echo.class, new EchoInstantiable()),
    PACKETIN(4,CtlMessage.class, new PofMessageInstantiable()),
    FLOWREMOVED(5,CtlMessage.class, new PofMessageInstantiable()),
    PACKETOUT(6,CtlMessage.class, new PofMessageInstantiable()),
    FLOWMOD(7,CtlMessage.class, new PofMessageInstantiable()),
    INSTRMOD(8,CtlMessage.class, new PofMessageInstantiable()),
	POF(9,CtlMessage.class, new PofMessageInstantiable()),
    MULTIPART_REQUEST(11,CtlMessage.class, new PofMessageInstantiable()),
    MULTIPART_REPLY(12,CtlMessage.class, new PofMessageInstantiable()),
    ADDED_OR_FAILED(13,CtlMessage.class, new PofMessageInstantiable());

    static CtlType[] mapping;

    protected Class<? extends CtlHeader> clazz;
    protected Constructor<? extends CtlHeader> constructor;
    protected Instantiable<CtlHeader> instantiable;
    protected byte type;

    /**
     * Store some information about the OpenFlow type, including wire protocol
     * type number, length, and derived class.
     *
     * @param type Wire protocol number associated with this OFType
     * @param clazz The Java class corresponding to this type of OpenFlow
     *              message
     * @param instantiator An Instantiator<ControllerHeader> implementation that creates an
     *          instance of the specified ControllerHeader
     */
    CtlType(int type, Class<? extends CtlHeader> clazz, Instantiable<CtlHeader> instantiator) {
        this.type = (byte) type;
        this.clazz = clazz;
        this.instantiable = instantiator;
        try {
            this.constructor = clazz.getConstructor(new Class[]{});
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failure getting constructor for class: " + clazz, e);
        }
        CtlType.addMapping(this.type, this);
    }

    /**
     * Adds a mapping from type value to OFType enum.
     *
     * @param i OpenFlow wire protocol type
     * @param t type
     */
    public static void addMapping(byte i, CtlType t) {
        if (mapping == null) {
            mapping = new CtlType[256];
        }
        CtlType.mapping[i] = t;
    }

    /**
     * Remove a mapping from type value to OFType enum.
     *
     * @param i OpenFlow wire protocol type
     */
    public static void removeMapping(byte i) {
        CtlType.mapping[i] = null;
    }

    /**
     * Given a wire protocol OpenFlow type number, return the OFType associated
     * with it.
     *
     * @param i wire protocol number
     * @return OFType enum type
     */

    public static CtlType valueOf(Byte i) {
        return CtlType.mapping[i];
    }

    /**
     * @return Returns the wire protocol value corresponding to this OFType
     */
    public byte getTypeValue() {
        return this.type;
    }

    /**
     * @return return the ControllerHeader subclass corresponding to this OFType
     */
    public Class<? extends CtlHeader> toClass() {
        return clazz;
    }

    /**
     * Returns the no-argument Constructor of the implementation class for
     * this OFType.
     * @return the constructor
     */
    public Constructor<? extends CtlHeader> getConstructor() {
        return constructor;
    }

    /**
     * Returns a new instance of the ControllerHeader represented by this OFType.
     * @return the new object
     */
    public CtlHeader newInstance() {
        return instantiable.instantiate();
    }

    /**
     * @return the instantiable
     */
    public Instantiable<CtlHeader> getInstantiable() {
        return instantiable;
    }

    /**
     * @param instantiable the instantiable to set
     */
    public void setInstantiable(Instantiable<CtlHeader> instantiable) {
        this.instantiable = instantiable;
    }

    public static class LoginInstantiable implements Instantiable<CtlHeader> {
        @Override
        public CtlHeader instantiate() {
            return new Login();
        } }

    public static class EchoInstantiable implements Instantiable<CtlHeader> {
        @Override
        public CtlHeader instantiate() {
            return new Echo();
        } }
    
    public static class PofMessageInstantiable implements Instantiable<CtlHeader> {
        @Override
        public CtlHeader instantiate() {
            return new CtlMessage();
        } }


}
