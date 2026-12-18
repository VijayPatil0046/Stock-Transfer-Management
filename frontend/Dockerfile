# Multi-stage build for React SPA + Nginx reverse proxy
FROM node:22-alpine AS build
WORKDIR /app

COPY package*.json ./
RUN if [ -f package-lock.json ]; then npm ci; else npm install; fi

COPY . .
ARG VITE_API_BASE_URL=/api/v1
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}
RUN npm run build

FROM nginx:1.27-alpine
WORKDIR /usr/share/nginx/html

COPY --from=build /app/dist ./
COPY nginx.conf.template /etc/nginx/nginx.conf.template

ENV BACKEND_ORIGIN=http://backend:8080
ENV PORT=80

EXPOSE 80
CMD ["sh", "-c", "envsubst '${BACKEND_ORIGIN} ${PORT}' < /etc/nginx/nginx.conf.template > /etc/nginx/conf.d/default.conf && exec nginx -g 'daemon off;'"]
