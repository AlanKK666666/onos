FROM 192.168.9.189:5001/controller3-jdk
WORKDIR /opt/seanet/hca
ENV CTLP undefine
ENV CTLIP undefine
ENV CLUP undefine
ENV CLUIP undefine
ENV CFG undefine
COPY target/onos-apps-seanet-hca-2.3.0.jar .

STOPSIGNAL SIGQUIT

CMD java -jar /opt/seanet/hca/onos-apps-seanet-hca-2.3.0.jar -CTLP $CTLP -CTL $CTLIP -CFG $CFG -CLUP $CLUP -CLU $CLUIP
