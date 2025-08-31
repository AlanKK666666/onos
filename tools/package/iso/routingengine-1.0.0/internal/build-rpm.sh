#/bin/sh

TARGET_NAME=routingengineinternal
TARGET_VERSION=1.0.0

export OUT=${1:-/tmp}

#yum install libcurl-devel

echo "#####################"
echo ""
echo "build $TARGET_NAME-$TARGET_VERSION.rpm"
echo ""
echo "#####################"


[ -f /usr/bin/rpmbuild ] || (echo "rpmbuild not found" && exit 1)

OLD_PWD=`pwd`

cur_path="$(cd "$(dirname "$0")" && pwd)"

RPM_ROOT=/tmp/$TARGET_NAME-$TARGET_VERSION-build-rpm

/bin/rm -rf $RPM_ROOT

mkdir -p $RPM_ROOT/{BUILD,RPMS,SOURCES/$TARGET_NAME-$TARGET_VERSION/{etc/init.d,etc/systemd/system,usr/local/bin,usr/lib,usr/lib64,usr/local/bin,usr/local/include},SPECS,SRPMS}

/bin/cp -rf $cur_path/files/FPMServer $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/etc/init.d
/bin/cp -rf $cur_path/files/FPMServer.service $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/etc/systemd/system
/bin/cp -rf $cur_path/files/RoutingEngineServer $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/etc/init.d
/bin/cp -rf $cur_path/files/RoutingEngineServer.service $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/etc/systemd/system

/bin/cp $cur_path/$TARGET_NAME.spec $RPM_ROOT/SPECS/
sed -i'' -E "s/@RPM_VERSION/$TARGET_VERSION/g" $RPM_ROOT/SPECS/$TARGET_NAME.spec

/bin/cp -rf $cur_path/files/usr $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION
/bin/cp -rf $cur_path/files/etc $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION

/bin/cp -rf $cur_path/../../../../../apps/seanet/routing-engine-agent/RoutingEngineServer.py $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/bin

cd $cur_path/../../../../../apps/seanet/routing-engine-agent/FPMServer
export FRR_INCLUDE_DIR=$RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/include/
export FRR_LIB_DIR=$RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/lib/frr/
make clean && make

/bin/cp -rf FPMServer $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/bin



cd $RPM_ROOT/SOURCES
COPYFILE_DISABLE=1 tar czf $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION.tar.gz $TARGET_NAME-$TARGET_VERSION



rpmbuild --define "_topdir $RPM_ROOT" -bb $RPM_ROOT/SPECS/$TARGET_NAME.spec

    
echo "#####################"
echo ""
echo "cp $RPM_ROOT/RPMS/x86_64/$TARGET_NAME-$TARGET_VERSION-1.x86_64.rpm $OUT"
echo ""
echo "#####################"

cd $OLD_PWD
/bin/cp -rf $RPM_ROOT/RPMS/x86_64/$TARGET_NAME-$TARGET_VERSION-1.x86_64.rpm $OUT
/bin/cp -rf $RPM_ROOT/RPMS/x86_64/$TARGET_NAME-$TARGET_VERSION-1.x86_64.rpm /tmp/

