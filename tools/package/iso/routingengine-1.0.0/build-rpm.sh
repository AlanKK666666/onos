#/bin/sh

SOURCE=basic.img.tar.gz
TARGET_NAME=routingengine
TARGET_VERSION=1.0.0

export OUT=${1:-/tmp}

echo "#####################"
echo ""
echo "build $TARGET_NAME-$TARGET_VERSION.rpm"
echo ""
echo "#####################"

[ -f /usr/bin/rpmbuild ] || (echo "rpmbuild not found" && exit 1)
[ -f /tmp/${SOURCE} ] || (echo "${SOURCE} not found" && exit 1)

OLD_PWD=`pwd`

cur_path="$(cd "$(dirname "$0")" && pwd)"

RPM_ROOT=/tmp/$TARGET_NAME-$TARGET_VERSION-build-rpm

/bin/rm -rf $RPM_ROOT

mkdir -p $RPM_ROOT/{BUILD,RPMS,SOURCES/$TARGET_NAME-$TARGET_VERSION/home/libvirt/images,SPECS,SRPMS}

/bin/cp -rf /tmp/${SOURCE} $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/home/libvirt/images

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

cd $OLD_PWD
/bin/cp -rf $RPM_ROOT/RPMS/x86_64/$TARGET_NAME-$TARGET_VERSION-1.x86_64.rpm $OUT
/bin/cp -rf $RPM_ROOT/RPMS/x86_64/$TARGET_NAME-$TARGET_VERSION-1.x86_64.rpm /tmp/

