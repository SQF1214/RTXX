#FROM 467410558629.dkr.ecr.us-east-1.amazonaws.com/gy-ap-pdp/alpine-oraclejre8:slim
FROM frolvlad/alpine-oraclejre8:slim

ENV JAVA_OPTS=""
ENV JAVA_DEBUG_OPTS=""

WORKDIR /opt/xiot-v2/jars
RUN ln -fs /usr/share/zoneinfo/Asia/Shanghai /etc/localtime
RUN apk update && apk add curl && apk add jq
RUN addgroup -S nonroot \
    && adduser -S nonroot -G nonroot
RUN chown -R nonroot.nonroot /opt/xiot-v2/jars
USER nonroot 
COPY ./docker/bootstrap.yml ./config/
COPY ./target/*.jar .

ENTRYPOINT ["sh", "-c", "export PRIVATE_IP=$(curl -s ${ECS_CONTAINER_METADATA_URI_V4}/task | jq -r '.Containers[0].Networks[0].IPv4Addresses[0]') && exec java $JAVA_OPTS $JAVA_DEBUG_OPTS -Dfile.encoding=utf-8 -jar ./*.jar --spring.profiles.active=pre"]