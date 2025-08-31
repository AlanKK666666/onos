#!/bin/bash
export SEANET_HOME=/opt/onos
cd $SEANET_HOME/apache-karaf-4.2.9/data/
rm -rf !(cache)
cd /root/
rm $SEANET_HOME/apache-karaf-4.2.9/instances -Rf
rm $SEANET_HOME/apache-karaf-4.2.9/lock -Rf
rm $SEANET_HOME/apache-karaf-4.2.9/karaf.pid -Rf