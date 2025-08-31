/*
 * Copyright 2015-present Open Networking Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.onosproject.net.driver;

import org.onlab.osgi.DefaultServiceDirectory;
import org.onlab.osgi.ServiceDirectory;

import static com.google.common.base.MoreObjects.toStringHelper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.onosproject.app.ApplicationListener;
import org.onosproject.app.ApplicationEvent;

import org.onosproject.net.driver.DriverData;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.lang.Object;
import java.util.Objects;

/**
 * Default implementation of driver handler.
 */
public class DefaultP4DriverHandler implements DriverHandler {

    private  DriverData data;

    // Reference to service directory to provide run-time context.
    protected static ServiceDirectory serviceDirectory = new DefaultServiceDirectory();
    private Map<Class,Object> classCache = new ConcurrentHashMap<Class,Object>();
    private static Map<DriverData,DefaultP4DriverHandler> driverCache = new ConcurrentHashMap<DriverData,DefaultP4DriverHandler>();

    private ApplicationListener listener = new AppListener();

    private class AppListener implements ApplicationListener {

        @Override
        public void event(ApplicationEvent event) {
            classCache.clear();
            driverCache.clear();
        }
    }

    
    // private volatile static DefaultP4DriverHandler handler = null;
    public static DefaultP4DriverHandler getInstance(DriverData data){
    	DefaultP4DriverHandler handler = driverCache.get(data);
        if(handler == null) { 
            synchronized(DefaultP4DriverHandler.class){
                handler = driverCache.get(data);
                if(handler==null){
                   
                    handler = new DefaultP4DriverHandler(data);
                    if(handler != null){
                        driverCache.put(data,handler);
                    
                    }  	
                }        
            }         		
    	}
        return handler;
    } 

    /**
     * Creates new driver handler with the attached driver data.
     *
     * @param data driver data to attach
     */
    private DefaultP4DriverHandler(DriverData data) {
        this.data = data;
    }



    @Override
    public Driver driver() {
        return data.driver();
    }

    @Override
    public DriverData data() {
        return data;
    }

    // @Override
    // public void setData(DriverData data) {
    //     this.data = data;
    // }

    @Override
    public <T extends Behaviour> T behaviour(Class<T> behaviourClass) {
        return data.driver().createBehaviour(this, behaviourClass);
    }


    private <T> T getClassCache(Class<T> serviceClass) {
        T classId = null;
       
    	if(classCache.get(serviceClass)==null) {
            
            classId = (T)serviceDirectory.get(serviceClass);
            if(classId != null){
                classCache.put(serviceClass,(Object)classId);
                return classId;
            }
    			
    	}else {          	
    		classId = (T)classCache.get(serviceClass);
            return classId;
    	}
        return null;
    }


    @Override
    public <T> T get(Class<T> serviceClass) {

        return getClassCache(serviceClass);
    }

    @Override
    public String toString() {
        return toStringHelper(this).add("data", data).toString();
    }


    @Override
    public boolean equals(Object o) {
        if (o == this)
            return true;
        if (!(o instanceof DefaultP4DriverHandler)) {
            return false;
        }
        DefaultP4DriverHandler defaultP4DriverHandler = (DefaultP4DriverHandler) o;
        return Objects.equals(data, defaultP4DriverHandler.data);
    }

    @Override
    public int hashCode() {
        return Objects.hash(data);
    }


}
