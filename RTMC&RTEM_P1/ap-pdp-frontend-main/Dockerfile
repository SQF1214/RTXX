#FROM 467410558629.dkr.ecr.us-east-1.amazonaws.com/gy-ap-pdp/nginx:alpine
FROM nginx:alpine
RUN apk add --no-cache libcap && \
    setcap 'cap_net_bind_service=+ep' /usr/sbin/nginx
RUN ln -fs /usr/share/zoneinfo/Asia/Shanghai /etc/localtime
RUN rm -rf /etc/nginx/conf.d/default.conf && chown -R nginx:nginx /var/cache/nginx

USER nginx
COPY ./docker/nginx.conf /etc/nginx/
COPY ./docker/conf.d/ /etc/nginx/conf.d/
COPY ./dist /opt/xiot-v2/front

#ENTRYPOINT ["nginx"]
CMD ["nginx"]


