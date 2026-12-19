const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const firebaseCompat = require(require.resolve("firebase/compat/app", {
  paths: [require.resolve("@firebase/rules-unit-testing")],
}));
require(require.resolve("firebase/compat/firestore", {
  paths: [require.resolve("@firebase/rules-unit-testing")],
}));
const FieldValue = firebaseCompat.firestore.FieldValue;

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied read/write across all user paths", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      lastSyncedAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner: user profile create, partial update, and shadow/cross-user rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      firstName: "Alice",
      lastName: "Benali",
      displayName: "Alice Benali",
      email: "alice@example.com",
      language: "en",
      themeMode: "DARK",
      designStyle: "LIQUID_GLASS",
      lastSyncedAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      localUsername: "AliceDZ",
      lastSyncedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/password field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      password: "raw-password",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Transactions subcollection: owner create/update/list succeed; extra id or future timestamp fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "INCOME",
      amount: 85000,
      category: "salary",
      title: "Monthly Salary",
      note: "April",
      dateMillis: Date.now() - 10000,
      salaryCredit: true,
      paidFromSavings: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 90000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId "id" key inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      id: "tx_2",
      userId: ALICE_UID,
      type: "EXPENSE",
      amount: 500,
      category: "food",
      title: "Coffee",
      note: "",
      dateMillis: Date.now() - 10000,
      salaryCredit: false,
      paidFromSavings: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_3").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amount: 500,
      category: "food",
      title: "Future",
      note: "",
      dateMillis: Date.now(),
      salaryCredit: false,
      paidFromSavings: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
});

