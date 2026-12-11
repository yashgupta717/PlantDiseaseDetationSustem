import { defineConfig } from "vite";
import { resolve } from "path";

// Multi-page site: build every HTML page, not just index.html
const pages = ["index", "about", "chat", "crop-guide", "disease", "login", "market", "profile", "weather"];

export default defineConfig({
  server: { port: 5173, host: "localhost" },
  build: {
    rollupOptions: {
      input: Object.fromEntries(pages.map((p) => [p, resolve(__dirname, `${p}.html`)])),
    },
  },
});
