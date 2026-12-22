package com.example.domain

data class DayRotation(
    val bName: String,
    val bDesc: String,
    val lName: String,
    val lDesc: String,
    val preFuel: String,
    val postFuel: String,
    val dinnerRest: String,
    val bedtime: String
)

object WeeklyMeals {

    val rotation: Map<String, DayRotation> = mapOf(
        "Saturday" to DayRotation(
            bName = "املت قارچ و اسفناج پروتئینی",
            bDesc = "۳ عدد تخم‌مرغ با قارچ و اسفناج تازه و روغن زیتون کم + ۲ کف دست نان سنگک سبوس‌دار + سبزیجات تازه",
            lName = "فیله مرغ زعفرانی با کته زیره",
            lDesc = "۱۶۵ گرم فیله مرغ زعفرانی گریل + ۱۰-۱۲ قاشق کته با زیره سبز + سالاد شیرازی با روغن زیتون بکر",
            preFuel = "۲ عدد سیب‌زمینی آب‌پز متوسط با نمک دریا + ۱ عدد موز + ۱ فنجان اسپرسو دبل",
            postFuel = "۱۶۰ گرم فیله مرغ گریل با بروکلی، هویج بخارپز و ۲ کف دست نان سنگک",
            dinnerRest = "سوپ مقوی مرغ و جو با سبزیجات تازه و آب لیموترش",
            bedtime = "۱۰۰ گرم پنیر کوتاژ کم‌نمک یا ماست ایسلندی + ۶ عدد بادام خام + کپسول منیزیم"
        ),
        "Sunday" to DayRotation(
            bName = "اوتمیل پروتئینی جو دوسر با شیر و دارچین",
            bDesc = "۵۰ گرم جو دوسر پرک پخته با ۱ لیوان شیر کم‌چرب + ۱ قاشق عسل طبیعی و دارچین + ۲ عدد تخم‌مرغ آب‌پز عسلی",
            lName = "خوراک راسته گوساله با شویدپلو",
            lDesc = "۱۶۰ گرم راسته گوساله کم‌چرب + ۱۰-۱۲ قاشق شویدپلو کته + سبزیجات بخارپز و ماست و خیار محلی",
            preFuel = "عصرانه سالم ۱ پیاله ماست پروبیوتیک با تکه‌های سیب درختی و ۶ عدد بادام خام",
            postFuel = "سوپ غلیظ مرغ و جو با هویج و جعفری تازه + سالاد کاهو و خیار با لیموترش",
            dinnerRest = "سوپ غلیظ مرغ و جو با هویج و جعفری تازه + سالاد کاهو و خیار با لیموترش",
            bedtime = "۴ قاشق ماست ایسلندی پرپروتئین + ۲ عدد مغز گردوی تازه + کپسول منیزیم"
        ),
        "Monday" to DayRotation(
            bName = "ساندویچ تخم‌مرغ و کوتاژ روی نان جو",
            bDesc = "۲ عدد تخم‌مرغ آب‌پز + ۷۰ گرم پنیر کوتاژ روی نان جو دوسر با گوجه و ریحان تازه",
            lName = "جوجه‌کباب فیله‌ای با عدس‌پلو رژیمی",
            lDesc = "۱۶۰ گرم جوجه‌کباب فیله‌ای آبدار + ۱۰ قاشق عدس‌پلو کم‌چرب + سالاد فصل با سرکه سیب طبیعی",
            preFuel = "۵۰ گرم جو دوسر با آب جوش + ۳ عدد خرما پیارم + ۱ فنجان چای سبز غلیظ",
            postFuel = "۱۶۰ گرم گوشت راسته چرخ‌کرده با قارچ و فلفل دلمه‌ای + ۲ کف دست سنگک",
            dinnerRest = "بشقاب سبزیجات بخارپز با ۱۲۰ گرم گوشت چرخ‌کرده کم‌چرب",
            bedtime = "۱۰۰ گرم پنیر کوتاژ کم‌چرب + ۱ قاشق دانه چیا خیس‌خورده + کپسول منیزیم"
        ),
        "Tuesday" to DayRotation(
            bName = "پنکیک موزی پروتئینی خانگی",
            bDesc = "پنکیک دست‌ساز (۲ عدد تخم‌مرغ + ۴۰ گرم پودر جو دوسر + نصف موز + دارچین بدون شکر)",
            lName = "قزل‌آلا تنوری با سیب‌زمینی رزماری",
            lDesc = "۱۸۰ گرم قزل‌آلا یا سالمون تنوری با لیمو و سیر + ۱ عدد سیب‌زمینی درشت تنوری + زیتون پرورده",
            preFuel = "۱ لیوان شیر کم‌چرب با ۱ قاشق عسل + ۲ عدد خرما + مشت کوچک پسته خام",
            postFuel = "بشقاب بخارپز مدیترانه‌ای (لوبیا سبز، کدو، ذرت) با ۱۲۰ گرم فیله مرغ یا سالمون",
            dinnerRest = "سوپ مقوی سبزیجات و جو همراه با فیله ماهی یا مرغ بخارپز",
            bedtime = "۱ لیوان شیر گرم کم‌چرب با دارچین + ۵ عدد بادام درختی خام + کپسول منیزیم"
        ),
        "Wednesday" to DayRotation(
            bName = "نیمرو با خوراک عدسی گرم و سنگک",
            bDesc = "نیمرو ۳ عدد تخم‌مرغ با حداقل روغن زیتون + ۱ پیاله عدسی گرم با لیموترش + ۲ کف دست سنگک",
            lName = "چلو جوجه زعفرانی با گوجه کبابی",
            lDesc = "۱۶۰ گرم چلو جوجه‌کباب زعفرانی کم‌چرب با گوجه کبابی و برنج ایرانی کم‌روغن + نارنج تازه",
            preFuel = "۱ برش نان جو با ۱ قاشق کره بادام‌زمینی طبیعی و حلقه‌های موز + ۱ شات اسپرسو",
            postFuel = "۱۶۰ گرم فیله مرغ گریل همراه با نخودفرنگی، هویج پخته و لیموترش تازه",
            dinnerRest = "سوپ مرغ و سبزیجات تازه همراه با ۱ پیاله ماست پروبیوتیک",
            bedtime = "۴ قاشق ماست ایسلندی پروتئینی + ۲ عدد گردو + کپسول منیزیم"
        ),
        "Thursday" to DayRotation(
            bName = "کاسه ماست ایسلندی با گرانولا و میوه",
            bDesc = "۱۵۰ گرم ماست پروتئینی ایسلندی + نصف موز + سیب خرد شده + ۲۰ گرم گرانولای جو دوسر و مغزیجات",
            lName = "خوراک فیله بوقلمون و قارچ با برنج کته",
            lDesc = "۱۶۰ گرم فیله بوقلمون یا مرغ با قارچ و پیازچه + ۱۰ قاشق برنج کته با زیره سبز + سالاد شیرازی",
            preFuel = "اسموتی خانگی (۱ لیوان شیر کم‌چرب + ۱ عدد موز + چند عدد بادام درختی)",
            postFuel = "سوپ مقوی ورمیشل با سینه مرغ ریش‌ریش، هویج، جعفری و آب‌لیموی تازه",
            dinnerRest = "سوپ سبک ورمیشل و سینه مرغ + سالاد فصل با روغن زیتون",
            bedtime = "۱۰۰ گرم پنیر کوتاژ کم‌نمک با دمنوش بابونه آرام‌بخش + کپسول منیزیم"
        ),
        "Friday" to DayRotation(
            bName = "تخم‌مرغ اسکرامبل با تست سبوس‌دار و موز",
            bDesc = "۳ عدد تخم‌مرغ اسکرامبل نرم با ۲ تکه نان تست هفت‌غله سبوس‌دار + ۱ عدد موز رسیده",
            lName = "پاستای سبوس‌دار با فیله مرغ و سس مارینارا",
            lDesc = "۱۵۰ گرم پاستای سبوس‌دار پخته با ۱۶۰ گرم فیله مرغ در سس گوجه‌فرنگی تازه و ریحان",
            preFuel = "۱ بطری آب هیدراتاسیون الکترولیت (نمک دریا و لیمو) + ۳ عدد خرما + نصف موز",
            postFuel = "۱۵۰ گرم سالمون گریل یا تن‌ماهی در آب‌نمک + سالاد اسفناج و کاهو با روغن زیتون",
            dinnerRest = "بشقاب سالمون یا تن‌ماهی با سبزیجات بخارپز و لیموترش",
            bedtime = "۱ پیاله ماست پروبیوتیک با چند عدد بادام درختی + کپسول منیزیم"
        )
    )

