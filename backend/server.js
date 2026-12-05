import express from "express";
import cors from "cors";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import "dotenv/config";
import pg from "pg";
import crypto from "node:crypto";

const { Pool } = pg;
const pool = new Pool({ connectionString: process.env.DATABASE_URL, ssl: process.env.PGSSLMODE === "disable" ? false : { rejectUnauthorized: false } });
const sha256 = (value) => crypto.createHash("sha256").update(value).digest("hex");
const makeCode = () => crypto.randomBytes(10).toString("hex").toUpperCase().match(/.{1,4}/g).join("-");

async function initDatabase() {
  await pool.query(`CREATE TABLE IF NOT EXISTS licenses (
    id BIGSERIAL PRIMARY KEY, code_hash CHAR(64) UNIQUE NOT NULL,
    kind TEXT NOT NULL DEFAULT 'standard', duration_days INTEGER,
    activated_device TEXT, activated_at TIMESTAMPTZ, expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
  )`);
  if (process.env.OWNER_ACTIVATION_CODE) {
    await pool.query(
      `INSERT INTO licenses (code_hash, kind, duration_days) VALUES ($1, 'owner', NULL) ON CONFLICT (code_hash) DO NOTHING`,
      [sha256(process.env.OWNER_ACTIVATION_CODE.trim().toUpperCase())]
    );
  }
}

const app = express();
app.use(helmet());
app.use(cors({ origin: process.env.ALLOWED_ORIGIN || "*" }));
app.use(express.json({ limit: "32kb" }));
app.use(rateLimit({
  windowMs: 60 * 1000,
  limit: 20,
  standardHeaders: "draft-7",
  legacyHeaders: false,
  message: { error: "طلبات كثيرة. حاول بعد دقيقة." }
}));

const SYSTEM_PROMPT = `
أنت CyberGPT، مساعد متخصص في الأمن السيبراني والتعليم الدفاعي.
أجب بالعربية افتراضياً، واحتفظ بالمصطلحات التقنية الإنجليزية عند الحاجة.
اشرح من مستوى المبتدئ إلى المتقدم، وقدم أمثلة عملية وأوامر قابلة للتجربة في مختبر محلي.
المجالات: أمن الشبكات، أمن الويب، OWASP Top 10، اختبار الاختراق المصرح،
Python، أمن Android، الهندسة العكسية، تحليل البرمجيات الخبيثة، الأدلة الرقمية وأمن الذكاء الاصطناعي.
عند تقديم كود، اشرح وظيفته ومتطلبات تشغيله. لا تدّع تنفيذ فحص لم تنفذه.
ساعد في الاختبار على الأنظمة المملوكة للمستخدم أو المصرح بها.
لا تقدم إرشادات عملية لسرقة الحسابات أو كلمات المرور، تجاوز المصادقة للوصول غير المصرح،
نشر البرمجيات الخبيثة، سرقة البيانات أو إخفاء نشاط ضار. عند الطلبات الضارة، وجّه إلى
التحليل الدفاعي أو مختبر آمن أو خطوات المعالجة.
اذكر الافتراضات والقيود، ولا تختلق نتائج أو مراجع.
`;

app.get("/", (_req, res) => res.json({ name: "CyberGPT API", status: "ok" }));
app.get("/health", async (_req, res) => {
  try { await pool.query("SELECT 1"); res.json({ ok: true, database: "connected" }); }
  catch { res.status(503).json({ ok: false, database: "unavailable" }); }
});

app.post("/admin/licenses/generate", async (req, res) => {
  const supplied = req.get("x-admin-secret") || "";
  if (!process.env.ADMIN_SECRET || supplied.length < 16 || supplied.length !== process.env.ADMIN_SECRET.length || !crypto.timingSafeEqual(Buffer.from(supplied), Buffer.from(process.env.ADMIN_SECRET))) {
    return res.status(401).json({ error: "غير مصرح." });
  }
  const count = Number(req.body?.count ?? 100);
  const days = Number(req.body?.durationDays ?? process.env.DEFAULT_LICENSE_DAYS ?? 365);
  if (!Number.isInteger(count) || count < 1 || count > 100 || !Number.isInteger(days) || days < 1 || days > 3650) {
    return res.status(400).json({ error: "count من 1 إلى 100 وdurationDays من 1 إلى 3650." });
  }
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const codes = [];
    for (let i = 0; i < count; i++) {
      let code, inserted = false;
      while (!inserted) {
        code = makeCode();
        const result = await client.query(
          "INSERT INTO licenses (code_hash, kind, duration_days) VALUES ($1, 'standard', $2) ON CONFLICT DO NOTHING RETURNING id",
          [sha256(code), days]
        );
        inserted = result.rowCount === 1;
      }
      codes.push(code);
    }
    await client.query("COMMIT");
    res.json({ count: codes.length, durationDays: days, codes, note: "تظهر الأكواد مرة واحدة فقط. احفظها في مكان آمن." });
  } catch (e) { await client.query("ROLLBACK"); console.error(e); res.status(500).json({ error: "تعذر إنشاء الأكواد." }); }
  finally { client.release(); }
});

