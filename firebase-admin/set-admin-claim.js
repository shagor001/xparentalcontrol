#!/usr/bin/env node
/**
 * Grants or revokes the Firebase Auth custom claim `{ admin: true }`
 * required by `firestore.rules` (`isAdmin()`) and `SystemAdminActivity`.
 *
 * Prerequisites:
 *   1. npm install firebase-admin
 *   2. Download a Firebase Service Account JSON from Firebase Console ->
 *      Project Settings -> Service Accounts -> Generate new private key.
 *   3. Set GOOGLE_APPLICATION_CREDENTIALS=/path/to/serviceAccountKey.json
 *      (or pass --key /path/to/serviceAccountKey.json)
 *
 * Usage:
 *   node set-admin-claim.js --email owner@example.com --key C:\path\to\serviceAccountKey.json
 *   node set-admin-claim.js --uid <firebase_uid> --key C:\path\to\serviceAccountKey.json
 *   node set-admin-claim.js --email owner@example.com --key C:\path\to\serviceAccountKey.json --revoke
 */

const fs = require("fs");
const path = require("path");
const { initializeApp, cert, applicationDefault } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");

function getArg(flag) {
  const idx = process.argv.indexOf(flag);
  if (idx !== -1 && idx + 1 < process.argv.length) {
    return process.argv[idx + 1];
  }
  return null;
}

const hasFlag = (flag) => process.argv.includes(flag);

async function main() {
  const email = getArg("--email");
  const uid = getArg("--uid");
  const keyPath = getArg("--key") || process.env.GOOGLE_APPLICATION_CREDENTIALS;
  const revoke = hasFlag("--revoke");

  if (!email && !uid) {
    console.error("Usage: node set-admin-claim.js --email <email> | --uid <uid> [--key <serviceAccount.json>] [--revoke]");
    process.exit(1);
  }

  if (keyPath) {
    const resolved = path.resolve(keyPath);
    if (!fs.existsSync(resolved)) {
      console.error(`Service account key not found at: ${resolved}`);
      process.exit(1);
    }
    const serviceAccount = JSON.parse(fs.readFileSync(resolved, "utf8"));
    initializeApp({
      credential: cert(serviceAccount),
    });
  } else {
    initializeApp({
      credential: applicationDefault(),
    });
  }

  const auth = getAuth();
  const userRecord = email
    ? await auth.getUserByEmail(email)
    : await auth.getUser(uid);

  const existingClaims = userRecord.customClaims || {};
  const nextClaims = { ...existingClaims };
  if (revoke) {
    delete nextClaims.admin;
  } else {
    nextClaims.admin = true;
  }

  await auth.setCustomUserClaims(userRecord.uid, nextClaims);
  const updated = await auth.getUser(userRecord.uid);

  console.log(
    `${revoke ? "Revoked" : "Granted"} admin claim for ${updated.email || updated.uid} (uid=${updated.uid}).`
  );
  console.log("Current customClaims:", JSON.stringify(updated.customClaims || {}));
  console.log("Note: Sign out and sign back in (or refresh ID token) in SystemAdminActivity for changes to take effect.");
}

main().catch((err) => {
  console.error("Error updating custom claims:", err);
  process.exit(1);
});
