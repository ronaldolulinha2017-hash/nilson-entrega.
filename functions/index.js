const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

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
