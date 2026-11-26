const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();
const db = admin.firestore();

/**
 * Creates a short-lived 15-minute enrollment invitation.
 */
exports.createEnrollmentInvitation = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError("unauthenticated", "Authentication required");
  }

  const { familyId } = data;
  if (!familyId) {
    throw new functions.https.HttpsError("invalid-argument", "familyId required");
  }

  const invitationId = Math.random().toString(36).substring(2, 10).toUpperCase();
  const invitation = {
    invitationId,
    familyId,
    createdByParentId: context.auth.uid,
    expiresAt: Date.now() + 15 * 60 * 1000, // 15 mins
    status: "PENDING",
    createdAt: Date.now()
  };

  await db.collection("enrollmentInvitations").doc(invitationId).set(invitation);
  return invitation;
});

/**
 * Submits a pairing request from a child device.
 */
exports.requestDevicePairing = functions.https.onCall(async (data, context) => {
  const { invitationId, childDeviceId, childDeviceName, childDeviceModel } = data;

  const invDoc = await db.collection("enrollmentInvitations").doc(invitationId).get();
  if (!invDoc.exists) {
    throw new functions.https.HttpsError("not-found", "Invitation code not found");
  }

  const invitation = invDoc.data();
  if (invitation.status !== "PENDING" || invitation.expiresAt < Date.now()) {
    throw new functions.https.HttpsError("failed-precondition", "Invitation expired or already used");
  }

  const requestId = db.collection("pairingRequests").doc().id;
  const pairingRequest = {
    requestId,
    invitationId,
    familyId: invitation.familyId,
    childDeviceId,
    childDeviceName: childDeviceName || childDeviceModel,
    childDeviceModel,
    status: "PENDING",
    createdAt: Date.now()
  };

  await db.collection("pairingRequests").doc(requestId).set(pairingRequest);
  return pairingRequest;
});

/**
 * Approves a device pairing request (Parent only).
 */
exports.approveDevicePairing = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError("unauthenticated", "Authentication required");
  }

  const { requestId } = data;
  const reqDoc = await db.collection("pairingRequests").doc(requestId).get();
  if (!reqDoc.exists) {
    throw new functions.https.HttpsError("not-found", "Pairing request not found");
  }

  const req = reqDoc.data();

  // Approve pairing
  await db.collection("pairingRequests").doc(requestId).update({ status: "APPROVED" });

  const childDevice = {
    deviceId: req.childDeviceId,
    familyId: req.familyId,
    deviceName: req.childDeviceName,
    model: req.childDeviceModel,
    isEnrolled: true,
    lastSyncTimestamp: Date.now()
  };

  await db.collection("families").doc(req.familyId)
    .collection("devices").doc(req.childDeviceId)
    .set(childDevice, { merge: true });

  await db.collection("families").doc(req.familyId)
    .update({ deviceCount: admin.firestore.FieldValue.increment(1) });

  await db.collection("enrollmentInvitations").doc(req.invitationId)
    .update({ status: "USED" });

  return { success: true };
});
