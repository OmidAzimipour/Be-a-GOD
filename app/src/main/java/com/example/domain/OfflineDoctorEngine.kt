package com.example.domain

import java.util.Locale

object OfflineDoctorEngine {

    fun detectScheduleUpdate(userText: String): ScheduleUpdateResult? {
        val textLow = SportsCatalog.normalizeFa(userText)
        val dayPatterns = listOf(
            "شنبه" to "Saturday",
            "یکشنبه" to "Sunday",
            "دوشنبه" to "Monday",
            "سه شنبه" to "Tuesday",
            "چهارشنبه" to "Wednesday",
            "پنج شنبه" to "Thursday",
            "جمعه" to "Friday"
        )
        val matched = dayPatterns.firstOrNull { (fa, _) -> fa in textLow } ?: return null
        val isIntent = listOf("میرم", "تمرین", "باشگاه", "بازی", "ورزش", "ساعت").any { it in textLow }
        if (!isIntent) return null

        val sportName = when {
            "فوتبال" in textLow || "فوتسال" in textLow -> "فوتبال و استقامت"
            "شنا" in textLow || "استخر" in textLow -> "شنا و ورزش‌های آبی"
            "باشگاه" in textLow || "بدنساز" in textLow || "فیتنس" in textLow -> "بدنسازی و پرورش اندام"
            "بوکس" in textLow || "رزمی" in textLow || "کشتی" in textLow -> "ورزش‌های مبارزه‌ای و رزمی"
            else -> "ورزش و تمرین"
        }

        var timeStr = "18:00"
        val timeRegex = Regex("ساعت\\s*(\\d{1,2})(?::(\\d{2}))?")
        val match = timeRegex.find(textLow)
        if (match != null) {
            var h = match.groupValues[1].toIntOrNull() ?: 18
            val m = match.groupValues[2].toIntOrNull() ?: 0
            if (listOf("عصر", "شب", "بعد از ظهر", "بعدازظهر").any { it in textLow } && h < 12) {
                h += 12
            }
            timeStr = String.format(Locale.US, "%02d:%02d", h.coerceIn(0, 23), m.coerceIn(0, 59))
        }
        val alertStr = NutritionEngine.offsetMinutes(timeStr, -30)
        val reply = """
            برنامه ورزشی شما در پرونده به‌روزرسانی شد:
            • روز تمرین: ${matched.first}
            • رشته: $sportName
            • ساعت شروع تمرین: $timeStr
            • یادآوری پیش‌تمرین: ساعت $alertStr

            زمان‌بندی وعده‌های پیش‌تمرین و ریکاوری این روز نیز به‌صورت خودکار کالیبره شد.
        """.trimIndent()

        return ScheduleUpdateResult(matched.second, matched.first, sportName, timeStr, alertStr, reply)
    }