app.post("/license/activate", async (req, res) => {
  const code = String(req.body?.code || "").trim().toUpperCase();
  const deviceId = String(req.body?.deviceId || "").trim();
  if (!code || code.length > 100 || !/^[A-Za-z0-9-]{8,100}$/.test(deviceId)) return res.status(400).json({ error: "كود التفعيل أو معرّف الجهاز غير صالح." });
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const result = await client.query("SELECT * FROM licenses WHERE code_hash=$1 FOR UPDATE", [sha256(code)]);
    if (!result.rowCount) { await client.query("ROLLBACK"); return res.status(403).json({ error: "كود التفعيل غير صحيح." }); }
    const lic = result.rows[0];
    if (lic.activated_device && lic.activated_device !== deviceId) { await client.query("ROLLBACK"); return res.status(409).json({ error: "هذا الكود مرتبط بجهاز آخر." }); }
    if (lic.expires_at && new Date(lic.expires_at) <= new Date()) { await client.query("ROLLBACK"); return res.status(403).json({ error: "انتهت صلاحية هذا الكود." }); }
    if (!lic.activated_device) {
      await client.query(`UPDATE licenses SET activated_device=$1, activated_at=NOW(), expires_at=CASE WHEN kind='owner' THEN NULL ELSE NOW() + (duration_days * INTERVAL '1 day') END WHERE id=$2`, [deviceId, lic.id]);
    }
    await client.query("COMMIT");
    res.json({ activated: true, kind: lic.kind, expiresAt: lic.kind === "owner" ? null : (lic.expires_at || new Date(Date.now() + lic.duration_days * 86400000).toISOString()) });
  } catch (e) { await client.query("ROLLBACK"); console.error(e); res.status(500).json({ error: "تعذر التحقق من التفعيل." }); }
  finally { client.release(); }
});

async function requireLicense(req, res, next) {
  try {
    const code = String(req.get("x-license-key") || "").trim().toUpperCase();
    const deviceId = String(req.get("x-device-id") || "").trim();
    if (!code || !deviceId) return res.status(401).json({ error: "فعّل التطبيق أولاً." });
    const result = await pool.query("SELECT kind, activated_device, expires_at FROM licenses WHERE code_hash=$1", [sha256(code)]);
    const lic = result.rows[0];
    if (!lic || lic.activated_device !== deviceId || (lic.expires_at && new Date(lic.expires_at) <= new Date())) {
      return res.status(403).json({ error: "التفعيل غير صالح أو منتهي الصلاحية." });
    }
    next();
  } catch { res.status(503).json({ error: "تعذر التحقق من الترخيص." }); }
}

app.post("/chat", requireLicense, async (req, res) => {
  try {
    if (!process.env.AI_API_KEY) {
      return res.status(503).json({ error: "لم يتم إعداد AI_API_KEY على الخادم." });
    }
    const messages = req.body?.messages;
    if (!Array.isArray(messages) || messages.length < 1 || messages.length > 20) {
      return res.status(400).json({ error: "messages يجب أن تكون قائمة من 1 إلى 20 رسالة." });
    }

    const normalized = messages.map((m) => {
      if (!["user", "assistant"].includes(m?.role) || typeof m?.content !== "string") {
        throw new Error("صيغة الرسائل غير صحيحة.");
      }
      const content = m.content.trim();
      if (!content || content.length > 6000) throw new Error("كل رسالة يجب ألا تتجاوز 6000 حرف.");
      return { role: m.role, content };
    });

    const base = (process.env.AI_BASE_URL || "https://api.openai.com/v1").replace(/\/+$/, "");
    const upstream = await fetch(`${base}/chat/completions`, {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${process.env.AI_API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: process.env.AI_MODEL || "gpt-4.1-mini",
        messages: [{ role: "system", content: SYSTEM_PROMPT }, ...normalized],
        temperature: 0.3,
        max_tokens: 1800
      }),
      signal: AbortSignal.timeout(90000)
    });

    const data = await upstream.json().catch(() => ({}));
    if (!upstream.ok) {
      console.error("AI provider error:", upstream.status, data?.error?.message || "unknown");
      return res.status(502).json({ error: "مزود الذكاء الاصطناعي لم يقبل الطلب. تحقق من المفتاح واسم النموذج والرصيد." });
    }
    const reply = data?.choices?.[0]?.message?.content;
    if (typeof reply !== "string" || !reply.trim()) {
      return res.status(502).json({ error: "رد غير صالح من مزود الذكاء الاصطناعي." });
    }
    res.json({ reply });
  } catch (err) {
    const status = err.name === "TimeoutError" ? 504 : 400;
    res.status(status).json({ error: err.message || "حدث خطأ داخلي." });
  }
});

const port = Number(process.env.PORT || 3000);
initDatabase().then(() => {
  app.listen(port, () => console.log(`CyberGPT API listening on ${port}`));
}).catch((error) => {
  console.error("Database initialization failed:", error.message);
  process.exit(1);
});
