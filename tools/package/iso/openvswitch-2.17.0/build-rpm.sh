#/bin/sh

TARGET_NAME=openvswitch
TARGET_VERSION=2.17.0


export OUT=${1:-/tmp}

echo "#####################"
echo ""
echo "build $TARGET_NAME-$TARGET_VERSION.rpm"
echo ""
echo "#####################"

[ -f /usr/bin/rpmbuild ] || (echo "rpmbuild not found" && exit 1)
[ -f /usr/bin/patch ] || (echo "patch not found" && exit 1)



cur_path="$(cd "$(dirname "$0")" && pwd)"

RPM_ROOT=/tmp/$TARGET_NAME-$TARGET_VERSION-build-rpm

/bin/rm -rf $RPM_ROOT

mkdir -p $RPM_ROOT/{BUILD,RPMS,SOURCES/$TARGET_NAME-$TARGET_VERSION/{usr/local,usr/local/openvswitch/modules,usr/local/etc,etc/init.d,etc/systemd/system},SPECS,SRPMS}

BUILD_ROOT=$RPM_ROOT/SOURCES/tmp
mkdir -p $BUILD_ROOT
\cp $cur_path/src/$TARGET_NAME-$TARGET_VERSION.tar.gz $BUILD_ROOT


cd $BUILD_ROOT
tar xzf $TARGET_NAME-$TARGET_VERSION.tar.gz
cd $TARGET_NAME-$TARGET_VERSION

#patch
patch -p1 < $cur_path/src/$TARGET_NAME.patch

./boot.sh
./configure -with-linux=/lib/modules/$(uname -r)/build --prefix=/usr/local
make -j `nproc`
make DESTDIR=$RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION install 

\cp datapath/linux/*.ko $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/openvswitch/modules/


/bin/cp -rf $cur_path/files/ovs $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/etc/init.d
/bin/cp -rf $cur_path/files/ovs.service $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/etc/systemd/system

/bin/cp $cur_path/$TARGET_NAME.spec $RPM_ROOT/SPECS/
sed -i'' -E "s/@RPM_VERSION/$TARGET_VERSION/g" $RPM_ROOT/SPECS/$TARGET_NAME.spec



cd $RPM_ROOT/SOURCES
COPYFILE_DISABLE=1 tar czf $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION.tar.gz $TARGET_NAME-$TARGET_VERSION

rpmbuild --define "_topdir $RPM_ROOT" -bb $RPM_ROOT/SPECS/$TARGET_NAME.spec

    
echo "#####################"
echo ""
echo "cp $RPM_ROOT/RPMS/x86_64/$TARGET_NAME-$TARGET_VERSION-1.x86_64.rpm $OUT"
echo ""
echo "#####################"

/bin/cp -rf $RPM_ROOT/RPMS/x86_64/$TARGET_NAME-$TARGET_VERSION-1.x86_64.rpm $OUT

