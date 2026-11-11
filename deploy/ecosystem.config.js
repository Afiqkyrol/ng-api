// /var/www/mythrift-ui/ecosystem.config.js — the UI under PM2, like the other Next.js apps on the server.
// Its settings (BASE_API_URL, NEXTAUTH_URL, AUTH_SECRET_KEY) are in /var/www/mythrift-ui/.env, which is never committed.
module.exports = {
  apps: [
    {
      name: "mythrift-ui",
      script: "npm",
      args: "start -- -H 127.0.0.1 -p 3004",
      cwd: "/var/www/mythrift-ui",
      // Restart this app alone if it grows past this, so it can't squeeze the others
      max_memory_restart: "700M",
      node_args: "--max-old-space-size=512",
      env: {
        NODE_ENV: "production",
      },
    },
  ],
};
