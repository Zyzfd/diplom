#! /bin/bash

./mvnw clean package
docker build -t registry.zyzf.space/root/pibd-22_kalyshev_subd:server-latest .
docker push registry.zyzf.space/root/pibd-22_kalyshev_subd:server-latest
