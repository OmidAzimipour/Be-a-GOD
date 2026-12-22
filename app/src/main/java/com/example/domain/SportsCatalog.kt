package com.example.domain

object SportsCatalog {

    val catalog: List<SportConfig> = listOf(
        SportConfig(
            id = "bodybuilding",
            name = "بدنسازی و پرورش اندام",
            type = "hypertrophy",
            multiplier = 1.55,
            preFuel = "سیب‌زمینی آب‌پز یا اوتمیل + موز + سفیده تخم‌مرغ + قهوه تلخ",
            postFuel = "فیله مرغ یا گوشت گریل + برنج کته یا نان جو + سالاد",
            alert = "۳۰ دقیقه تا شروع تمرین باشگاه! ساک، آب و سوخت پیش‌تمرین را بردار."
        ),
        SportConfig(
            id = "football",
            name = "فوتبال و فوتسال",
            type = "endurance_intermittent",
            multiplier = 1.65,
            preFuel = "آب هیدراتاسیون الکترولیت (نمک دریا و لیمو) + ۱ موز + ۳ عدد خرما",
            postFuel = "سینه مرغ یا ماهی با برنج + ماست و سالاد جهت ریکاوری عضلات پا",
            alert = "۳۰ دقیقه تا مسابقه یا تمرین فوتبال! آب و الکترولیت‌ها را تامین کن."
        ),
        SportConfig(
            id = "swimming",
            name = "شنا و ورزش‌های آبی",
            type = "fullbody_cardio",
            multiplier = 1.65,
            preFuel = "موز + ۲ عدد خرما + آب ولرم (هضم فوق‌العاده سریع بدون احساس سنگینی در آب)",
            postFuel = "سوپ غلیظ مرغ و جو + برنج و فیله ماهی (جلوگیری از اشتهای کاذب بعد از استخر)",
            alert = "۳۰ دقیقه تا رفتن به استخر و تمرین شنا! معده نباید سنگین باشد."
        ),
        SportConfig(
            id = "martial_arts",
            name = "بوکس، کشتی و ورزش‌های رزمی",
            type = "explosive_power",
            multiplier = 1.70,
            preFuel = "سیب‌زمینی پخته + عسل و قهوه اسپرسو (انرژی انفجاری)",
            postFuel = "پروتئین بالا با برنج و سبزیجات آنتی‌اکسیدان جهت کاهش کوفتگی ضربات",
            alert = "۳۰ دقیقه تا تمرین رزمی! تمرکز، هیدراتاسیون و تنفس را تنظیم کن."
        ),
        SportConfig(
            id = "yoga_pilates",
            name = "یوگا، پیلاتس و انعطاف‌پذیری",
            type = "mind_mobility",
            multiplier = 1.35,
            preFuel = "چای سبز با کمی دارچین + چند عدد مویز یا بادام خام خیسانده",
            postFuel = "بشقاب سبزیجات بخارپز با کینوا یا مرغ گریل + زردچوبه و روغن زیتون",
            alert = "۳۰ دقیقه تا جلسه یوگا و پیلاتس! معده سبک باشد و آب ولرم بنوشید."
        ),
        SportConfig(
            id = "running_crossfit",
            name = "دویدن، دوچرخه‌سواری و کراس‌فیت",
            type = "high_intensity_stamina",
            multiplier = 1.75,
            preFuel = "نان تست با عسل یا موز + آب با مقدار کمی نمک دریا",
            postFuel = "کربوهیدرات کامل به همراه فیله مرغ یا تخم‌مرغ جهت بازسازی ذخایر گلیکوژن",
            alert = "۳۰ دقیقه تا تمرین دویدن/کراس‌فیت! ۵۰۰ میلی‌لیتر آب بنوش."
        ),
        SportConfig(
            id = "desk_sedentary",
            name = "کارمندی و بدون ورزش سنگین",
            type = "sedentary_health",
            multiplier = 1.20,
            preFuel = "۱ لیوان چای سبز + ۱ عدد سیب تازه",
            postFuel = "بشقاب بزرگ سالاد با فیله مرغ و روغن زیتون (کنترل قند خون)",
            alert = "وقت استراحت و کشش ۵ دقیقه‌ای پشت میز! یک لیوان آب خنک بنوشید."
        )
    )

