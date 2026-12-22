# راهنمای کامل انتشار «GODgym» در Google Play

## کارهایی که همین الان داخل پروژه انجام شد ✅
- **نام و شناسه یکتا مطابق قوانین گوگل‌پلی:**
  - `app_name`: `GODgym` (۶ کاراکتر، بدون ایموجی/تبلیغات)
  - `applicationId`: `com.aistudio.sportsnutrition.kzvprm`
  - مجوزها: فقط `INTERNET` (حداقل مجوز ممکن، بدون مجوز حافظه/دوربین/مکان)
- **قابلیت حذف دائم حساب و داده‌ها داخل اپ (الزام قطعی گوگل‌پلی):** دکمه «حذف دائم حساب و تمام اطلاعات» در تب **پروفایل** اضافه شد که همه کالکشن‌های Firestore و لینک مربیگری کاربر را پاک می‌کند و حساب Firebase Auth را حذف می‌کند.
- **سیاست حریم خصوصی و سلب مسئولیت پزشکی داخل اپ:** کارت و دیالوگ کامل در تب **پروفایل**، یادآوری زیر صفحه ورود و بنر آموزشی بالای تب **پزشک هوشمند**.
- **فایل آماده صفحه حریم خصوصی:** `PRIVACY_POLICY.html` در ریشه پروژه آماده آپلود روی GitHub Pages یا هر هاست رایگان.

---

## مراحلی که فقط با حساب شخصی Google Play شما قابل انجام است

### ۱) میزبانی لینک Privacy Policy
1. ایمیل `support@example.com` داخل فایل `PRIVACY_POLICY.html` را با ایمیل پشتیبانی خودتان جایگزین کنید.
2. فایل را روی **GitHub Pages**، **Cloudflare Pages** یا وب‌سایت خودتان قرار دهید و آدرس `https://...` آن را ذخیره کنید.

### ۲) ساخت فایل امضاشده `.aab`
- از منوی **Settings** در AI Studio خروجی **AAB** بگیرید، **یا** پروژه را به GitHub/ZIP منتقل کرده و در Android Studio با کلید انتشار (`Upload Key`) از مسیر **Build > Generate Signed App Bundle / APK > Android App Bundle** فایل `.aab` بسازید.

### ۳) ساخت اپ در Google Play Console
1. وارد [play.google.com/console](https://play.google.com/console) شوید (پرداخت هزینه یک‌باره ۲۵ دلار و احراز هویت).
2. روی **Create app** کلیک کنید:
   - نام: `GODgym`
   - زبان پیش‌فرض: `Persian (fa)`
   - نوع: `App` / `Free`
3. برای حساب‌های شخصی جدید: پیش از دسترسی Production باید **Closed Testing** با حداقل **۱۲ تستر به مدت ۱۴ روز** انجام شود.

### ۴) اتصال کلید امضای گوگل‌پلی به Firebase (بسیار مهم)
1. در Play Console بروید به: **Test and release > App integrity > App signing**.
2. مقادیر **SHA-1** و **SHA-256** گواهی *App signing key* را کپی کنید.
3. در **Firebase Console > Project settings > Your apps (Android)** هر دو مقدار را اضافه کنید و در صورت تغییر، فایل `google-services.json` را به‌روز نگه دارید.
   - بدون این مرحله، ورود با گوگل (`Google Sign-In`) روی نسخه دانلودشده از Play Store خطا می‌دهد.

### ۵) متن‌های آماده Store Listing
- **عنوان (Title — حداکثر ۳۰ کاراکتر):**
  `GODgym`
- **توضیح کوتاه (Short description — حداکثر ۸۰ کاراکتر):**
  `برنامه تغذیه ورزشی علمی، جایگزین هوشمند غذا، ردیاب آب و تحلیل هفتگی`
- **توضیح کامل (Full description):**
  > GODgym یک دستیار علمی برنامه‌ریزی تغذیه ورزشی است که محاسبات BMR، TDEE، درشت‌مغذی‌ها، فیبر، الکترولیت و آب را بر پایه مراجع معتبر تغذیه ورزشی (Eric Helms، IOC، NSCA و Dan Benardot) انجام می‌دهد.
  >
  > امکانات کلیدی:
  > • چرخش ۷ روزه وعده‌های غذایی با فیلتر عدم تحمل لاکتوز، گلوتن، کبد چرب و دیابت
  > • موتور جایگزینی هوشمند غذا و یادگیری غذاها و رشته‌های جدید با هوش مصنوعی
  > • تحلیل و کالیبراسیون خودکار هفتگی بر اساس روند وزن و پایبندی
  > • حافظه بازخورد 👍/👎 برای شخصی‌سازی پیشنهادها
  > • ردیاب آب تعاملی، لیست خرید هفتگی و پنل اتصال شاگرد و مربی
  > • همگام‌سازی ابری امن با حساب گوگل و امکان حذف دائم حساب داخل برنامه
  >
  > توجه مهم پزشکی: این برنامه صرفاً برای آموزش و برنامه‌ریزی تغذیه ورزشی طراحی شده و جایگزین مشاوره، تشخیص یا درمان پزشک نیست.

### ۶) پاسخ‌های آماده فرم‌های Policy در Play Console
- **Data safety:**
  - *Data collected:* Name, Email address, User IDs, Fitness info (weight/height/workouts), App interactions (meal logs, feedback, AI chat messages).
  - *Encrypted in transit:* Yes
  - *Can users request data deletion:* Yes (دکمه حذف دائم داخل تب پروفایل)
  - *Shared with third parties for ads:* No
  - *Third-party SDK/processors:* Firebase Auth, Cloud Firestore, Firebase AI Logic (Gemini).
- **Health apps declaration:**
  - انتخاب کنید: **Nutrition and weight management** و **Fitness and exercise**.
  - ابزار تشخیص پزشکی / Medical device: **No**.
- **Account deletion URL:** می‌توانید همان URL صفحه `PRIVACY_POLICY.html` را که بخش حذف حساب دارد وارد کنید.
- **App content / Ads:** Contains ads = **No** (اگر تبلیغ ندارید).
- **Target audience:** **18+** (توصیه‌شده برای اپ‌های تغذیه و محاسبه کالری).
- **Store graphics مورد نیاز:**
  - آیکون ۵۱۲×۵۱۲ PNG
  - Feature Graphic: ۱۰۲۴×۵۰۰ PNG
  - حداقل ۲ اسکرین‌شات موبایل (داشبورد، برنامه غذایی، پزشک هوشمند، آمار هفتگی)
