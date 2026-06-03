# --- build stage ---
FROM node:20-alpine AS build
WORKDIR /app
ENV NODE_ENV=development
ENV PATH=/app/node_modules/.bin:$PATH
ENV HTTP_PROXY=
ENV HTTPS_PROXY=
ENV http_proxy=
ENV https_proxy=
ENV NPM_CONFIG_REGISTRY=https://registry.npmmirror.com
COPY package.json package-lock.json* ./
RUN unset HTTP_PROXY HTTPS_PROXY http_proxy https_proxy ALL_PROXY all_proxy \
	&& npm ci --include=dev --no-audit --no-fund --loglevel=info \
	&& test -x node_modules/.bin/tsc
COPY . .
RUN unset HTTP_PROXY HTTPS_PROXY http_proxy https_proxy ALL_PROXY all_proxy \
	&& npm run build

# --- runtime stage ---
FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