    fun byId(id: String): SportConfig =
        catalog.firstOrNull { it.id == id } ?: catalog.first()

    fun shortName(sport: SportConfig): String = when (sport.id) {
        "bodybuilding" -> "بدنسازی"
        "football" -> "فوتبال"
        "swimming" -> "شنا"
        "martial_arts" -> "رزمی"
        "yoga_pilates" -> "یوگا/پیلاتس"
        "running_crossfit" -> "دویدن/کراس‌فیت"
        "desk_sedentary" -> "کم‌تحرک"
        else -> sport.name.substringBefore(" و").trim()
    }

    fun parseSelectedIds(sportId: String): List<String> {
        if (sportId.startsWith("hybrid_")) {
            val rest = sportId.removePrefix("hybrid_")
            val matched = catalog
                .map { it.id }
                .filter { id -> rest == id || rest.startsWith("${id}_") || rest.endsWith("_$id") || "_${id}_" in rest }
                .distinct()
                .take(2)
            if (matched.isNotEmpty()) return matched
        }
        return if (catalog.any { it.id == sportId }) listOf(sportId) else listOf(catalog.first().id)
    }

    fun combineSports(ids: List<String>): SportConfig {
        val uniqueSports = ids.distinct().mapNotNull { id -> catalog.firstOrNull { it.id == id } }.take(2)
        if (uniqueSports.isEmpty()) return catalog.first()
        if (uniqueSports.size == 1) return uniqueSports.first()

        val first = uniqueSports[0]
        val second = uniqueSports[1]
        val n1 = shortName(first)
        val n2 = shortName(second)
        val maxM = maxOf(first.multiplier, second.multiplier)
        val minM = minOf(first.multiplier, second.multiplier)
        // Weighted hybrid cross-training blend + small dual-demand recovery buffer
        val rawMult = (maxM * 0.65 + minM * 0.35 + 0.05).coerceIn(1.20, 2.15)
        val blendedMult = kotlin.math.round(rawMult * 100.0) / 100.0

        val combinedId = "hybrid_${first.id}_${second.id}".take(60)
        val combinedName = "$n1 + $n2 (ترکیبی)".take(120)
        val combinedPreFuel = "روز $n1: ${first.preFuel} | روز $n2: ${second.preFuel}".take(390)
        val combinedPostFuel = "روز $n1: ${first.postFuel} | روز $n2: ${second.postFuel}".take(390)
        val combinedAlert = "۳۰ دقیقه تا شروع تمرین ترکیبی ($n1 / $n2)! آب، الکترولیت و سوخت پیش‌تمرین را بردار.".take(390)

        return SportConfig(
            id = combinedId,
            name = combinedName,
            type = "hybrid_dual",
            multiplier = blendedMult,
            preFuel = combinedPreFuel,
            postFuel = combinedPostFuel,
            alert = combinedAlert
        )
    }