test("Debts & vault_settings & encrypted_backups: strict schema and secret exclusion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").set({
      userId: ALICE_UID,
      type: "OWED_BY_ME",
      personName: "Karim",
      amount: 12000,
      note: "Loan",
      dueDateMillis: Date.now() + 86400000,
      autoPayOnDueDate: true,
      paid: false,
      createdDateMillis: Date.now() - 10000,
      recurringMonthlyInstallment: true,
      monthlyInstallmentAmount: 6000,
      installmentDayOfMonth: 18,
      remainingAmount: 12000,
      lastInstallmentCreditedMonth: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial auto-installment update with FieldValue.delete() when paidDateMillis was never set
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      type: "OWED_BY_ME",
      personName: "Karim",
      amount: 12000,
      note: "Loan",
      dueDateMillis: Date.now() + 86400000,
      autoPayOnDueDate: true,
      paid: false,
      paidDateMillis: FieldValue.delete(),
      createdDateMillis: Date.now() - 10000,
      recurringMonthlyInstallment: true,
      monthlyInstallmentAmount: 6000,
      installmentDayOfMonth: 18,
      remainingAmount: 6000,
      lastInstallmentCreditedMonth: "2026-12",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Mark paid then reopen with FieldValue.delete()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      paid: true,
      paidDateMillis: Date.now() - 1200,
      remainingAmount: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      paid: false,
      paidDateMillis: FieldValue.delete(),
      remainingAmount: 6000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const fullPrimaryPayload = {
    userId: ALICE_UID,
    firstName: "أليس",
    lastName: "بن علي",
    localUsername: "alicedz",
    localWilayaCode: "16",
    localWilayaName: "الجزائر",
    localCommuneName: "الجزائر الوسطى",
    salaryAmount: 85000,
    salaryPayday: 25,
    salaryEmployer: "Enterprise",
    salaryAutoCredit: true,
    lastCreditedMonthYear: "2026-11",
    biometricEnabled: true,
    autoLockTimeoutSeconds: 60,
    hasCompletedPermissionsOnboarding: true,
    savingsWalletBalance: 10000,
    savingsExternalBalance: 5000,
    savingsGoalAmount: 50000,
    savingsHistoryJson: "[]",
    includeAssetsInSavingsTotal: true,
    goldAssetHoldingsJson: "[{\"id\":\"g1\",\"karat\":18,\"grams\":12.5}]",
    binanceHoldingsJson: "[{\"id\":\"b1\",\"symbol\":\"USDT\",\"quantity\":100}]",
    cardHubOrderJson: "[\"CLASSIC\",\"VISA\",\"THIRD\"]",
    classicCardBankStyle: "EDAHABIA",
    classicCardHolderName: "ALICE",
    classicCardExpiry: "11/29",
    visaCardProvider: "DEFAULT",
    visaCardHolderName: "ALICE",
    visaCardExpiry: "08/28",
    visaCardBalance: 250.5,
    thirdCardEnabled: false,
    thirdCardProvider: "BINANCE",
    thirdCardHolderName: "ALICE",
    thirdCardExpiry: "08/28",
    thirdCardBalance: 100.0,
    language: "ar",
    themeMode: "DARK",
    designStyle: "LIQUID_GLASS",
    stealthMode: false,
    breathingGlowEnabled: true,
    screenshotProtectionEnabled: false,
    amoledBlackEnabled: true,
    glassIntensity: "TRANSLUCENT",
    cornerStyle: "PILL",
    fontStylePreference: "MODERN",
    tabularNumbersEnabled: true,
    layoutDensity: "COMFORTABLE",
    reduceMotionEnabled: false,
    powerSavingModeEnabled: false,
    hapticFeedbackEnabled: true,
    stealthOnLaunch: false,
    liquidGlassLabEnabled: true,
    liquidGlassCornerRadiusDp: 28,
    liquidGlassBlurRadiusDp: 24,
    liquidGlassRefractionStrength: 18,
    liquidGlassEdgeFalloff: 0.32,
    liquidGlassLensZoom: 1.06,
    liquidGlassRefractionCurve: 2.5,
    liquidGlassChromaticDispersion: 0.12,
    liquidGlassSpecularStrength: 1.0,
    liquidGlassTintAlpha: 0.44,
    liquidGlassAccentGlowAlpha: 0.28,
    lastBackupTimestamp: 1700000123000,
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").set(fullPrimaryPayload)
  );

  // Full 64-field update matching VaultixCloudRepository.pushPrimarySettings succeeds well within rule expression limits
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      ...fullPrimaryPayload,
      salaryAmount: 92000,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Partial update of appearance, power saving, and Liquid Glass Lab settings succeeds; invalid enum or out-of-range uniform fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      glassIntensity: "SOLID",
      amoledBlackEnabled: false,
      powerSavingModeEnabled: true,
      liquidGlassLabEnabled: false,
      liquidGlassCornerRadiusDp: 20,
      liquidGlassEdgeFalloff: 0.6000000238418579,
      liquidGlassLensZoom: 0.8999999761581421,
      liquidGlassChromaticDispersion: 0.30000001192092896,
      liquidGlassTintAlpha: 0.11999999731779099,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      powerSavingModeEnabled: "yes",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      glassIntensity: "INVALID_INTENSITY",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      liquidGlassLensZoom: 5.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      liquidGlassCornerRadiusDp: "bad",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      visaCardBalance: -5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      savingsExternalBalance: -100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Legacy vault_settings/primary doc with null userId/createdAt is repaired safely on update, while tampering existing createdAt fails
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").set({
      ...fullPrimaryPayload,
      userId: null,
      createdAt: null,
    });
  });
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      ...fullPrimaryPayload,
      userId: ALICE_UID,
      createdAt: new Date(Date.now() - 800),
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      createdAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("assets").set({
      userId: ALICE_UID,
      goldAssetHoldingsJson: "[{\"id\":\"g1\",\"karat\":18,\"grams\":12.5}]",
      binanceHoldingsJson: "[{\"id\":\"b1\",\"symbol\":\"USDT\",\"quantity\":100}]",
      binancePricesJson: "[]",
      binanceLastPriceSyncMillis: 1700000000000,
      squareMarketSnapshotJson: "",
      squareLastPriceSyncMillis: 1700000000000,
      squareDailyBaselineJson: "",
      squarePinnedIdsJson: "[\"EUR\",\"USD\"]",
      squareSyncIntervalMinutes: 60,
      squareEnabledSourceIdsJson: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("sms_sync").set({
      userId: ALICE_UID,
      baridiMobSmsSyncEnabled: true,
      pendingSmsSuggestionsJson: "[]",
      processedSmsKeysJson: "[]",
      smsSyncBaselineTimestampMillis: 0,
      latestSmsBalanceAmount: -1,
      latestSmsBalanceUpdatedAt: 0,
      smsBalanceHistoryJson: "[]",
      detectedSmsTaxesJson: "[]",
      detectedFailedSmsTransactionsJson: "[]",
      dismissedFailedSmsIdsJson: "[]",
      autoAddTaxesEnabled: false,
      autoAddTaxesBaselineMillis: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Legacy doc missing/null userId/createdAt repaired safely via securityRulesDisabled seed + update
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("assets").set({
      userId: "",
      goldAssetHoldingsJson: "[]",
      binanceHoldingsJson: "[]",
      binancePricesJson: "[]",
      binanceLastPriceSyncMillis: 0,
      squareMarketSnapshotJson: "",
      squareLastPriceSyncMillis: 0,
      squareDailyBaselineJson: "",
      squarePinnedIdsJson: "[]",
      squareSyncIntervalMinutes: 60,
      squareEnabledSourceIdsJson: "",
      createdAt: null,
      updatedAt: created,
    });
  });
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("assets").update({
      userId: ALICE_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject unapproved raw secret fields in vault_settings
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      vaultKeysJson: "[{\"secret\":\"1234\"}]",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("sms_sync").update({
      latestSmsBalanceRawSnippet: "Secret SMS body",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Accept encrypted backup envelope only in VAULTIX_ENC_V1 format
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("encrypted_backups").doc("latest").set({
      userId: ALICE_UID,
      format: "VAULTIX_ENC_V1",
      envelopeJson: "{\"vaultixBackupFormat\":\"VAULTIX_ENC_V1\"}",
      appVersion: "1.0.3",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("vault_settings/secrets & archived_sms: encrypted owner-only storage and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 5000);

  // Secrets: valid create, update, get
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

  // Reject unapproved format or extra plaintext card field in secrets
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

  // Cross-user and unauthenticated denials for secrets
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("secrets").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("secrets").get());

  // Archived SMS: create, list, update (optional fields omitted or provided)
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

  // Reject @DocumentId "id" injection and negative values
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

  // Cross-user and unauthenticated denials for archived_sms
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("archived_sms").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("archived_sms").get());
});

test("vaultix/state web vault: owner-only CRUD, strict AES-GCM envelope, and secret exclusion", async () => {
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

  // Reject unauthenticated & cross-user access
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").set({
      ...validState,
      userId: BOB_UID,
    })
  );

  // Reject plaintext secrets / raw PIN injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").update({
      pin: "1234",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject negative baseBalance or malformed envelope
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

  // Reject createdAt tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaultix").doc("state").update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Developer console: app_config/developer bootstrap, transfer, unverified denial, and hidden email", async () => {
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

  // Unauthenticated, regular user, and unverified email are denied even before doc exists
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

  // Verified initial developer can check missing doc and bootstrap with lowercase initial email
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

  // Invalid email format or uppercase rejected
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

  // Transfer developer email -> old email immediately loses access, new verified email gains it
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

  // Seed developer config
  await assertSucceeds(
    devDb.collection("app_config").doc("developer").set({
      developerEmail: "charfeddine23aa@gmail.com",
      updatedByUid: "dev_uid_1",
      updatedAt: created,
    })
  );

  // app_users: owners write/read their own zero-PII record; cannot include PII; cannot list others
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

  // app_error_reports: authenticated user can create OPEN report only; cannot read/list/update/delete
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

  // Verified developer can list, resolve, and delete reports (cannot tamper message)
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
