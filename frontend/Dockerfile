FROM harbor.zyzf.space/dockerhub/library/node:lts-alpine AS build-stage
WORKDIR /app

ARG VITE_API_URL=http://localhost:8080/api
ENV VITE_API_URL=${VITE_API_URL}

COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build


FROM harbor.zyzf.space/dockerhub/library/nginx:stable-alpine AS production-stage
RUN apk add --no-cache curl gettext
ENV GUACAMOLE_PROXY_URL=http://guacamole:8080/guacamole/
ENV VITE_API_URL=http://localhost:8080
COPY --from=build-stage /app/dist /usr/share/nginx/html
COPY default.conf.template /etc/nginx/templates/default.conf.template
COPY runtime-config.template.js /opt/runtime-config.template.js
COPY docker-entrypoint.d/40-runtime-config.sh /docker-entrypoint.d/40-runtime-config.sh
RUN chmod +x /docker-entrypoint.d/40-runtime-config.sh
EXPOSE 80
HEALTHCHECK --interval=10s --timeout=3s --start-period=10s --retries=3 \
  CMD curl -f http://localhost/ || exit 1
CMD ["nginx", "-g", "daemon off;"]
