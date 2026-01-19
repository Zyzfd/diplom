FROM harbor.zyzf.space/dockerhub/library/node:lts-alpine

ENV HOME=/home/node/app
ENV NODE_ENV=production
ENV NODE_PORT=3000

RUN mkdir -p $HOME && chown -R node:node $HOME

WORKDIR $HOME

USER node

COPY --chown=node:node package.json $HOME/

RUN npm install && npm cache clean --force

COPY --chown=node:node . .

EXPOSE $NODE_PORT

CMD [ "node", "./server.js" ]