    // Persian text normalization matching the original Cloudflare Workers bot
    fun normalizeFa(input: String?): String {
        if (input.isNullOrBlank()) return ""
        return input
            .replace('\u064A', 'ی')
            .replace('\u0643', 'ک')
            .replace(Regex("[\\u200c\\u200f\\u200e]"), " ")
            .replace(Regex("[إأآا]"), "ا")
            .replace('ة', 'ه')
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    fun analyzeSportAndMetabolism(input: String): SportAnalysis {
        val cleanInput = input.trim().ifEmpty { "ورزش تخصصی" }
        val s = normalizeFa(cleanInput)

        val hasGym = listOf("باشگاه", "بدنساز", "فیتنس", "gym", "وزنه").any { it in s }
        val hasSwim = listOf("شنا", "استخر", "swim", "واترپلو").any { it in s }
        val hasFootball = listOf("فوتبال", "فوتسال", "football").any { it in s }
        val hasRunning = listOf("دو", "دویدن", "کراس فیت", "کراسفیت", "run").any { it in s }
        val hasMartial = listOf("بوکس", "رزمی", "کشتی", "mma").any { it in s }

        val sportsCount = listOf(hasGym, hasSwim, hasFootball, hasRunning, hasMartial).count { it }
        val hasDayPattern = Regex("[\\d۰-۹]+\\s*(روز|day)", RegexOption.IGNORE_CASE).containsMatchIn(s)

        if (sportsCount >= 2 || hasDayPattern) {
            val summary = mutableListOf<String>()
            val activeDays = mutableListOf<String>()
            if (hasGym) {
                summary += "بدنسازی (شنبه و دوشنبه)"
                activeDays += listOf("Saturday", "Monday")
            }
            if (hasSwim) {
                summary += "شنا (چهارشنبه)"
                activeDays += "Wednesday"
            }
            if (hasFootball) {
                summary += "فوتبال (جمعه)"
                activeDays += "Friday"
            } else if (hasRunning) {
                summary += "دویدن/هوازی (جمعه)"
                activeDays += "Friday"
            }
            if (hasMartial) {
                summary += "ورزش‌های رزمی (پنج‌شنبه)"
                activeDays += "Thursday"
            }
            if (activeDays.isEmpty()) {
                activeDays += listOf("Saturday", "Monday", "Wednesday")
                summary += "ترکیب ۳ جلسه هفتگی"
            }

            return SportAnalysis(
                hybridSport = true,
                sportName = "برنامه ترکیبی هایبرید ($cleanInput)",
                category = "سیستم تمرینی دوگانه متابولیک (Hybrid Cross-Training)",
                similarTo = "ترکیب تمرینات قدرتی-هایپرتروفی با استقامت قلبی-تنفسی",
                intensityText = "شدت متوسط به بالا",
                multiplier = 1.60,
                preFuel = "سوخت پیش‌تمرین متغیر روزانه (روز باشگاه: کربوهیدرات کمپلکس و موز؛ روز شنا: خرما و آب سبک)",
                postFuel = "پروتئین بالا جهت سنتز پروتئین عضلانی + کربوهیدرات کته یا سیب‌زمینی",
                alert = "۳۰ دقیقه تا آغاز جلسه تمرینی ترکیبی شما!",
                hybridSummary = summary.joinToString(" + "),
                hybridDays = activeDays.distinct()
            )
        }

        if (listOf("پدل", "padel", "تنیس", "tennis", "اسکواش", "بدمینتون").any { it in s }) {
            return SportAnalysis(
                hybridSport = false,
                sportName = cleanInput,
                category = "ورزش‌های راکتی چابکی با پمپاژ قلبی-عروقی بالا",
                similarTo = "تنیس، اسکواش و بدمینتون حرفه‌ای",
                intensityText = "شدت بالا (۵۵۰ تا ۶۵۰ کالری در ساعت)",
                multiplier = 1.60,
                preFuel = "نان تست سبوس‌دار با عسل یا موز + آب با چند قطره لیمو و نوک قاشق نمک دریا",
                postFuel = "فیله مرغ یا سالمون با برنج کته جهت پر کردن ذخایر گلیکوژن عضلات پا",
                alert = "۳۰ دقیقه تا شروع تمرین $cleanInput! الکترولیت‌ها و آب را تامین کن."
            )
        }

        if (listOf("شنا", "استخر", "swim", "واترپلو", "قایق").any { it in s }) {
            return SportAnalysis(
                hybridSport = false,
                sportName = cleanInput,
                category = "ورزش‌های آبی فول‌بادی و قلبی‌عروقی بدون استرس مفصلی",
                similarTo = "شنا و ورزش‌های آبی استقامتی",
                intensityText = "شدت بالا با مصرف گلیکوژن مداوم",
                multiplier = 1.65,
                preFuel = "موز رسیده + ۲ عدد خرما + آب ولرم (هضم سریع بدون سنگینی زیر آب)",
                postFuel = "سوپ گرم مرغ و جو با برنج و ماهی (مهار اشتهای کاذب بعد از استخر)",
                alert = "۳۰ دقیقه تا تمرین شنا! معده نباید سنگین باشد."
            )
        }

        if (listOf("بوکس", "رزمی", "کشتی", "تکواندو", "کاراته", "mma", "کیک بوکس", "جودو", "موی تای").any { it in s }) {
            return SportAnalysis(
                hybridSport = false,
                sportName = cleanInput,
                category = "ورزش‌های مبارزه‌ای و توان انفجاری فسفاژن-لاکتیک",
                similarTo = "بوکس، کشتی و هنرهای رزمی ترکیبی (MMA)",
                intensityText = "شدت فوق‌العاده بالا و استقامت بی‌هوازی",
                multiplier = 1.70,
                preFuel = "سیب‌زمینی آب‌پز + ۱ فنجان اسپرسو با عسل (انرژی انفجاری)",
                postFuel = "پروتئین با ارزش زیستی بالا + سبزیجات آنتی‌اکسیدان ضدکوفتگی",
                alert = "۳۰ دقیقه تا تمرین رزمی! تمرکز، هیدراتاسیون و تنفس را تنظیم کن."
            )
        }

        if (listOf("فوتبال", "فوتسال", "والیبال", "بسکتبال", "هندبال").any { it in s }) {
            return SportAnalysis(
                hybridSport = false,
                sportName = cleanInput,
                category = "ورزش‌های تیمی استقامتی-اینتروال",
                similarTo = "فوتبال، فوتسال و بسکتبال حرفه‌ای",
                intensityText = "شدت بالا با دوندگی و جهش‌های مکرر",
                multiplier = 1.65,
                preFuel = "آب هیدراتاسیون الکترولیت + ۱ موز + ۳ عدد خرمای تازه",
                postFuel = "سینه مرغ یا ماهی با برنج + ماست و سالاد جهت ریکاوری عضلات پا",
                alert = "۳۰ دقیقه تا بازی/تمرین $cleanInput! آب و الکترولیت‌ها را فراموش نکن."
            )
        }

        if (listOf("صخره", "کوهنوردی", "کلیستنیکس", "ژیمناستیک", "trx", "تی ار ایکس").any { it in s }) {
            return SportAnalysis(
                hybridSport = false,
                sportName = cleanInput,
                category = "تمرینات قدرت نسبی با وزن بدن و تعادل مرکزی",
                similarTo = "کلیستنیکس، ژیمناستیک و صخره‌نوردی سالنی",
                intensityText = "شدت متوسط تا سنگین با تکیه بر گریپ و بالاتنه",
                multiplier = 1.60,
                preFuel = "اوتمیل با جو دوسر و موز + قهوه تلخ",
                postFuel = "پروتئین خالص فیله مرغ یا تخم‌مرغ با سیب‌زمینی آب‌پز",
                alert = "۳۰ دقیقه تا شروع تمرین $cleanInput! مچ‌ها و مفاصل را آماده کن."
            )
        }

        if (listOf("دو", "ماراتن", "دوچرخه", "کراس فیت", "کراسفیت", "اسکیت", "طناب").any { it in s }) {
            return SportAnalysis(
                hybridSport = false,
                sportName = cleanInput,
                category = "تمرینات استقامت قلبی-تنفسی با ضربان بالا",
                similarTo = "دو استقامت، کراس‌فیت و دوچرخه‌سواری جاده",
                intensityText = "شدت فوق‌العاده بالا و چربی‌سوزی پرسرعت",
                multiplier = 1.75,
                preFuel = "نان تست با عسل یا موز + آب با نوک قاشق نمک دریا",
                postFuel = "کربوهیدرات کامل به همراه فیله مرغ یا تخم‌مرغ",
                alert = "۳۰ دقیقه تا تمرین دویدن/هوازی! ۵۰۰ میلی‌لیتر آب بنوش."
            )
        }

        if (listOf("یوگا", "پیلاتس", "انعطاف", "کششی", "مدیتیشن", "تای چی").any { it in s }) {
            return SportAnalysis(
                hybridSport = false,
                sportName = cleanInput,
                category = "تمرینات انعطاف‌پذیری، تعادل ذهن و عضلات عمقی",
                similarTo = "یوگا و پیلاتس تخصصی",
                intensityText = "شدت ملایم و کنترل‌شده",
                multiplier = 1.35,
                preFuel = "چای سبز با کمی دارچین + چند عدد مویز یا بادام خام خیسانده",
                postFuel = "بشقاب سبزیجات بخارپز با کینوا یا مرغ گریل + روغن زیتون",
                alert = "۳۰ دقیقه تا جلسه $cleanInput! معده سبک باشد."
            )
        }

        if (listOf("بدنساز", "فیتنس", "وزنه", "پاورلیفتینگ", "باشگاه", "دمبل").any { it in s }) {
            val bb = byId("bodybuilding")
            return SportAnalysis(
                hybridSport = false,
                sportName = cleanInput,
                category = "هایپرتروفی عضلانی و تمرینات مقاومتی با وزنه",
                similarTo = "پرورش اندام و فیتنس تخصصی باشگاهی",
                intensityText = "شدت قدرتی سنگین",
                multiplier = 1.55,
                preFuel = bb.preFuel,
                postFuel = bb.postFuel,
                alert = bb.alert
            )
        }

        return SportAnalysis(
            hybridSport = false,
            sportName = cleanInput,
            category = "رشته ورزشی تخصصی جدید",
            similarTo = "فعالیت ورزشی کالری‌سوز و سلامت‌محور",
            intensityText = "شدت متوسط به بالا (قابل تنظیم)",
            multiplier = 1.55,
            preFuel = "کربوهیدرات زودهضم طبیعی (موز یا خرما) + آب کافی",
            postFuel = "پروتئین باکیفیت به همراه کربوهیدرات برنج یا سیب‌زمینی",
            alert = "۳۰ دقیقه تا آغاز تمرین $cleanInput! آب و تجهیزاتت را آماده کن."
        )
    }

    val dailyScienceTips: List<Pair<String, String>> = listOf(
        "هرم هلمز — سطح ۱: پایبندی و استمرار" to "هیچ برنامه کاملی بدون اجرا نتیجه نمی‌دهد. اگر ۸۰٪ برنامه را با استمرار ۱۲ هفته انجام دهید، بسیار موفق‌تر از اجرای ۱۰۰٪ در ۲ هفته هستید.",
        "پروتکل هیدراتاسیون IOC" to "حتی ۲٪ کم‌آبی بدن می‌تواند توان هوازی و تمرکز عصبی را تا ۱۵٪ کاهش دهد. پیش از تمرین، آب را با مقدار کمی سدیم و لیمو مصرف کنید.",
        "آستانه لوسین NSCA" to "برای فعال‌سازی کامل سنتز پروتئین عضلانی (mTORC1)، هر وعده باید حدود ۳ گرم اسیدآمینه لوسین (~۳۵ تا ۴۵ گرم پروتئین باکیفیت) داشته باشد.",
        "سیستم LEAP دن برناردوت" to "فاصله بیش از ۴ ساعت بین وعده‌ها باعث کسری انرژی ساعتی بالای ۴۰۰ کالری، افزایش کورتیزول و کاهش راندمان متابولیک می‌شود.",
        "پروتئین قبل خواب (Casein)" to "مصرف ۳۰ تا ۴۰ گرم پروتئین دیرجذب مانند ماست ایسلندی یا پنیر کوتاژ قبل از خواب، تعادل نیتروژن را در طول شب مثبت نگه می‌دارد.",
        "هرم هلمز — فیبر و ریزمغذی‌ها" to "برای سلامت گوارش و سیری پایدار در فاز کات، به ازای هر ۱۰۰۰ کالری دریافتی، ۱۰ تا ۱۵ گرم فیبر و ۳ تا ۵ واحد میوه و سبزی مصرف کنید.",
        "مکمل‌های سطح A المپیک" to "کراتین مونوهیدرات (۵ گرم روزانه)، کافئین قبل تمرین و پروتئین وی بیشترین پشتوانه علمی را در تمام متاآنالیزهای ورزشی دارند."
    )
}
