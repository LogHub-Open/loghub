import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
// Em dev, o Spring (mvn spring-boot:run) atende em :8080; o proxy dispensa CORS.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
      '/env-config.js': 'http://localhost:8080',
    },
  },
})
