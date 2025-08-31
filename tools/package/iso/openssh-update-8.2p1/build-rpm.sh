#/bin/sh

TARGET_NAME=openssh-update
TARGET_VERSION=8.2p1

export OUT=${1:-/tmp}

echo "#####################"
echo ""
echo "build $TARGET_NAME-$TARGET_VERSION.rpm"
echo ""
echo "#####################"

[ -f /usr/bin/rpmbuild ] || (echo "rpmbuild not found" && exit 1)



cur_path="$(cd "$(dirname "$0")" && pwd)"

RPM_ROOT=/tmp/$TARGET_NAME-$TARGET_VERSION-build-rpm

/bin/rm -rf $RPM_ROOT

mkdir -p $RPM_ROOT/{BUILD,RPMS,SOURCES/$TARGET_NAME-$TARGET_VERSION/root/$TARGET_NAME-$TARGET_VERSION,SPECS,SRPMS}


/bin/cp $cur_path/$TARGET_NAME.spec $RPM_ROOT/SPECS/
sed -i'' -E "s/@RPM_VERSION/$TARGET_VERSION/g" $RPM_ROOT/SPECS/$TARGET_NAME.spec


/bin/cp -rf $cur_path/files/* $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/root/$TARGET_NAME-$TARGET_VERSION

cd $RPM_ROOT/SOURCES
COPYFILE_DISABLE=1 tar czf $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION.tar.gz $TARGET_NAME-$TARGET_VERSION

rpmbuild --define "_topdir $RPM_ROOT" -bb $RPM_ROOT/SPECS/$TARGET_NAME.spec

    
echo "#####################"
echo ""
echo "cp $RPM_ROOT/RPMS/x86_64/$TARGET_NAME-$TARGET_VERSION-1.x86_64.rpm $OUT"
echo ""
echo "#####################"

/bin/cp -rf $RPM_ROOT/RPMS/x86_64/$TARGET_NAME-$TARGET_VERSION-1.x86_64.rpm $OUT

