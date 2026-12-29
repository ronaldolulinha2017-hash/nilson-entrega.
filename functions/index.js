const { onDocumentCreated } = require("firebase-functions/v2/firestore");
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
      notification: { title, body },
      data: { title, body, chatDriverUid: driverUid },
      android: {
        priority: "high",
        notification: {
          channelId: "chat_messages",
          sound: "default",
          priority: "max"
        }
      }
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