    fun generateClinicalReply(
        profile: UserProfile,
        plan: ClinicalPlan,
        eatenCount: Int,
        waterCups: Int,
        userText: String
    ): String {
        val textLow = SportsCatalog.normalizeFa(userText)

        // A. Fatigue / Hypoglycemia / Low Energy
        val fatigueWords = listOf(
            "بی حال", "حالم خوب نیست", "حالم بد", "خسته ام", "ضعف دارم", "ضعف کردم",
            "انرژی ندارم", "کسلم", "گیجم", "افت قند", "بدحالم", "سرگیجه", "نا ندارم", "رمق ندارم"
        )
        if (fatigueWords.any { it in textLow }) {
            return """
                تحلیل بالینی و نسخه فوری پزشک هوشمند (LEAP & IOC):

                احساس ضعف، بی‌حالی و افت توان در دوره رژیم و ورزش یک واکنش طبیعی فیزیولوژیک است.

                علت‌یابی علمی:
                ۱. افت قند خون (Hypoglycemia - سیستم LEAP): اگر بیش از ۳.۵ ساعت از آخرین وعده گذشته یا کسری ساعتی بالای ۳۰۰ تا ۴۰۰ کالری باشد، گلوکز پلاسما افت می‌کند.
                ۲. کم‌آبی سلولی (پروتکل المپیک IOC): حتی ۱ تا ۲٪ کم‌آبی، توان عضلانی و تمرکز را تا ۱۵٪ کاهش می‌دهد (مصرف آب امروز شما: $waterCups لیوان).
                ۳. خستگی سیستم عصبی مرکزی (CNS Fatigue - هلمز و NSCA).

                نسخه اقدام فوری ۳ دقیقه‌ای:
                • ۱. شارژ سریع گلوکز: ۱ عدد موز رسیده یا ۳ عدد خرما یا ۱ قاشق عسل در آب ولرم (۲۵ تا ۳۰ گرم کربوهیدرات زودهضم).
                • ۲. سرم هیدراتاسیون المپیک: ۵۰۰ میلی‌لیتر آب ولرم + نوک قاشق چایخوری نمک دریا + چند قطره لیموترش.
                • ۳. استراحت کوتاه: ۱۵ دقیقه استراحت تا جذب گلوکز و الکترولیت‌ها.

                توصیه تمرینی: اگر امروز تمرین دارید، آن را ۱.۵ تا ۲ ساعت به تعویق بیندازید یا به استراحت فعال (Active Recovery) اختصاص دهید.
            """.trimIndent()
        }

        // B. Warm Greetings
        val greetings = listOf("سلام", "درود", "چطوری", "خوبی", "صبح بخیر", "عصر بخیر")
        if (greetings.any { textLow == it || textLow.startsWith("$it ") }) {
            return """
                سلام ${profile.name} عزیز!
                روزت پر از انرژی و استمرار.

                وضعیت امروز (${TehranTime.weekdayFa(TehranTime.weekdayEn())}):
                • وعده‌های ثبت‌شده: $eatenCount از ۵ وعده
                • آب مصرفی: $waterCups از ${plan.waterTargetCups} لیوان

                هر سوالی درباره جایگزینی غذا، وعده بعدی یا تنظیم تمرین داری بپرس!
            """.trimIndent()
        }

        // C. Muscle Cramps & Soreness
        if (listOf("گرفتگی", "اسپاسم", "درد عضله", "کوفتگی", "پادرد", "زانو", "درد پا", "گرفته").any { it in textLow }) {
            return """
                راهنمای بالینی رفع اسپاسم و کوفتگی عضلانی (NSCA & IOC):

                علت اصلی گرفتگی یا کوفتگی (DOMS)، ریزآسیب‌های عضلانی و برهم‌خوردن تعادل سدیم-پتاسیم است:

                ۱. آب‌رسانی الکترولیتی: ۵۰۰ میلی‌لیتر آب + کمی نمک دریا و لیموترش.
                ۲. مکمل منیزیم (Magnesium B6): ۱ کپسول ۴۵ دقیقه قبل از خواب جهت رهاسازی انقباض.
                ۳. پروتئین شبانه کازئین (۳۵ گرم): ماست ایسلندی یا پنیر کوتاژ برای ترمیم شبانه.
                ۴. دوش خنک موضعی: ۲ تا ۳ دقیقه آب خنک برای تخلیه لاکتات و کاهش التهاب.
            """.trimIndent()
        }

        // D. Hunger & Cravings
        if (listOf("گشنمه", "گرسنمه", "هوس شیرینی", "اشتها", "گرسنگی").any { it in textLow }) {
            return """
                راهنمای بالینی کنترل اشتها (هرم اریک هلمز - لایه ۲):

                احساس گرسنگی شدید در فاز کات ناشی از افزایش هورمون گرلین (Ghrelin) است:

                ۱. سبزیجات پرحجم و کم‌کالری: یک بشقاب بزرگ خیار، کاهو پیچ، بروکلی یا گوجه با آبلیمو.
                ۲. آب‌درمانی: ۲ لیوان بزرگ آب ولرم بنوشید؛ مغز اغلب تشنگی را به عنوان گرسنگی تفسیر می‌کند.
                ۳. توزیع پروتئین: در هر وعده حداقل ${plan.proteinPerMeal} گرم پروتئین خالص مصرف کنید تا سیگنال سیری ارسال شود.
            """.trimIndent()
        }

        // E. Sleep & Insomnia
        if (listOf("خوابم نمیبره", "بیخوابی", "بدخوابی", "خوابم نمیاد", "خواب").any { it in textLow }) {
            return """
                پروتکل بهداشت خواب و ملاتونین (استاندارد NSCA):

                ۱. قطع محرک‌ها: قهوه و چای پررنگ را حداقل ۶ ساعت قبل از خواب قطع کنید.
                ۲. وعده قبل خواب: ۳۰ تا ۴۰ گرم پروتئین کازئین (ماست ایسلندی یا پنیر کوتاژ) + منیزیم.
                ۳. محیط خواب: تاریکی کامل و دمای خنک (~۱۹ درجه) ترشح ملاتونین و هورمون رشد را به حداکثر می‌رساند.
            """.trimIndent()
        }

        // F. Supplements Hierarchy
        if (listOf("کراتین", "مکمل", "وی", "گلوتامین", "کافئین", "bcaa").any { it in textLow }) {
            return """
                سطح‌بندی علمی مکمل‌ها (IOC & هرم هلمز):

                • سطح A (اثبات‌شده و کاربردی):
                  - کراتین مونوهیدرات: ۳ تا ۵ گرم روزانه با آب فراوان.
                  - پروتئین وی (Whey): ۲۰ تا ۴۰ گرم برای رسیدن آسان به هدف پروتئین و لوسین.
                  - کافئین: ۳ تا ۶ میلی‌گرم به ازای هر کیلوگرم وزن، ۴۵ دقیقه قبل تمرین.
                  - امگا۳ و ویتامین D3: کاهش التهاب و پشتیبانی هورمونی.

                • سطح B (مشروط): بتاآلانین، سیترولین مالات.
                • سطح C (غیرضروری در صورت تامین پروتئین کافی): BCAA و گلوتامین.
            """.trimIndent()
        }

        // G. Off-topic guardrail
        val offTopic = listOf("پایتون", "برنامه نویسی", "سیاست", "فیلم", "سینما", "بازی", "گیم", "هوا چطوره", "هواشناسی", "فلسفه", "شعر")
        if (offTopic.any { it in textLow }) {
            return "من پزشک و دستیار تخصصی تغذیه ورزشی هستم! لطفاً سوال خود را درباره رژیم غذایی، مکمل‌ها، برنامه ورزشی یا سلامت بدنی بپرسید."
        }

        // H. Swap fallback
        IngredientSwapper.checkInstantFoodSwap(userText)?.let { return it }

        // I. Structured athlete status
        val hs = NutritionEngine.calculateHealthScore(profile, plan, eatenCount, waterCups)
        return """
            گزارش بالینی پزشک هوشمند:

            • رشته: ${profile.sportName}
            • هدف روزانه: ${plan.calories} kcal | پروتئین ${plan.protein}g | کربوهیدرات ${plan.carbs}g | چربی ${plan.fats}g
            • آب امروز: $waterCups از ${plan.waterTargetCups} لیوان (${plan.waterLiters} لیتر هدف)
            • نمره سلامت امروز: ${hs.overallScore}/100 (تغذیه ${hs.nutritionScore} | آب ${hs.hydrationScore} | ریکاوری ${hs.recoveryScore} | استمرار ${hs.consistencyScore})
            • سوخت قبل تمرین: ${plan.protocol.preFuel}

            برای نسخه فوری می‌توانید از چیپ‌های آماده استفاده کنید یا نام هر غذایی که ندارید را بنویسید (مثلاً: «مرغ ندارم»).
        """.trimIndent()
    }
}
