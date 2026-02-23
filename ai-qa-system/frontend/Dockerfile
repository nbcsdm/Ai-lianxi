# ========== 构建阶段 ==========
FROM crpi-cw3ce781z0lkx3jp.cn-hangzhou.personal.cr.aliyuncs.com/nx-yyds/node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

# ========== 运行阶段（用 Nginx 托管静态文件）==========
FROM crpi-cw3ce781z0lkx3jp.cn-hangzhou.personal.cr.aliyuncs.com/nx-yyds/nginx:alpine
COPY --from=build /app/build /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
