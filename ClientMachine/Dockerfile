FROM debian:latest

WORKDIR /app
COPY . .

RUN apt-get update -y && apt-get install -y lsb-release python3 python3-pip iproute2
RUN pip install -r requirements.txt --break-system-packages --prefer-binary --no-input --no-cache-dir

COPY conf.json /
EXPOSE 9876
CMD python3 /app/main.py
