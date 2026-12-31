import { normalizeAvatarBase64 } from "./helpers.js";

    // ------------------------------------------------------------------
    // 2. CRYPTOGRAPHY ENGINE (Parity with VaultCryptoManager.kt)
    // ------------------------------------------------------------------
    export const vaultCrypto = {
      b64Encode(bytes) {
        let bin = "";
        const chunk = 0x8000;
        for (let i = 0; i < bytes.length; i += chunk) {
          bin += String.fromCharCode(...bytes.subarray(i, i + chunk));
        }
        return btoa(bin);
      },
      b64Decode(b64) {
        const bin = atob(b64);
        const out = new Uint8Array(bin.length);
        for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
        return out;
      },
      randBytes(len) {
        const a = new Uint8Array(len);
        crypto.getRandomValues(a);
        return a;
      },
      async deriveCloudUidKey(uid, saltBytes) {
        const enc = new TextEncoder();
        const saltKey = await crypto.subtle.importKey("raw", saltBytes, { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
        const prk = await crypto.subtle.sign("HMAC", saltKey, enc.encode("VaultixCloudEnvelopeDomainV1:" + uid));
        const prkKey = await crypto.subtle.importKey("raw", prk, { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
        const aesBytes = await crypto.subtle.sign("HMAC", prkKey, new Uint8Array([0x01]));
        return crypto.subtle.importKey("raw", aesBytes, { name: "AES-GCM" }, false, ["encrypt", "decrypt"]);
      },
      async encryptCloudSecretsV1(uid, payloadObj) {
        const enc = new TextEncoder();
        const encryptPayload = async (obj) => {
          const salt = this.randBytes(16);
          const iv = this.randBytes(12);
          const key = await this.deriveCloudUidKey(uid, salt);
          const aad = enc.encode("VaultixCloudSecretsV1:" + uid);
          const pt = enc.encode(JSON.stringify(obj));
          const ct = await crypto.subtle.encrypt({ name: "AES-GCM", iv, additionalData: aad }, key, pt);
          return JSON.stringify({
            vaultixCloudSecretsFormat: "VAULTIX_CLOUD_SECRETS_V1",
            saltB64: this.b64Encode(salt),
            ivB64: this.b64Encode(iv),
            ciphertextB64: this.b64Encode(new Uint8Array(ct))
          });
        };
        const cleanAvatar = normalizeAvatarBase64(payloadObj?.avatarBase64 || "");
        const withAvatar = await encryptPayload({
          ...payloadObj,
          latestSmsBalanceRawSnippet: String(payloadObj?.latestSmsBalanceRawSnippet || "").slice(0, 1000),
          avatarBase64: cleanAvatar.length <= 260000 ? cleanAvatar : ""
        });
        if (withAvatar.length <= 940000) return withAvatar;
        const withoutAvatar = await encryptPayload({
          ...payloadObj,
          latestSmsBalanceRawSnippet: String(payloadObj?.latestSmsBalanceRawSnippet || "").slice(0, 1000),
          avatarBase64: ""
        });
        if (withoutAvatar.length > 940000) {
          throw new Error("Encrypted cloud secrets envelope exceeds Firestore safety limit.");
        }
        return withoutAvatar;
      },
      async decryptCloudSecretsV1(uid, envelopeJson) {
        if (!envelopeJson || !uid) return null;
        const env = typeof envelopeJson === "string" ? JSON.parse(envelopeJson) : envelopeJson;
        if (!env || env.vaultixCloudSecretsFormat !== "VAULTIX_CLOUD_SECRETS_V1") return null;
        const salt = this.b64Decode(env.saltB64);
        const iv = this.b64Decode(env.ivB64);
        const ct = this.b64Decode(env.ciphertextB64);
        const key = await this.deriveCloudUidKey(uid, salt);
        const aad = new TextEncoder().encode("VaultixCloudSecretsV1:" + uid);
        const pt = await crypto.subtle.decrypt({ name: "AES-GCM", iv, additionalData: aad }, key, ct);
        return JSON.parse(new TextDecoder().decode(pt));
      },
      async encryptCloudTextV1(uid, plain) {
        if (!uid || plain == null || plain === "") return "";
        const salt = this.randBytes(16);
        const iv = this.randBytes(12);
        const key = await this.deriveCloudUidKey(uid, salt);
        const aad = new TextEncoder().encode("VaultixCloudTextV1:" + uid);
        const ct = await crypto.subtle.encrypt({ name: "AES-GCM", iv, additionalData: aad }, key, new TextEncoder().encode(String(plain)));
        return "v1_cloud$" + this.b64Encode(salt) + "$" + this.b64Encode(iv) + "$" + this.b64Encode(new Uint8Array(ct));
      },
      async decryptCloudTextV1(uid, encoded) {
        if (!encoded || typeof encoded !== "string") return "";
        if (!encoded.startsWith("v1_cloud$")) return encoded;
        const parts = encoded.split("$");
        if (parts.length !== 4) return encoded;
        try {
          const salt = this.b64Decode(parts[1]);
          const iv = this.b64Decode(parts[2]);
          const ct = this.b64Decode(parts[3]);
          const key = await this.deriveCloudUidKey(uid, salt);
          const aad = new TextEncoder().encode("VaultixCloudTextV1:" + uid);
          const pt = await crypto.subtle.decrypt({ name: "AES-GCM", iv, additionalData: aad }, key, ct);
          return new TextDecoder().decode(pt);
        } catch {
          return "[Encrypted]";
        }
      },
      async encryptBackupV1(passphrase, backupObj) {
        const enc = new TextEncoder();
        const salt = this.randBytes(16);
        const iv = this.randBytes(12);
        const baseKey = await crypto.subtle.importKey("raw", enc.encode(passphrase), "PBKDF2", false, ["deriveKey"]);
        const aesKey = await crypto.subtle.deriveKey(
          { name: "PBKDF2", salt, iterations: 120000, hash: "SHA-256" },
          baseKey,
          { name: "AES-GCM", length: 256 },
          false,
          ["encrypt"]
        );
        const aad = enc.encode("VaultixBackupV1");
        const ct = await crypto.subtle.encrypt({ name: "AES-GCM", iv, additionalData: aad }, aesKey, enc.encode(JSON.stringify(backupObj)));
        return JSON.stringify({
          vaultixBackupFormat: "VAULTIX_ENC_V1",
          kdf: "PBKDF2WithHmacSHA256",
          iterations: 120000,
          saltB64: this.b64Encode(salt),
          ivB64: this.b64Encode(iv),
          ciphertextB64: this.b64Encode(new Uint8Array(ct))
        });
      },
      async decryptBackupV1(passphrase, envelopeJson) {
        const env = typeof envelopeJson === "string" ? JSON.parse(envelopeJson) : envelopeJson;
        if (!env || env.vaultixBackupFormat !== "VAULTIX_ENC_V1") {
          throw new Error("Unsupported backup format");
        }
        const enc = new TextEncoder();
        const salt = this.b64Decode(env.saltB64);
        const iv = this.b64Decode(env.ivB64);
        const ct = this.b64Decode(env.ciphertextB64);
        const iterations = Number(env.iterations || 120000);
        const baseKey = await crypto.subtle.importKey("raw", enc.encode(passphrase), "PBKDF2", false, ["deriveKey"]);
        const aesKey = await crypto.subtle.deriveKey(
          { name: "PBKDF2", salt, iterations, hash: "SHA-256" },
          baseKey,
          { name: "AES-GCM", length: 256 },
          false,
          ["decrypt"]
        );
        const aad = enc.encode("VaultixBackupV1");
        const pt = await crypto.subtle.decrypt({ name: "AES-GCM", iv, additionalData: aad }, aesKey, ct);
        return JSON.parse(new TextDecoder().decode(pt));
      },
      async deriveWebPinBits(pin, saltBytes, iterations = 150000) {
        const baseKey = await crypto.subtle.importKey("raw", new TextEncoder().encode(pin), "PBKDF2", false, ["deriveBits"]);
        const bits = await crypto.subtle.deriveBits({ name: "PBKDF2", salt: saltBytes, iterations, hash: "SHA-256" }, baseKey, 256);
        return new Uint8Array(bits);
      },
      async encryptWebSecretsEnvelope(pin, uid, payloadObj) {
        const salt = this.randBytes(16);
        const iv = this.randBytes(12);
        const bits = await this.deriveWebPinBits(pin, salt, 150000);
        const key = await crypto.subtle.importKey("raw", bits, { name: "AES-GCM" }, false, ["encrypt"]);
        const verifier = new Uint8Array(await crypto.subtle.digest("SHA-256", new Uint8Array([...bits, ...new TextEncoder().encode(uid || "guest")])));
        const aad = new TextEncoder().encode("vaultix:web:v1:aes-256-gcm");
        const ct = await crypto.subtle.encrypt({ name: "AES-GCM", iv, additionalData: aad }, key, new TextEncoder().encode(JSON.stringify(payloadObj)));
        return {
          format: "VAULTIX_WEB_GCM_V1",
          kdf: "PBKDF2-SHA256",
          iterations: 150000,
          saltB64: this.b64Encode(salt),
          ivB64: this.b64Encode(iv),
          ciphertextB64: this.b64Encode(new Uint8Array(ct)),
          pinVerifierB64: this.b64Encode(verifier),
          updatedEpochMs: Date.now()
        };
      },
      async decryptWebSecretsEnvelope(pin, uid, env) {
        if (!env || env.format !== "VAULTIX_WEB_GCM_V1") return null;
        const salt = this.b64Decode(env.saltB64);
        const iv = this.b64Decode(env.ivB64);
        const ct = this.b64Decode(env.ciphertextB64);
        const bits = await this.deriveWebPinBits(pin, salt, Number(env.iterations || 150000));
        const verifier = this.b64Encode(new Uint8Array(await crypto.subtle.digest("SHA-256", new Uint8Array([...bits, ...new TextEncoder().encode(uid || "guest")]))));
        if (verifier !== env.pinVerifierB64) throw new Error("INVALID_PIN");
        const key = await crypto.subtle.importKey("raw", bits, { name: "AES-GCM" }, false, ["decrypt"]);
        const aad = new TextEncoder().encode("vaultix:web:v1:aes-256-gcm");
        const pt = await crypto.subtle.decrypt({ name: "AES-GCM", iv, additionalData: aad }, key, ct);
        return JSON.parse(new TextDecoder().decode(pt));
      }
    };

    export const idbKeyStore = {
      async _openDb() {
        return new Promise((resolve, reject) => {
          if (!window.indexedDB) return reject(new Error("IDB unavailable"));
          const req = indexedDB.open("vaultix_web_keystore", 1);
          req.onupgradeneeded = () => {
            if (!req.result.objectStoreNames.contains("keys")) req.result.createObjectStore("keys");
          };
          req.onsuccess = () => resolve(req.result);
          req.onerror = () => reject(req.error || new Error("IDB error"));
        });
      },
      async getOrCreateKey() {
        const db = await this._openDb();
        const existing = await new Promise((resolve) => {
          const tx = db.transaction("keys", "readonly");
          const req = tx.objectStore("keys").get("local_guest_aes");
          req.onsuccess = () => resolve(req.result || null);
          req.onerror = () => resolve(null);
        });
        if (existing) return existing;
        const fresh = await crypto.subtle.generateKey({ name: "AES-GCM", length: 256 }, false, ["encrypt", "decrypt"]);
        await new Promise((resolve, reject) => {
          const tx = db.transaction("keys", "readwrite");
          tx.objectStore("keys").put(fresh, "local_guest_aes");
          tx.oncomplete = () => resolve();
          tx.onerror = () => reject(tx.error);
        });
        return fresh;
      },
      async encrypt(obj) {
        const key = await this.getOrCreateKey();
        const iv = vaultCrypto.randBytes(12);
        const aad = new TextEncoder().encode("vaultix:guest:local:v1");
        const pt = new TextEncoder().encode(JSON.stringify(obj));
        const ct = await crypto.subtle.encrypt({ name: "AES-GCM", iv, additionalData: aad }, key, pt);
        return { v: 1, ivB64: vaultCrypto.b64Encode(iv), ctB64: vaultCrypto.b64Encode(new Uint8Array(ct)) };
      },
      async decrypt(env) {
        if (!env || !env.ivB64 || !env.ctB64) return null;
        const key = await this.getOrCreateKey();
        const iv = vaultCrypto.b64Decode(env.ivB64);
        const ct = vaultCrypto.b64Decode(env.ctB64);
        const aad = new TextEncoder().encode("vaultix:guest:local:v1");
        const pt = await crypto.subtle.decrypt({ name: "AES-GCM", iv, additionalData: aad }, key, ct);
        return JSON.parse(new TextDecoder().decode(pt));
      }
    };

