const { test } = require("node:test");
const {
  registerFirestoreTestEnv,
  assertFails,
  assertSucceeds,
  ALICE_UID,
  BOB_UID,
} = require("./firestore.test.helpers");

const getTestEnv = registerFirestoreTestEnv();

test("vault_settings/secrets & archived_sms: encrypted owner-only storage and cross-user isolation", async () => {
  const testEnv = getTestEnv();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("secrets").set({
      userId: ALICE_UID,
      format: "VAULTIX_CLOUD_SECRETS_V1",
      envelopeJson: "{\"vaultixCloudSecretsFormat\":\"VAULTIX_CLOUD_SECRETS_V1\",\"saltB64\":\"abc\",\"ivB64\":\"def\",\"ciphertextB64\":\"ghi\"}",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("secrets").update({
      envelopeJson: "{\"vaultixCloudSecretsFormat\":\"VAULTIX_CLOUD_SECRETS_V1\",\"saltB64\":\"abc2\",\"ivB64\":\"def2\",\"ciphertextB64\":\"ghi2\"}",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("secrets").update({
      format: "PLAINTEXT",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("secrets").update({
      classicCardNumber: "6280123456789012",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("secrets").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("secrets").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("archived_sms").doc("sms_abc123").set({
      userId: ALICE_UID,
      smsId: "algposte|1700000000|hash1",
      sender: "ALGPoste",
      encryptedRawBody: "v1_cloud$salt$iv$cipher",
      receivedAtMillis: 1700000000000,
      capturedAtMillis: 1700000005000,
      captureSource: "INBOX",
      extractedBalance: 74500.5,
      extractedTxAmount: 2500.0,
      extractedExpense: true,
      hasExplicitFeeKeyword: false,
      matchedRule: "BALANCE_OPERATION",
      studyStatus: "FULL_MATCH",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("archived_sms").doc("sms_no_opt").set({
      userId: ALICE_UID,
      smsId: "algposte|1700000001|hash2",
      sender: "ALGPoste",
      encryptedRawBody: "v1_cloud$salt$iv$cipher2",
      receivedAtMillis: 1700000001000,
      capturedAtMillis: 1700000006000,
      captureSource: "RECEIVER",
      hasExplicitFeeKeyword: false,
      matchedRule: "UNRECOGNIZED",
      studyStatus: "NEEDS_STUDY",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("archived_sms").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("archived_sms").doc("sms_no_opt").update({
      extractedBalance: 10000.0,
      studyStatus: "BALANCE_ONLY",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("archived_sms").doc("sms_bad").set({
      id: "sms_bad",
      userId: ALICE_UID,
      smsId: "x",
      sender: "ALGPoste",
      encryptedRawBody: "v1_cloud$a$b$c",
      receivedAtMillis: 1000,
      capturedAtMillis: 2000,
      captureSource: "INBOX",
      hasExplicitFeeKeyword: false,
      matchedRule: "UNRECOGNIZED",
      studyStatus: "NEEDS_STUDY",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("archived_sms").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("archived_sms").get());
});

test("vaultix/state web vault: owner-only CRUD, strict AES-GCM envelope, and secret exclusion", async () => {
  const testEnv = getTestEnv();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 5000);

  const validState = {
    userId: ALICE_UID,
    schemaVersion: 1,
    baseBalance: 120000,
    selectedCard: "EDAHABIA",
    card1: {
      label: "Edahabia Gold",
      holder: "ALICE BENALI",
      last4: "4821",
      expiry: "09/29",
    },
    card2: {
      provider: "BYBIT",
      holder: "ALICE BENALI",
      last4: "7740",
      expiry: "11/28",
      currency: "USDT",
    },
    transactions: [
      {
        id: "tx_w1",
        type: "INCOME",
        title: "Freelance Retainer",
        category: "Client",
        amount: 35000,
        card: "EDAHABIA",
        dateIso: "2026-12-10",
      },
    ],
    vaultSummary: {
      keysCount: 2,
      ccpsCount: 1,
    },
    encryptedSecretsEnvelope: {
      format: "VAULTIX_WEB_GCM_V1",
      kdf: "PBKDF2-SHA256",
      iterations: 150000,
      saltB64: "dGVzdF9zYWx0XzE2Ynl0ZXM=",
      ivB64: "dGVzdF9pdl8xMmJ5",
      ciphertextB64: "ZW5jcnlwdGVkX3BheWxvYWRfYmluYXJ5",
      pinVerifierB64: "dmVyaWZpZXJfc2hhMjU2X2Jhc2U2NA==",
      updatedEpochMs: 1700000000000,
    },
    themeMode: "DARK",
    uiLang: "en",
    stealthMode: false,
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").set(validState)
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").update({
      baseBalance: 145000,
      "card2.provider": "REDOTPAY",
      themeMode: "LIGHT",
      uiLang: "ar",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").set({
      ...validState,
      userId: BOB_UID,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").update({
      pin: "1234",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").update({
      baseBalance: -50,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").update({
      encryptedSecretsEnvelope: {
        format: "PLAINTEXT",
        kdf: "NONE",
        iterations: 1,
        saltB64: "short",
        ivB64: "short",
        ciphertextB64: "raw",
        pinVerifierB64: "short",
        updatedEpochMs: 1,
      },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Developer console: app_config/developer bootstrap, transfer, unverified denial, and hidden email", async () => {
  const testEnv = getTestEnv();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const unverifiedDevDb = testEnv.authenticatedContext("dev_unverified", {
    email: "charfeddine23aa@gmail.com",
    email_verified: false,
  }).firestore();
  const devDb = testEnv.authenticatedContext("dev_uid_1", {
    email: "Charfeddine23aa@gmail.com",
    email_verified: true,
  }).firestore();
  const newDevDb = testEnv.authenticatedContext("dev_uid_2", {
    email: "newdev@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("app_config").doc("developer").get());
  await assertFails(aliceDb.collection("app_config").doc("developer").get());
  await assertFails(unverifiedDevDb.collection("app_config").doc("developer").get());
  await assertFails(
    aliceDb.collection("app_config").doc("developer").set({
      developerEmail: "alice@example.com",
      updatedByUid: ALICE_UID,
      updatedAt: now,
    })
  );
  await assertFails(
    unverifiedDevDb.collection("app_config").doc("developer").set({
      developerEmail: "charfeddine23aa@gmail.com",
      updatedByUid: "dev_unverified",
      updatedAt: now,
    })
  );

  await assertSucceeds(devDb.collection("app_config").doc("developer").get());
  await assertSucceeds(
    devDb.collection("app_config").doc("developer").set({
      developerEmail: "charfeddine23aa@gmail.com",
      updatedByUid: "dev_uid_1",
      updatedAt: now,
    })
  );
  await assertSucceeds(devDb.collection("app_config").doc("developer").get());
  await assertFails(devDb.collection("app_config").get());
  await assertFails(aliceDb.collection("app_config").doc("developer").get());
  await assertFails(newDevDb.collection("app_config").doc("developer").get());

  await assertFails(
    devDb.collection("app_config").doc("developer").update({
      developerEmail: "NEWDEV@EXAMPLE.COM",
      updatedByUid: "dev_uid_1",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    devDb.collection("app_config").doc("developer").update({
      developerEmail: "not-an-email",
      updatedByUid: "dev_uid_1",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    devDb.collection("app_config").doc("developer").update({
      developerEmail: "newdev@example.com",
      updatedByUid: "dev_uid_1",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(devDb.collection("app_config").doc("developer").get());
  await assertSucceeds(newDevDb.collection("app_config").doc("developer").get());
  await assertFails(newDevDb.collection("app_config").doc("developer").delete());
});

test("app_users & app_error_reports: zero-PII user counting and write-only crash reporting", async () => {
  const testEnv = getTestEnv();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const devDb = testEnv.authenticatedContext("dev_uid_1", {
    email: "charfeddine23aa@gmail.com",
    email_verified: true,
  }).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    devDb.collection("app_config").doc("developer").set({
      developerEmail: "charfeddine23aa@gmail.com",
      updatedByUid: "dev_uid_1",
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("app_users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      appVersion: "1.0.3",
      createdAt: created,
      lastSeenAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("app_users").doc(ALICE_UID).update({
      appVersion: "1.0.4",
      lastSeenAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("app_users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      appVersion: "1.0.3",
      createdAt: created,
      lastSeenAt: created,
    })
  );
  await assertFails(aliceDb.collection("app_users").get());
  await assertFails(aliceDb.collection("app_users").doc(BOB_UID).get());
  await assertFails(unauthDb.collection("app_users").get());
  await assertSucceeds(devDb.collection("app_users").get());

  const validReport = {
    userId: ALICE_UID,
    errorType: "IllegalStateException",
    message: "Sanitized sync failure",
    stackTrace: "at com.example.cloud.VaultixCloudRepository.sync(Source.kt:42)",
    source: "CLOUD_SYNC",
    screen: "cards",
    appVersion: "1.0.4",
    androidVersion: "14",
    deviceModel: "Samsung SM-A546B",
    fingerprint: "a1b2c3d4e5f6",
    status: "OPEN",
    createdAt: created,
    updatedAt: created,
  };

  await assertFails(unauthDb.collection("app_error_reports").doc("err_unauth").set(validReport));
  await assertFails(
    aliceDb.collection("app_error_reports").doc("err_spoof").set({
      ...validReport,
      userId: BOB_UID,
    })
  );
  await assertFails(
    aliceDb.collection("app_error_reports").doc("err_resolved").set({
      ...validReport,
      status: "RESOLVED",
    })
  );
  await assertFails(
    aliceDb.collection("app_error_reports").doc("err_extra").set({
      ...validReport,
      smsBody: "secret raw sms",
    })
  );

  await assertSucceeds(aliceDb.collection("app_error_reports").doc("err_1").set(validReport));
  await assertFails(aliceDb.collection("app_error_reports").doc("err_1").get());
  await assertFails(aliceDb.collection("app_error_reports").get());
  await assertFails(
    aliceDb.collection("app_error_reports").doc("err_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("app_error_reports").doc("err_1").delete());

  await assertSucceeds(devDb.collection("app_error_reports").get());
  await assertSucceeds(
    devDb.collection("app_error_reports").doc("err_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    devDb.collection("app_error_reports").doc("err_1").update({
      message: "tampered",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(devDb.collection("app_error_reports").doc("err_1").delete());
});
