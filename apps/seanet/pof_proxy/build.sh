#/bin/sh


OUTPUT=$1

echo "#####################"
echo ""
echo "build $OUTPUT"
echo ""
echo "#####################"

[ -f /usr/bin/wget ] || (echo "wget not found" && exit 1)
[ -f /usr/bin/gcc ] || (echo "gcc not found" && exit 1)

OLD_PWD=`pwd`

cur_path="$(cd "$(dirname "$0")" && pwd)"

mkdir -p /opt/seanet

echo "#####################"
echo ""
echo "build zeromq"
echo ""
echo "#####################"
rm -rf /opt/seanet/zeromq
echo "cur_path = "$cur_path
cd $cur_path
rm -rf zeromq-4.3.2

if [ ! -f "${cur_path}/zeromq-4.3.2.tar.gz" ] ; then
	wget http://192.168.9.189/repository/cache/zeromq-4.3.2.tar.gz
fi

tar zxf zeromq-4.3.2.tar.gz
cd zeromq-4.3.2
./configure --prefix=/opt/seanet/zeromq
make;make install


add_ld=`cat /etc/ld.so.conf|grep zeromq|awk '{print $1}'` 
if [[ $add_ld = "" ]];then
	sed -i '$a\/opt/seanet/zeromq/lib' /etc/ld.so.conf	
fi
/usr/sbin/ldconfig

echo "#####################"
echo ""
echo "build nginx"
echo ""
echo "#####################"
rm -rf /opt/seanet/nginx
echo "cur_path = "$cur_path
cd $cur_path
rm -rf nginx-1.19.1

if [ ! -f "${cur_path}/nginx-1.19.1.tar.gz" ] ; then
	wget http://192.168.9.189/repository/cache/nginx-1.19.1.tar.gz
fi

#--without-http_rewrite_module --with-stream --with-stream_ssl_module

tar zxf nginx-1.19.1.tar.gz
cd nginx-1.19.1
./configure --prefix=/opt/seanet/nginx --without-http_rewrite_module --without-http_gzip_module --with-stream --add-module=${cur_path}
make;make install

cp ${cur_path}/nginx.conf /opt/seanet/nginx/conf

#back to $ROOT
cd $OLD_PWD

tar czf $OUTPUT /opt/seanet/zeromq /opt/seanet/nginx



