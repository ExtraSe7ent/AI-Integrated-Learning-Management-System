# Dịch vụ MCP + OAuth (Node 22). Build context: thư mục MCP.
FROM node:22-alpine
WORKDIR /app
ENV NODE_ENV=production MCP_HOST=0.0.0.0
COPY package.json package-lock.json ./
RUN npm ci --omit=dev --ignore-scripts
COPY src src
USER node
EXPOSE 10000
CMD ["node", "src/main.mjs"]
