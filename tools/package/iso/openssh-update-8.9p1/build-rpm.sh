#/bin/sh

TARGET_NAME=openssh-update
TARGET_VERSION=8.9p1

TARGET_SRC=openssh-8.9p1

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

BUILD_ROOT=$RPM_ROOT/SOURCES/tmp
mkdir -p $BUILD_ROOT
\cp $cur_path/src/$TARGET_SRC.tar.gz $BUILD_ROOT


cd $BUILD_ROOT
tar xzf $TARGET_SRC.tar.gz
cd $TARGET_SRC

#sed -i 's/^#define SSH_VERSION.*/#define SSH_VERSION       \"\"/' version.h
#sed -i 's/^#define SSH_PORTABLE.*/#define SSH_PORTABLE      \"\"/' version.h

./configure --prefix=/usr --sysconfdir=/etc/ssh --with-md5-passwords --disable-etc-default-login
make -j2

/bin/cp -rf $BUILD_ROOT/$TARGET_SRC/scp $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/root/$TARGET_NAME-$TARGET_VERSION
/bin/cp -rf $BUILD_ROOT/$TARGET_SRC/sftp $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/root/$TARGET_NAME-$TARGET_VERSION
/bin/cp -rf $BUILD_ROOT/$TARGET_SRC/sftp-server $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/root/$TARGET_NAME-$TARGET_VERSION
/bin/cp -rf $BUILD_ROOT/$TARGET_SRC/ssh $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/root/$TARGET_NAME-$TARGET_VERSION
/bin/cp -rf $BUILD_ROOT/$TARGET_SRC/ssh-add $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/root/$TARGET_NAME-$TARGET_VERSION
/bin/cp -rf $BUILD_ROOT/$TARGET_SRC/ssh-agent $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/root/$TARGET_NAME-$TARGET_VERSION
/bin/cp -rf $BUILD_ROOT/$TARGET_SRC/sshd $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/root/$TARGET_NAME-$TARGET_VERSION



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

