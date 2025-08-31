#/bin/sh

TARGET_NAME=clish
TARGET_VERSION=0.7.3
export OUT=${1:-/tmp}

echo "#####################"
echo ""
echo "build $TARGET_NAME-$TARGET_VERSION.rpm"
echo ""
echo "#####################"

[ -f /usr/bin/rpmbuild ] || (echo "rpmbuild not found" && exit 1)

install()
{
	pkg=$1
	cnt=`rpm -qa|grep $pkg|wc -l`
	if [ $cnt == 0 ];then
		yum install $pkg -y
    fi
}

install expat-devel

cur_path="$(cd "$(dirname "$0")" && pwd)"



RPM_ROOT=/tmp/$TARGET_NAME-$TARGET_VERSION-build-rpm

/bin/rm -rf $RPM_ROOT

mkdir -p $RPM_ROOT/{BUILD,RPMS,SOURCES/$TARGET_NAME-$TARGET_VERSION/{etc/clish,usr/local/bin,usr/local/lib},SPECS,SRPMS}


BUILD_ROOT=$RPM_ROOT/SOURCES/tmp
mkdir -p $BUILD_ROOT
\cp $cur_path/src/$TARGET_NAME-$TARGET_VERSION.tar.gz $BUILD_ROOT


cd $BUILD_ROOT
tar xzf $TARGET_NAME-$TARGET_VERSION.tar.gz
cd $TARGET_NAME-$TARGET_VERSION
./configure --prefix=/usr/local
make


\cp bin/.libs/clish $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/bin
\cp bin/.libs/tclish $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/bin
\cp .libs/libclish.so.0.0.0 $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib
(cd $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib && { ln -s -f libclish.so.0.0.0 libclish.so.0 || { rm -f libclish.so.0 && ln -s libclish.so.0.0.0 libclish.so.0; }; })
(cd $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib && { ln -s -f libclish.so.0.0.0 libclish.so || { rm -f libclish.so && ln -s libclish.so.0.0.0 libclish.so; }; })
\cp .libs/liblub.so.0.0.0 $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib
(cd $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib && { ln -s -f liblub.so.0.0.0 liblub.so.0 || { rm -f libclish.so.0 && ln -s liblub.so.0.0.0 liblub.so.0; }; })
(cd $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib && { ln -s -f liblub.so.0.0.0 liblub.so || { rm -f libclish.so && ln -s liblub.so.0.0.0 liblub.so; }; })
\cp .libs/libtinyrl.so.0.0.0 $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib
(cd $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib && { ln -s -f libtinyrl.so.0.0.0 libtinyrl.so.0 || { rm -f libtinyrl.so.0 && ln -s libtinyrl.so.0.0.0 libtinyrl.so.0; }; })
(cd $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib && { ln -s -f libtinyrl.so.0.0.0 libtinyrl.so || { rm -f libtinyrl.so && ln -s libtinyrl.so.0.0.0 libtinyrl.so; }; })
\cp .libs/libtinyxml.so.0.0.0 $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib
(cd $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib && { ln -s -f libtinyxml.so.0.0.0 libclish.so.0 || { rm -f libtinyxml.so.0 && ln -s libtinyxml.so.0.0.0 libtinyxml.so.0; }; })
(cd $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/usr/local/lib && { ln -s -f libtinyxml.so.0.0.0 libclish.so || { rm -f libtinyxml.so && ln -s libtinyxml.so.0.0.0 libtinyxml.so; }; })

\cp -rf $cur_path/files/etc/*  $RPM_ROOT/SOURCES/$TARGET_NAME-$TARGET_VERSION/etc/clish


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