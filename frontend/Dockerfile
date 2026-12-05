# Web image (SCRUM-31): the built PWA served by unprivileged nginx, which also proxies the API.

FROM node:22-alpine AS build
WORKDIR /app
# Browsers are only needed for e2e tests, never for the build.
ENV PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# Runs as the non-root nginx user (uid 101) and listens on 8080.
FROM nginxinc/nginx-unprivileged:1.28-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 8080
