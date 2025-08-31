package nnnmc.seanet.controller.iproute.adapter;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.ComponentInstance;

import java.util.Dictionary;
import java.util.Enumeration;

public class ComponentContextAdapter implements ComponentContext {
    private static class MockDictionary extends Dictionary {

        @Override
        public int size() {
            return 0;
        }

        @Override
        public boolean isEmpty() {
            return false;
        }

        @Override
        public Enumeration keys() {
            return null;
        }

        @Override
        public Enumeration elements() {
            return null;
        }

        @Override
        public Object get(Object key) {
            return null;
        }

        @Override
        public Object put(Object key, Object value) {
            return null;
        }

        @Override
        public Object remove(Object key) {
            return null;
        }
    }

    @Override
    public Dictionary getProperties() {
        return new ComponentContextAdapter.MockDictionary();
    }

    @Override
    public Object locateService(String name) {
        return null;
    }

    @Override
    public Object locateService(String name, ServiceReference reference) {
        return null;
    }

    @Override
    public Object[] locateServices(String name) {
        return new Object[0];
    }

    @Override
    public BundleContext getBundleContext() {
        return null;
    }

    @Override
    public Bundle getUsingBundle() {
        return null;
    }

    @Override
    public ComponentInstance getComponentInstance() {
        return null;
    }

    @Override
    public void enableComponent(String name) {

    }

    @Override
    public void disableComponent(String name) {

    }

    @Override
    public ServiceReference getServiceReference() {
        return null;
    }
}

