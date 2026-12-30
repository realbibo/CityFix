# Comme les services Spring : l'image copie le résultat du build local ("npm run build")
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY dist/cityfix-web/browser /usr/share/nginx/html
