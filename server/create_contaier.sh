#! /bin/bash

./mvnw clean package
docker compose up postgres -d
docker build -t registry.zyzf.space/root/remote-administration:server-latest .
docker push registry.zyzf.space/root/remote-administration:server-latest