    fun getDailyMealsForUser(profile: UserProfile, weekdayEn: String): List<DailyMeal> {
        val proto = profile.toSportConfig()
        val rot = rotation[weekdayEn] ?: rotation.getValue("Saturday")
        val isWorkoutDay = if (proto.id == "desk_sedentary") {
            false
        } else {
            profile.workoutDays.contains(weekdayEn)
        }

        val workoutTime = profile.workoutTimeText.ifBlank { "20:30" }
        val preFuelTime = if (isWorkoutDay) NutritionEngine.offsetMinutes(workoutTime, -90) else "17:30"
        val preFuelAlert = if (isWorkoutDay) profile.workoutAlertTime.ifBlank { NutritionEngine.offsetMinutes(workoutTime, -30) } else "17:00"
        val dinnerTime = if (isWorkoutDay) NutritionEngine.offsetMinutes(workoutTime, 90) else "20:30"
        val dinnerAlert = NutritionEngine.offsetMinutes(dinnerTime, -30)

        var bDesc = rot.bDesc
        var lDesc = rot.lDesc
        var preFuel = if (isWorkoutDay) {
            if (proto.id == "bodybuilding") rot.preFuel else proto.preFuel.ifBlank { rot.preFuel }
        } else {
            "عصرانه سالم میوه و ماست پروبیوتیک با چند عدد بادام خام"
        }
        var dinnerDesc = if (isWorkoutDay) {
            if (proto.id == "bodybuilding") rot.postFuel else proto.postFuel.ifBlank { rot.postFuel }
        } else {
            rot.dinnerRest
        }
        var nDesc = rot.bedtime

        // Clinical Allergy & Condition Adaptations
        when (profile.healthConditionKey) {
            "lactose" -> {
                bDesc = bDesc.replace(Regex("شیر کم‌چرب|شیر|پنیر کوتاژ|ماست ایسلندی|ماست"), "شیر بادام یا سفیده تخم‌مرغ")
                preFuel = preFuel.replace(Regex("ماست|شیر|پنیر"), "شیر بادام یا آبمیوه طبیعی")
                nDesc = "۳ عدد سفیده تخم‌مرغ پخته یا شیک پروتئین ایزوله بدون لاکتوز + ۶ عدد بادام خام + کپسول منیزیم"
            }
            "gluten" -> {
                bDesc = bDesc.replace(Regex("نان سنگک|نان جو|نان تست|جو دوسر|گرانولا"), "سیب‌زمینی پخته یا کینوا")
                lDesc = lDesc.replace(Regex("پاستای سبوس‌دار|نان"), "برنج باسماتی کته یا سیب‌زمینی تنوری")
                dinnerDesc = dinnerDesc.replace(Regex("نان|جو"), "سیب‌زمینی آب‌پز یا برنج کته")
                nDesc = nDesc.replace("جو", "برنج")
            }
            "fatty_liver" -> {
                bDesc = "۱ لیوان آب ولرم با لیمو ترش ناشتا + " + bDesc.replace(Regex("نیمرو|املت"), "تخم‌مرغ آب‌پز")
                lDesc = lDesc.replace(Regex("سرخ|روغن"), "بخارپز بدون روغن") + " + بروکلی و سبزیجات ضدچربی کبد"
                preFuel = "۱ عدد سیب سبز تازه + چای سبز غلیظ با پودر دارچین (چربی‌سوز کبد)"
                dinnerDesc = "سوپ سبزیجات و جو با سینه مرغ + کلم بروکلی بخارپز و روغن زیتون محدود"
                nDesc = "۱ پیاله ماست پروبیوتیک کم‌چرب با ۱ قاشق عرق کاسنی/شاطره + کپسول منیزیم"
            }
            "diabetes" -> {
                bDesc = bDesc.replace(Regex("عسل|شکر|موز"), "دارچین خالص و توت‌فرنگی") + " (کنترل قند خون)"
                lDesc = lDesc.replace(Regex("پاستا|برنج"), "کینوا یا عدس و سبزیجات") + " با سرکه سیب طبیعی"
                preFuel = "۱ عدد سیب متوسط + ۱۰ عدد بادام درختی خام"
                nDesc = "ماست پروبیوتیک بدون چربی + ۵ عدد گردو + کپسول منیزیم"
            }
            "custom" -> {
                if (profile.healthConditionText.isNotBlank()) {
                    bDesc += " (پرهیز از ${profile.healthConditionText})"
                    lDesc += " (فاقد ${profile.healthConditionText})"
                }
            }
        }

        return listOf(
            DailyMeal("m1", rot.bName, "08:30", "08:00", 0.22, 0.25, 0.25, 0.24, bDesc, false),
            DailyMeal("m2", rot.lName, "13:30", "13:00", 0.35, 0.35, 0.30, 0.34, lDesc, false),
            DailyMeal("m3", if (isWorkoutDay) "سوخت پیش‌تمرین تخصصی" else "عصرانه سبک ریکاوری", preFuelTime, preFuelAlert, 0.12, 0.22, 0.12, 0.16, preFuel, isWorkoutDay),
            DailyMeal("m4", if (isWorkoutDay) "شام ریکاوری و ترمیم عضلات" else "شام سبک زودهنگام", dinnerTime, dinnerAlert, 0.25, 0.13, 0.23, 0.20, dinnerDesc, isWorkoutDay),
            DailyMeal("m5", "قبل خواب (کازئین و منیزیم)", "23:30", "23:00", 0.06, 0.05, 0.10, 0.06, nDesc, false)
        )
    }
}
