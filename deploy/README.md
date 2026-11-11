# Deploying Mythrift (mythrift.cerouno.dev)

Same pattern as the other apps on the server: the API is a jar in `/opt/<app>` run by systemd, the UI is a git checkout in
`/var/www/<app>` run by PM2, and nginx with a Certbot certificate sits in front. Only nginx is public; the API listens on
`127.0.0.1:8083` and the UI on `127.0.0.1:3004`.

Nothing here restarts or edits the other apps. nginx is **reloaded** (not restarted), which keeps their connections open.

## One-time setup

1. **Swap (you, sudo):** 2 GB, so a memory spike can't push the kernel into killing MySQL or another app.
   ```bash
   sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile
   echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
   echo 'vm.swappiness=10' | sudo tee /etc/sysctl.d/99-swappiness.conf && sudo sysctl -p /etc/sysctl.d/99-swappiness.conf
   ```
2. **Database (you, sudo):** run `sudo mysql`, then paste, with the password from `application-server.properties`:
   ```sql
   CREATE DATABASE mythrift CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
   CREATE USER 'mythrift_admin'@'localhost' IDENTIFIED BY '<the password>';
   GRANT ALL PRIVILEGES ON mythrift.* TO 'mythrift_admin'@'localhost';
   FLUSH PRIVILEGES;
   ```
   Flyway creates the tables on the API's first start.
3. **API folder (you, sudo):** `sudo mkdir -p /opt/mythrift-api && sudo chown afiq:afiq /opt/mythrift-api`
4. **API jar (Claude or you):** built on the PC with `./mvnw -Pserver -DskipTests clean package` (leaves the dev settings out; `clean` matters, or a dev file left in `target/` from a local run gets packed), then
   `scp target/mythrift-api-0.0.1-SNAPSHOT.jar afiq:/opt/mythrift-api/mythrift-api.jar`
5. **API service (you, sudo):** copy `deploy/mythrift-api.service` to the server's home folder, then
   ```bash
   sudo cp ~/mythrift-api.service /etc/systemd/system/ && sudo systemctl daemon-reload
   sudo systemctl enable --now mythrift-api
   ```
6. **UI (Claude or you):** `git clone` ng-ui into `/var/www/mythrift-ui`, create `.env` (below), `npm ci && npm run build`,
   then `pm2 start ecosystem.config.js && pm2 save`.
   ```
   BASE_API_URL=http://127.0.0.1:8083
   NEXTAUTH_URL=https://mythrift.cerouno.dev
   NEXT_PUBLIC_SITE_URL=https://mythrift.cerouno.dev
   AUTH_SECRET_KEY=<a new random 64-character string>
   ```
7. **nginx and HTTPS (you, sudo):** copy `deploy/nginx-mythrift.conf` to the server's home folder, then
   ```bash
   sudo cp ~/nginx-mythrift.conf /etc/nginx/sites-available/mythrift
   sudo ln -s /etc/nginx/sites-available/mythrift /etc/nginx/sites-enabled/mythrift
   sudo nginx -t && sudo systemctl reload nginx
   sudo certbot --nginx -d mythrift.cerouno.dev
   ```

## Updating later

- **API:** build the jar, `scp` it to `/opt/mythrift-api/mythrift-api.jar`, then `sudo systemctl restart mythrift-api`.
  Logs: `sudo journalctl -u mythrift-api -f`.
- **UI:** `cd /var/www/mythrift-ui && git pull && npm ci && npm run build && pm2 restart mythrift-ui`.
