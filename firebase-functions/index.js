const functions = require("firebase-functions");
const admin = require("firebase-admin");
const axios = require("axios");

admin.initializeApp();
const db = admin.firestore();

// Configura estos valores en: firebase functions:config:set whatsapp.token="..." whatsapp.phone_id="..."
const WHATSAPP_TOKEN = functions.config().whatsapp.token;
const WHATSAPP_PHONE_ID = functions.config().whatsapp.phone_id;

// Mapea sedeId -> número(s) de WhatsApp del cajero/dueño que debe recibir el aviso.
// Se guarda en Firestore, colección "sedes", doc = sedeId, campo "numeros": ["51999...", ...]
async function getNumerosPorSede(sedeId) {
  const doc = await db.collection("sedes").doc(sedeId).get();
  if (!doc.exists) return [];
  return doc.data().numeros || [];
}

async function enviarWhatsApp(numero, mensaje) {
  const url = `https://graph.facebook.com/v20.0/${WHATSAPP_PHONE_ID}/messages`;
  await axios.post(
    url,
    {
      messaging_product: "whatsapp",
      to: numero,
      type: "text",
      text: { body: mensaje },
    },
    {
      headers: {
        Authorization: `Bearer ${WHATSAPP_TOKEN}`,
        "Content-Type": "application/json",
      },
    }
  );
}

exports.reenviarPago = functions.firestore
  .document("pagos/{pagoId}")
  .onCreate(async (snap, context) => {
    const pago = snap.data();

    const mensaje =
      `💰 Nuevo pago recibido\n` +
      `App: ${pago.app}\n` +
      `Monto: S/ ${pago.monto}\n` +
      `De: ${pago.remitente}\n` +
      `Sede: ${pago.sedeId}`;

    const numeros = await getNumerosPorSede(pago.sedeId);

    if (numeros.length === 0) {
      console.warn(`Sin números configurados para sede ${pago.sedeId}`);
      return null;
    }

    try {
      await Promise.all(numeros.map((n) => enviarWhatsApp(n, mensaje)));
      await snap.ref.update({ enviado: true });
    } catch (err) {
      console.error("Error enviando WhatsApp:", err.response?.data || err.message);
      await snap.ref.update({ enviado: false, error: String(err.message) });
    }

    return null;
  });
