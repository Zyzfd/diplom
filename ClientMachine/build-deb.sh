#! /bin/bash
cd ClipentMachine
apt-get update -y
echo $(pwd)
apt-get install -y lsb-release python3 python3-pip iproute2 curl python3-stdeb dh-python
pip install -r requirements.txt --break-system-packages --prefer-binary --no-input --no-cache-dir
cp src/conf-tests.json ./conf.json
python3 setup.py --command-packages=stdeb.command bdist_deb
