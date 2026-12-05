# CyberGPT — Android + Cloud AI + Licensing

مشروع Android أولي مع Backend سحابي ونظام تفعيل مربوط بقاعدة PostgreSQL. يحتاج النشر إلى حساب استضافة ومفتاح API؛ لا توجد خدمة مستضافة أو أكواد صالحة قبل إتمام هذه الخطوات.

## 1) نشر Backend وقاعدة البيانات على Render

1. ارفع مجلد المشروع إلى GitHub.
2. في Render أنشئ PostgreSQL Database، ثم Web Service من المستودع.
3. Root Directory: `backend`، Build Command: `npm install`، Start Command: `npm start`.
4. اربط متغير `DATABASE_URL` بعنوان Internal Database URL من قاعدة PostgreSQL.
5. أضف Environment Variables التالية في إعدادات Web Service:
   - `AI_API_KEY`: مفتاح مزود الذكاء الاصطناعي.
   - `AI_BASE_URL`: افتراضياً `https://api.openai.com/v1`.
   - `AI_MODEL`: اسم نموذج متاح لحسابك، افتراضياً `gpt-4.1-mini`.
   - `DATABASE_URL`: رابط PostgreSQL.
   - `ADMIN_SECRET`: سر عشوائي طويل (32 حرفاً أو أكثر).
   - `OWNER_ACTIVATION_CODE`: كود مالك طويل وفريد، ويفضل أحرفاً كبيرة وأرقاماً وشرطات.
   - `DEFAULT_LICENSE_DAYS`: مدة أكواد البيع بالأيام، افتراضياً 365.
   - `PGSSLMODE=require`.
6. عند بدء الخادم ينشئ جدول التراخيص تلقائياً ويضيف كود المالك كترخيص دائم.
7. اختبر `https://YOUR-SERVICE.onrender.com/health`؛ يجب أن يعرض `ok: true` و`database: connected`.

## 2) إنشاء 100 كود بيع

بعد نشر الخادم، نفّذ طلب POST واحد إلى `/admin/licenses/generate` مع ترويسة `x-admin-secret` تساوي `ADMIN_SECRET`:

```bash
curl -X POST https://YOUR-SERVICE.onrender.com/admin/licenses/generate \
  -H 'content-type: application/json' \
  -H 'x-admin-secret: YOUR_ADMIN_SECRET' \
  -d '{"count":100,"durationDays":365}'
```

يرجع الخادم 100 كود مرة واحدة فقط. احفظ الاستجابة في مكان آمن؛ قاعدة البيانات تحتفظ ببصمة SHA-256 فقط ولا يمكن استرجاع الأكواد لاحقاً. غيّر `durationDays` حسب مدة البيع المطلوبة. كود المالك الدائم هو القيمة التي وضعتها في `OWNER_ACTIVATION_CODE`.

## 3) نظام التفعيل

- التطبيق يرسل الكود ومعرّف الجهاز إلى `POST /license/activate`.
- كل كود عادي يرتبط بأول جهاز يفعّله، ويُرفض على جهاز آخر.
- كود المالك دائم ولا تنتهي صلاحيته، ويرتبط أيضاً بأول جهاز يفعّله.
- كل طلب دردشة يرسل `X-License-Key` و`X-Device-Id`، ويتحقق الخادم من الترخيص قبل استخدام مزود AI.
- لا تضع `AI_API_KEY` أو `ADMIN_SECRET` في تطبيق Android.

## 4) بناء APK

ارفع المشروع إلى GitHub وافتح Actions وشغّل **Build CyberGPT APK**، ثم نزّل Artifact باسم `CyberGPT-debug-apk`. لم يتم بناء APK في هذه الحزمة.

بعد تثبيت التطبيق، افتح الإعدادات وضع رابط Backend المنشور كاملاً مثل `https://YOUR-SERVICE.onrender.com`، ثم أدخل كود المالك أو كود البيع في شاشة التفعيل.

## ملاحظات

- هذا ربط برمجي جاهز للنشر، وليس خادماً منشوراً؛ لا أستطيع إنشاء حساب Render أو إدخال مفاتيحك نيابة عنك من هنا.
- احتفظ بنسخة آمنة من أكواد البيع فور توليدها؛ لا يمكن عرضها مرة أخرى من قاعدة البيانات.
- ربط الجهاز عبر Device ID مناسب كبداية لنظام بيع بسيط، لكنه ليس حماية DRM قوية ضد التلاعب بنسخة APK معدلة.
- لا تنفذ هذه النسخة فحوصات Nmap أو تشغيل Python على الخادم؛ ميزتها الحالية دردشة AI فقط.
