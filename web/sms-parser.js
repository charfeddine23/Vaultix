import { devFingerprint } from "./cloud-sync-telemetry.js";

    // ------------------------------------------------------------------
    // 9. BARIDIMOB SMS MANUAL PARSER (Web Test Parity)
    // ------------------------------------------------------------------
    export function analyzeSmsText(rawBody) {
      const text = String(rawBody || "").trim();
      if (!text) return null;
      const lower = text.toLowerCase();
      const otpHit = /(otp|code de confirmation|verification code|رمز التحقق|كود التفعيل)/i.test(lower);
      if (otpHit) return { ignored: true, reasonEn: "OTP / Verification Code Ignored", reasonAr: "تم تجاهل رمز التحقق OTP" };

      const balMatch = text.match(/(?:solde|nouveau solde|bal|رصيد(?:كم)?)\s*[:=]?\s*([0-9\s.,]+)\s*(?:dzd|da|دج)?/i);
      const amtMatch = text.match(/(?:montant|retrait|paiement|débit|debit|crédit|credit|virement|مبلغ|سحب|دفع|تحويل|استلام)\s*[:=]?\s*([0-9\s.,]+)\s*(?:dzd|da|دج)?/i)
        || text.match(/([0-9]+(?:[.,\s][0-9]{2,3})*)\s*(?:dzd|da|دج)/i);
      const parseAmt = (m) => m ? Number(String(m[1]).replace(/\s+/g, "").replace(",", ".")) || 0 : 0;
      const extractedBalance = balMatch ? parseAmt(balMatch) : null;
      const amount = amtMatch ? parseAmt(amtMatch) : 0;

      const isCredit = /(crédit|credit|reçu|recu|virement reçu|virement recu|alimentation|تم شحن|استلام|إيداع|تحويل وارد)/i.test(lower);
      const hasFee = /(frais|taxe|commission|timbre|رسوم|ضريبة|عمولة|اقتطاع)/i.test(lower);
      const isFailed = /(échoué|echoue|echec|annulé|annule|rejeté|فشل|ملغاة|مرفوضة)/i.test(lower);

      let cat = "other";
      if (/mobilis|ooredoo|djezzy|idoom|4g|internet|اتصالات|تعبئة/.test(lower)) cat = "internet";
      else if (/sonelgaz|seaal|eau|électricité|كهرباء|غاز|ماء/.test(lower)) cat = "utilities";
      else if (hasFee) cat = "taxes_fees";
      else if (!isCredit) cat = "shopping";
      else cat = "transfer";

      return {
        id: `web_sms_${devFingerprint("SMS", "manual", lower)}`,
        sender: "ALG Poste",
        rawBody: text,
        amount,
        isExpense: !isCredit,
        suggestedCategory: cat,
        suggestedTitleEn: isCredit ? "BaridiMob Credit Alert" : (hasFee ? "BaridiMob Fee / Tax" : "BaridiMob Debit Alert"),
        suggestedTitleAr: isCredit ? "إشعار رصيد بريدي موب" : (hasFee ? "رسوم / ضريبة بريدي موب" : "عملية خصم بريدي موب"),
        receivedAtMillis: Date.now(),
        extractedBalance,
        hasExplicitFeeKeyword: hasFee,
        isFailed
      };
    }

