#!/bin/sh
set -eu

envsubst '${VITE_API_URL}' < /opt/runtime-config.template.js > /usr/share/nginx/html/runtime-config.js
