# راهنمای آپدیت خودکار، رایگان و بدون USB برای GODgym (Firebase App Distribution)

این پروژه الان یک پایپلاین رسمی و **۱۰۰٪ رایگان گوگل** دارد (`.github/workflows/remote-update-firebase.yml`) تا بعد از یک‌بار نصب، دیگر برای هیچ آپدیتی به کابل USB یا لپ‌تاپ نیاز نداشته باشید.

## مشخصات آماده پروژه شما
- **Firebase Project ID:** `gen-lang-client-0840527334`
- **Firebase Android App ID:** `1:826261242015:android:e1ef02b782d9d0ed6522aa`
- **Package Name:** `com.aistudio.sportsnutrition.kzvprm`
- **ایمیل پیش‌فرض تستر:** `omid.azimipoor@gmail.com`

---

## راه‌اندازی فقط یک‌بار (رایگان — ۵ دقیقه)

### ۱) انتقال پروژه به GitHub
روی دکمه **GitHub** همین چت کلیک کنید و پروژه را داخل یک مخزن (Repository) رایگان GitHub ذخیره کنید.

### ۲) فعال‌سازی Firebase App Distribution
1. وارد [Firebase Console](https://console.firebase.google.com/project/gen-lang-client-0840527334/appdistribution) شوید و روی **Get started** بزنید.
2. در بخش **Testers & Groups** ایمیل خودتان (`omid.azimipoor@gmail.com`) را اضافه کنید.
3. ایمیلی از طرف Firebase دریافت می‌کنید؛ آن را روی گوشی باز کنید و اپلیکیشن رسمی **Firebase App Tester** گوگل را نصب کنید.

### ۳) افزودن کلید امن در GitHub Secrets (برای آپدیت خودکار)
1. در **Firebase Console ← Project settings ← Service accounts** یک کلید JSON جدید بسازید (`Generate new private key`).
2. در مخزن GitHub بروید به **Settings ← Secrets and variables ← Actions ← New repository secret**:
   - نام: `FIREBASE_SERVICE_ACCOUNT_JSON`
   - مقدار: کل متن فایل JSON دانلودشده.
3. *(توصیه مهم برای جلوگیری از خطای امضا و حفظ ورود گوگل):* فایل `debug.keystore` پروژه را به Base64 تبدیل کنید و با نام `DEBUG_KEYSTORE_BASE64` در همان بخش Secrets ذخیره کنید؛ همچنین مطمئن شوید **SHA-1** آن کلید در **Firebase Console ← Project settings ← Your apps** ثبت شده است.
4. *(اختیاری):* اگر می‌خواهید دوستان یا شاگردان هم اعلان آپدیت بگیرند، Secret دیگری به نام `TESTER_EMAILS` بسازید و ایمیل‌ها را با کاما جدا کنید (مثلاً `a@gmail.com,b@gmail.com`).

---

## از این به بعد چطور آپدیت می‌شود؟
هر بار از همینجا پروژه را روی GitHub همگام‌سازی (Sync/Push) کنید:
1. سرور رایگان GitHub به‌صورت خودکار نسخه جدید **GODgym** را می‌سازد.
2. نسخه جدید مستقیماً به **Firebase App Distribution** ارسال می‌شود.
3. روی گوشی شما **اعلان رسمی گوگل/فایربیس** می‌آید: *«نسخه جدید GODgym آماده است»* — با یک لمس و **بدون کابل USB یا لپ‌تاپ** آپدیت می‌شود!

> **نکته:** برای تغییر اعلان‌های داشبورد و نکات علمی روز حتی به نصب نسخه جدید هم نیاز نیست؛ کافیست سند `appConfig/global` را در Cloud Firestore ویرایش کنید تا لحظه‌ای روی گوشی همه کاربران تغییر کند.
