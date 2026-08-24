# Sumáky - Reenvío de pagos Yape/Plin por WhatsApp

## Flujo
Celular principal (app Android) → detecta notificación Yape/Plin → sube a Firestore
→ Cloud Function se dispara → envía WhatsApp al cajero/dueño.

## 1. Firebase
```
firebase login
firebase init firestore functions
```
Crear colección `sedes`, documento por sede, ejemplo:
```
sedes/juliaca  { numeros: ["51999888777"] }
sedes/puno     { numeros: ["51988777666", "51911222333"] }
```

## 2. WhatsApp Cloud API (Meta)
1. Crear app en developers.facebook.com, producto "WhatsApp".
2. Obtener `phone_number_id` y `access token` (permanente, vía System User).
3. Los números destino deben haber iniciado conversación con tu número de WhatsApp Business
   en las últimas 24h, o usar una plantilla aprobada (`template`) en vez de mensaje de texto libre
   si el envío es fuera de esa ventana. Para uso continuo, lo más simple es aprobar una plantilla
   tipo "notificación de pago" en Meta Business Manager.

## 3. Configurar credenciales
```
firebase functions:config:set whatsapp.token="EAAxxxx" whatsapp.phone_id="1234567890"
```

## 4. Desplegar
```
cd firebase-functions
npm install
firebase deploy --only functions
```

## 5. App Android
- Abrir `android-app/` en Android Studio.
- Agregar tu `google-services.json` (desde la consola de Firebase) en `app/`.
- Compilar e instalar en el celular principal (el que tiene Yape/Plin).
- Abrir la app, tocar "Activar acceso a notificaciones", conceder permiso.
- Ingresar el ID de sede (debe coincidir con el doc en `sedes/`, ej: `juliaca`).

## 6. Compilar el APK automáticamente con GitHub Actions
1. Crea un repo nuevo en GitHub (puede ser privado).
2. Sube todo el contenido de esta carpeta (`git init`, `git add .`, `git commit`, `git push`)
   — o descomprime `yape-notifier.zip` directo en el repo.
3. **Reemplaza** `android-app/app/google-services.json` por el archivo real que descargas
   de tu proyecto Firebase (Configuración del proyecto → tus apps → descargar
   google-services.json). El que viene en este proyecto es un placeholder que compila
   pero no conecta a ningún Firebase real.
4. En cuanto hagas push a `main`, la pestaña **Actions** del repo compilará el APK
   automáticamente (workflow `Build APK`).
5. Cuando termine (ícono verde ✓), entra al run → sección **Artifacts** → descarga
   `sumaky-notifier-apk` → contiene `app-debug.apk`.
6. Pasa ese APK al celular (por USB, Drive, WhatsApp, etc.) e instálalo habilitando
   "orígenes desconocidos" en Android.

También puedes disparar el build manualmente sin hacer push: en la pestaña Actions →
"Build APK" → "Run workflow".

## Pendiente de ajustar
- Los patrones regex en `PaymentListenerService.kt` (YAPE_PATTERN, PLIN_PATTERN) están basados
  en el formato típico de notificación, pero **debes verificarlos con el texto real** que llega
  en tu celular (puede variar por versión de la app). El campo `textoCrudo` en Firestore ayuda
  a depurarlos: revisa ahí qué texto exacto llega y ajusta el patrón si `remitente` sale como
  "SIN_PARSEAR".
- Decidir si el mensaje de WhatsApp usa plantilla aprobada o texto libre (ver punto 2).
