# srcPath
/home/devops/gitlab/controller/bazel-bin/onos-2.7.0/apache-karaf-4.2.9/system

# targetPath
/home/fany/localrepo/repo

# all copy
/bin/cp  -rf /home/devops/gitlab/controller/bazel-bin/onos-2.7.0/apache-karaf-4.2.9/system/* /home/fany/localrepo/repo/

chmod -R 777 /home/fany/localrepo/repo/*
mvn install:install-file -Dfile=/home/devops/gitlab/controller/bazel-bin/onos-2.7.0/apache-karaf-4.2.9/system/org/onosproject/onos-api/2.7.0/onos-api-2.7.0.jar -DgroupId=org.onosproject -DartifactId=onos-api -Dversion=2.7.0 -Dpackaging=jar
mvn install:install-file -Dfile=/home/devops/gitlab/controller/bazel-bin/onos-2.7.0/apache-karaf-4.2.9/system/org/onosproject/onos-cli/2.7.0/onos-cli-2.7.0.jar -DgroupId=org.onosproject -DartifactId=onos-cli -Dversion=2.7.0 -Dpackaging=jar
mvn install:install-file -Dfile=/home/devops/gitlab/controller/bazel-bin/onos-2.7.0/apache-karaf-4.2.9/system/org/onosproject/onos-app-common-util/2.7.0/onos-app-common-util-2.7.0.jar -DgroupId=org.onosproject -DartifactId=onos-app-common-util -Dversion=2.7.0 -Dpackaging=jar
mvn install:install-file -Dfile=/home/devops/gitlab/controller/bazel-bin/onos-2.7.0/apache-karaf-4.2.9/system/org/onosproject/seanet-utils/2.7.0/seanet-utils-2.7.0.jar -DgroupId=org.onosproject -DartifactId=seanet-utils -Dversion=2.7.0 -Dpackaging=jar
