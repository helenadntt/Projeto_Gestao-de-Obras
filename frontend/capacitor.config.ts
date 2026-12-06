/**
 * Configuração para empacotamento nativo Android (.apk/.aab) e iOS (.ipa)
 * via Capacitor (https://capacitorjs.com), reutilizando o próprio frontend Next.js.
 *
 * O app nativo carrega o frontend publicado (CAPACITOR_SERVER_URL), então
 * cada deploy web atualiza o app sem precisar republicar nas lojas.
 *
 *   npm install -D @capacitor/cli && npm install @capacitor/core @capacitor/android
 *   npx cap add android
 *   CAPACITOR_SERVER_URL=https://seu-dominio.pages.dev npx cap sync android
 *   npx cap open android
 *
 * Sem CAPACITOR_SERVER_URL, aponta para o dev server local do emulador Android
 * (10.0.2.2) e só nesse caso libera HTTP sem TLS.
 */
const serverUrl = process.env.CAPACITOR_SERVER_URL;
const isDev = !serverUrl || serverUrl.startsWith("http://");

const capacitorConfig = {
  appId: "br.com.gestaoobras.app",
  appName: "Gestão de Obras",
  webDir: "public",
  server: {
    url: serverUrl || "http://10.0.2.2:3000",
    cleartext: isDev,
  },
  android: {
    allowMixedContent: isDev,
  },
};

export default capacitorConfig;
