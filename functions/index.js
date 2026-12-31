const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { getAuth } = require("firebase-admin/auth");

initializeApp();

exports.notifySupportChatMessage = onDocumentCreated(
  "support_chats/{driverUid}/messages/{messageId}",
  async (event) => {
    const message = event.data?.data();
    if (!message) return;

    const driverUid = event.params.driverUid;
    const senderUid = message.senderUid;
    const senderName = message.senderName || "Usuário";
    const body = String(message.body || "Nova mensagem").slice(0, 180);
    if (!senderUid || !body) return;

    const db = getFirestore();
    let recipientTokens = [];

    if (senderUid === driverUid) {
      const admins = await db.collection("users")
        .where("role", "==", "admin")
        .where("active", "==", true)
        .get();
      const adminIds = admins.docs.map((doc) => doc.id);
      const tokenDocs = await Promise.all(
        adminIds.map((uid) => db.collection("device_tokens").doc(uid).get())
      );
      recipientTokens = tokenDocs.map((doc) => doc.get("token")).filter(Boolean);
    } else {
      const tokenDoc = await db.collection("device_tokens").doc(driverUid).get();
      const token = tokenDoc.get("token");
      if (token) recipientTokens = [token];
    }

    const tokens = [...new Set(recipientTokens)];
    if (!tokens.length) return;

    const title = senderUid === driverUid
      ? "Nova mensagem do entregador"
      : "Resposta do administrador";

    const response = await getMessaging().sendEachForMulticast({
      tokens,
      data: { title, body, chatDriverUid: driverUid, alertType: "chat" },
      android: { priority: "high" }
    });

    const invalid = [];
    response.responses.forEach((result, index) => {
      if (!result.success && (
        result.error?.code === "messaging/registration-token-not-registered" ||
        result.error?.code === "messaging/invalid-registration-token"
      )) invalid.push(tokens[index]);
    });
    if (invalid.length) {
      const tokenSnapshots = await db.collection("device_tokens").get();
      const batch = db.batch();
      tokenSnapshots.docs.forEach((doc) => {
        if (invalid.includes(doc.get("token"))) batch.delete(doc.ref);
      });
      await batch.commit();
    }
  }
);


exports.notifyAssignedDelivery = onDocumentUpdated("orders/{orderId}", async (event) => {
  const before = event.data?.before.data();
  const after = event.data?.after.data();
  if (!before || !after) return;

  const driverUid = after.assignedDriverId;
  const newlyAssigned = driverUid
    && driverUid !== before.assignedDriverId
    && after.status === "aguardando_aceite";
  if (!newlyAssigned) return;

  const db = getFirestore();
  const tokenDoc = await db.collection("device_tokens").doc(driverUid).get();
  const token = tokenDoc.get("token");
  if (!token) return;

  const title = "NOVA ENTREGA DESIGNADA!";
  const body = String(after.customerName || "Nova entrega") + " · " + String(after.address || "");
  await getMessaging().send({
    token,
    data: {
      title,
      body: body.slice(0, 220),
      alertType: "delivery",
      orderId: event.params.orderId
    },
    android: { priority: "high" }
  });
});


// Remove mensagens somente depois de 30 dias distintos em que o entregador
// abriu o aplicativo enquanto havia uma entrega em andamento.
function saoPauloDay(date) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "America/Sao_Paulo",
    year: "numeric",
    month: "2-digit",
    day: "2-digit"
  }).formatToParts(date);
  const values = Object.fromEntries(parts.map((part) => [part.type, part.value]));
  return values.year + "-" + values.month + "-" + values.day;
}

exports.cleanupSupportChatAfter30DeliveryDays = onSchedule(
  { schedule: "20 3 * * *", timeZone: "America/Sao_Paulo", region: "southamerica-east1" },
  async () => {
    const db = getFirestore();
    const chats = await db.collection("support_chats").get();
    const today = saoPauloDay(new Date());

    for (const chat of chats.docs) {
      const usage = await db.collection("delivery_usage_days")
        .doc(chat.id).collection("days")
        .where("day", ">=", "0000-01-01")
        .where("day", "<=", today)
        .get();
      const activeDays = usage.docs.map((doc) => doc.get("day")).filter(Boolean).sort();
      if (!activeDays.length) continue;

      const messages = await chat.ref.collection("messages").get();
      const expired = [];
      for (const message of messages.docs) {
        const createdAt = message.get("createdAt");
        if (!createdAt || typeof createdAt.toDate !== "function") continue;
        const createdDay = saoPauloDay(createdAt.toDate());
        const elapsedDeliveryDays = activeDays.filter((day) => day >= createdDay).length;
        if (elapsedDeliveryDays >= 30) expired.push(message);
      }
      if (!expired.length) continue;

      for (let offset = 0; offset < expired.length; offset += 450) {
        const batch = db.batch();
        expired.slice(offset, offset + 450).forEach((message) => batch.delete(message.ref));
        await batch.commit();
      }

      const remaining = await chat.ref.collection("messages").orderBy("createdAt", "desc").limit(1).get();
      if (remaining.empty) {
        await chat.ref.set({
          lastMessage: "",
          lastMessageAt: null,
          updatedAt: new Date()
        }, { merge: true });
      } else {
        const latest = remaining.docs[0];
        await chat.ref.set({
          lastMessage: latest.get("body") || "",
          lastMessageAt: latest.get("createdAt") || null,
          updatedAt: new Date()
        }, { merge: true });
      }
    }
  }
);


// Cadastro protegido de entregadores: somente um administrador ativo pode criar contas.
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const crypto = require("node:crypto");

exports.createDriverAccount = onCall(
  { region: "southamerica-east1" },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Entre como administrador para cadastrar entregadores.");
    }

    const db = getFirestore();
    const adminDoc = await db.collection("users").doc(request.auth.uid).get();
    if (!adminDoc.exists || adminDoc.get("role") !== "admin" || adminDoc.get("active") !== true) {
      throw new HttpsError("permission-denied", "Somente um administrador ativo pode cadastrar entregadores.");
    }

    const name = String(request.data?.name || "").trim();
    const email = String(request.data?.email || "").trim().toLowerCase();
    if (name.length < 3 || name.length > 100) {
      throw new HttpsError("invalid-argument", "Informe o nome completo do entregador.");
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || email.length > 254) {
      throw new HttpsError("invalid-argument", "Informe um e-mail válido.");
    }

    const temporaryPassword = crypto.randomBytes(12).toString("base64url");
    let createdUser;
    try {
      createdUser = await getAuth().createUser({
        email,
        password: temporaryPassword,
        displayName: name,
        disabled: false
      });
    } catch (error) {
      if (error.code === "auth/email-already-exists") {
        throw new HttpsError("already-exists", "Este e-mail já possui uma conta no Firebase.");
      }
      throw new HttpsError("internal", "Não foi possível criar a conta de acesso.");
    }

    try {
      await db.collection("users").doc(createdUser.uid).set({
        name,
        email,
        role: "driver",
        active: true,
        createdAt: new Date(),
        createdBy: request.auth.uid
      });
    } catch (error) {
      await getAuth().deleteUser(createdUser.uid).catch(() => {});
      throw new HttpsError("internal", "A conta foi revertida porque não foi possível salvar o perfil do entregador.");
    }

    return { uid: createdUser.uid, name, email, temporaryPassword };
  }
);
