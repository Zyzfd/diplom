FROM debian:stable

WORKDIR /app

RUN apt-get update -y && apt-get install -y lsb-release python3 python3-pip iproute2 curl
COPY requirements.txt .
RUN pip install -r requirements.txt --break-system-packages --prefer-binary --no-input --no-cache-dir

ARG CONFIG=conf-tests.json
COPY . .
COPY src/${CONFIG} /conf.json

HEALTHCHECK --interval=3s --timeout=3s \
  CMD curl -f http://localhost:9876/health || exit 1

EXPOSE 9876
CMD ["python3", "-u", "/app/src/main.py"]
