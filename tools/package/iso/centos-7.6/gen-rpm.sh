#/bin/sh

OUT=`pwd`/$1
ONOS_VERSION=$2
ONOS_TAR_GZ=$3

echo "#####################"
echo ""
echo "build $OUT"
echo ""
echo "#####################"

[ -f $ONOS_TAR_GZ ] || (echo "$ONOS_TAR_GZ not found" && exit 1)

[ -f /usr/bin/rpmbuild ] || (echo "rpmbuild not found" && exit 1)

OLD_PWD=`pwd`

cur_path="$(cd "$(dirname "$0")" && pwd)"

#setting rpm target dir
export ONOS_RPM_ROOT=/tmp/onos-${ONOS_VERSION}-build-rpm

/bin/rm -rf $ONOS_RPM_ROOT

mkdir -p $ONOS_RPM_ROOT/{BUILD,RPMS,SOURCES/onos-$ONOS_VERSION/{etc/init,opt/onos},SPECS,SRPMS}

/bin/cp $cur_path/../../rpm/onos.spec $ONOS_RPM_ROOT/SPECS/
sed -i'' -E "s/@ONOS_RPM_VERSION/$ONOS_VERSION/g" $ONOS_RPM_ROOT/SPECS/onos.spec


export ONOS_RPM_SOURCE=$ONOS_RPM_ROOT/SOURCES/onos-$ONOS_VERSION

tar zxf $ONOS_TAR_GZ --strip-components 1 -C $ONOS_RPM_SOURCE/opt/onos
/bin/cp $cur_path/../../init/onos.conf $ONOS_RPM_SOURCE/etc/init/


cd $ONOS_RPM_ROOT/SOURCES
COPYFILE_DISABLE=1 tar czf $ONOS_RPM_ROOT/SOURCES/onos-$ONOS_VERSION.tar.gz onos-$ONOS_VERSION

rpmbuild --define "_topdir $ONOS_RPM_ROOT" -bb $ONOS_RPM_ROOT/SPECS/onos.spec

    
echo "#####################"
echo ""
echo "cp $ONOS_RPM_ROOT/RPMS/x86_64/onos-$ONOS_VERSION-1.x86_64.rpm $OUT"
echo ""
echo "#####################"

/bin/cp -rf $ONOS_RPM_ROOT/RPMS/x86_64/onos-$ONOS_VERSION-1.x86_64.rpm $OUT
/bin/cp -rf $ONOS_RPM_ROOT/RPMS/x86_64/onos-$ONOS_VERSION-1.x86_64.rpm /tmp/

cd $OLD_PWD
