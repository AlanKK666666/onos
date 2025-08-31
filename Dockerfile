ARG TAG=11.0.8-11.41.23
ARG JAVA_PATH=/usr/lib/jvm/zulu11-ca-amd64
FROM azul/zulu-openjdk:${TAG}

ENV JAVA_TOOL_OPTIONS=-Dfile.encoding=UTF8
ENV ONOS_ROOT /src/onos

# timezone
ENV TZ=Asia/Shanghai
RUN cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    ; echo 'Asia/Shanghai' > /etc/timezone

#RUN mkdir -p ${ONOS_ROOT}
# Copy in the sources

COPY onos.tar.gz ${ONOS_ROOT}/

WORKDIR ${ONOS_ROOT}
RUN ls ${ONOS_ROOT}

RUN mkdir /root/onos
RUN tar -xf ${ONOS_ROOT}/onos.tar.gz -C /root/onos --strip-components=1

#RUN mkdir -p /opt/ctl_config/public
#COPY config.json /opt/ctl_config/public/

LABEL org.label-schema.name="ONOS" \
      org.label-schema.description="SDN Controller" \
      org.label-schema.usage="http://wiki.onosproject.org" \
      org.label-schema.url="http://onosproject.org" \
      org.label-scheme.vendor="Open Networking Foundation" \
      org.label-schema.schema-version="1.0" \
      maintainer="onos-dev@onosproject.org"

# Install ONOS in /root/onos
#COPY /output/ /root/onos/
WORKDIR /root/onos

# Set JAVA_HOME (by default not exported by zulu images)
ARG JAVA_PATH
ENV JAVA_HOME ${JAVA_PATH}

# Ports
# 443 - https
# 830 - NETCONF
# 6643 - pof
# 6005 - jvm debug
# 6653 - OpenFlow
# 6640 - OVSDB
# 8181 - GUI
# 8101 - ONOS CLI
# 9876 - ONOS intra-cluster communication
# 10050 - zabbix-agent
EXPOSE 8101 443 6643 6005 830 10050 9876

# Run ONOS
ENTRYPOINT ["./bin/onos-service"]
CMD ["server"]