package com.ken.meeqat.data.dhikr

enum class DuaCategory(
    val id: String,
    val englishTitle: String,
    val urduTitle: String
) {
    MORNING_EVENING("morning_evening", "Morning & Evening", "صبح و شام"),
    WAKING_SLEEPING("waking_sleeping", "Waking & Sleeping", "نیند و بیداری"),
    HOME_MASJID("home_masjid", "Home & Masjid", "گھر اور مسجد"),
    WUDU_FOOD("wudu_food", "Wudu & Food", "وضو اور کھانا"),
    TRAVEL("travel", "Travel", "سفر"),
    DISTRESS_FORGIVENESS("distress_forgiveness", "Distress & Forgiveness", "پریشانی و استغفار"),
    QURANIC_DAILY("quranic_daily", "Quranic & Daily", "قرآنی و مسنون")
}

data class DuaItem(
    val id: String,
    val category: DuaCategory,
    val englishTitle: String,
    val urduTitle: String,
    val arabicText: String,
    val transliteration: String,
    val englishTranslation: String,
    val urduTranslation: String,
    val sourceReference: String,
    val needsScholarCheck: Boolean = false
)

/**
 * Curated daily duas from the Qur'an and authentic Hadith collections (Hisn al-Muslim /
 * Sahih al-Bukhari / Sahih Muslim / Sunan Abu Dawud / Jami' at-Tirmidhi).
 * Any entry whose grading or combined wording merits scholarly verification is flagged
 * with needsScholarCheck = true so it is clearly indicated in the UI.
 */
object DailyDuasCatalog {

    val items: List<DuaItem> = listOf(
        // Morning & Evening
        DuaItem(
            id = "morning_asbahna",
            category = DuaCategory.MORNING_EVENING,
            englishTitle = "Morning Remembrance",
            urduTitle = "صبح کی دعا",
            arabicText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Asbahna wa asbahal-mulku lillah, walhamdu lillah, la ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa huwa 'ala kulli shay'in qadir",
            englishTranslation = "We have reached the morning and at this very time all sovereignty belongs to Allah, and all praise is for Allah. None has the right to be worshipped except Allah alone, without partner; to Him belongs all sovereignty and praise, and He is over all things omnipotent.",
            urduTranslation = "ہم نے صبح کی اور اللہ ہی کے لیے کل کائنات نے صبح کی اور تمام تعریفیں اللہ ہی کے لیے ہیں۔ اللہ کے سوا کوئی معبودِ برحق نہیں، وہ اکیلا ہے اس کا کوئی شریک نہیں، اسی کی بادشاہت ہے اور اسی کے لیے تمام تعریفیں ہیں اور وہ ہر چیز پر قادر ہے۔",
            sourceReference = "Sahih Muslim 2723 • Hisn al-Muslim (Urdu)"
        ),
        DuaItem(
            id = "evening_amsayna",
            category = DuaCategory.MORNING_EVENING,
            englishTitle = "Evening Remembrance",
            urduTitle = "شام کی دعا",
            arabicText = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Amsayna wa amsal-mulku lillah, walhamdu lillah, la ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa huwa 'ala kulli shay'in qadir",
            englishTranslation = "We have reached the evening and at this very time all sovereignty belongs to Allah, and all praise is for Allah. None has the right to be worshipped except Allah alone, without partner; to Him belongs all sovereignty and praise, and He is over all things omnipotent.",
            urduTranslation = "ہم نے شام کی اور تمام بادشاہی نے اللہ کے لیے شام کی، اور تمام تعریفیں اللہ ہی کے لیے ہیں۔ اللہ کے سوا کوئی سچا معبود نہیں، وہ اکیلا ہے اس کا کوئی شریک نہیں، اسی کے لیے بادشاہی ہے اور اسی کے لیے تمام تعریفیں ہیں، اور وہ ہر چیز پر پوری قدرت رکھنے والا ہے۔",
            sourceReference = "Sahih Muslim 2723 • Hisn al-Muslim (Urdu)"
        ),
        DuaItem(
            id = "bismillah_illadhi",
            category = DuaCategory.MORNING_EVENING,
            englishTitle = "Protection Morning & Evening (3×)",
            urduTitle = "صبح و شام حفاظت کی دعا (3 بار)",
            arabicText = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Bismillahil-ladhi la yadurru ma'as-mihi shay'un fil-ardi wa la fis-sama'i wa huwas-Sami'ul-'Alim",
            englishTranslation = "In the Name of Allah, with Whose Name nothing on earth or in heaven can cause harm, and He is the All-Hearing, the All-Knowing.",
            urduTranslation = "اس اللہ کے نام کے ساتھ کہ جس کے نام کے ساتھ زمین اور آسمان میں کوئی چیز نقصان نہیں پہنچا سکتی، اور وہ خوب سننے والا، سب کچھ جاننے والا ہے۔",
            sourceReference = "Abu Dawud 5088 • At-Tirmidhi 3388 • Hisn al-Muslim"
        ),
        DuaItem(
            id = "evening_protection",
            category = DuaCategory.MORNING_EVENING,
            englishTitle = "Refuge From Harm",
            urduTitle = "ہر شر سے پناہ کی دعا",
            arabicText = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            transliteration = "A'udhu bi kalimatillahit-tammati min sharri ma khalaq",
            englishTranslation = "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            urduTranslation = "میں اللہ کے کامل کلمات کے ذریعے ہر اس چیز کے شر سے پناہ مانگتا ہوں جو اس نے پیدا کی ہے۔",
            sourceReference = "Sahih Muslim 2708 • Hisn al-Muslim"
        ),

        // Waking & Sleeping
        DuaItem(
            id = "waking_up",
            category = DuaCategory.WAKING_SLEEPING,
            englishTitle = "Upon Waking Up",
            urduTitle = "نیند سے بیدار ہونے کی دعا",
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            transliteration = "Alhamdu lillahil-ladhi ahyana ba'da ma amatana wa ilayhin-nushur",
            englishTranslation = "All praise is for Allah Who gave us life after having taken it from us, and unto Him is the resurrection.",
            urduTranslation = "تمام تعریفیں اس اللہ کے لیے ہیں جس نے ہمیں زندہ کیا اس کے بعد کہ اس نے ہمیں موت دی تھی (نیند دی تھی) اور اسی کی طرف اٹھ کر جانا ہے۔",
            sourceReference = "Sahih al-Bukhari 6312 • Hisn al-Muslim"
        ),
        DuaItem(
            id = "before_sleep",
            category = DuaCategory.WAKING_SLEEPING,
            englishTitle = "Before Sleeping",
            urduTitle = "سونے سے پہلے کی دعا",
            arabicText = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            transliteration = "BismikAllahumma amutu wa ahya",
            englishTranslation = "In Your Name, O Allah, I die and I live.",
            urduTranslation = "اے اللہ! تیرے ہی نام کے ساتھ میں مرتا ہوں (سوتا ہوں) اور زندہ ہوتا ہوں۔",
            sourceReference = "Sahih al-Bukhari 6314 • Hisn al-Muslim"
        ),

        // Home & Masjid
        DuaItem(
            id = "leaving_home",
            category = DuaCategory.HOME_MASJID,
            englishTitle = "Leaving Home",
            urduTitle = "گھر سے نکلنے کی دعا",
            arabicText = "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            transliteration = "Bismillahi, tawakkaltu 'alallahi, wa la hawla wa la quwwata illa billah",
            englishTranslation = "In the Name of Allah, I place my trust in Allah, and there is no might nor power except with Allah.",
            urduTranslation = "اللہ کے نام کے ساتھ (گھر سے نکلتا ہوں)، میں نے اللہ پر بھروسہ کیا، اور گناہوں سے بچنے کی طاقت اور نیکی کرنے کی توفیق اللہ ہی کی مدد سے ملتی ہے۔",
            sourceReference = "Abu Dawud 5095 • At-Tirmidhi 3426 • Hisn al-Muslim"
        ),
        DuaItem(
            id = "leaving_home_protection",
            category = DuaCategory.HOME_MASJID,
            englishTitle = "Refuge When Leaving Home",
            urduTitle = "گھر سے نکلتے وقت گمراہی اور ظلم سے پناہ",
            arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ أَنْ أَضِلَّ أَوْ أُضَلَّ، أَوْ أَزِلَّ أَوْ أُزَلَّ، أَوْ أَظْلِمَ أَوْ أُظْلَمَ، أَوْ أَجْهَلَ أَوْ يُجْهَلَ عَلَيَّ",
            transliteration = "Allahumma inni a'udhu bika an adilla aw udalla, aw azilla aw uzalla, aw azlima aw uzlama, aw ajhala aw yujhala 'alayya",
            englishTranslation = "O Allah, I seek refuge in You lest I stray or be led astray, slip or be made to slip, oppress or be oppressed, or behave foolishly or be treated foolishly.",
            urduTranslation = "اے اللہ! میں اس بات سے تیری پناہ مانگتا ہوں کہ میں خود گمراہ ہوں یا گمراہ کیا جاؤں، یا لغزش کھاؤں یا لغزش میں ڈالا جاؤں، یا ظلم کروں یا مجھ پر ظلم کیا جائے، یا میں جہالت کا مظاہرہ کروں یا میرے ساتھ جاہلانہ برتاؤ کیا جائے۔",
            sourceReference = "Abu Dawud 5094 • At-Tirmidhi 3427 • Hisn al-Muslim"
        ),
        DuaItem(
            id = "entering_home",
            category = DuaCategory.HOME_MASJID,
            englishTitle = "Entering Home",
            urduTitle = "گھر میں داخل ہونے کی دعا",
            arabicText = "بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى رَبِّنَا تَوَكَّلْنَا",
            transliteration = "Bismillahi walajna, wa bismillahi kharajna, wa 'ala Rabbina tawakkalna",
            englishTranslation = "In the Name of Allah we enter, in the Name of Allah we leave, and upon our Lord we place our trust.",
            urduTranslation = "ہم اللہ کے نام کے ساتھ (گھر میں) داخل ہوئے اور اللہ ہی کے نام کے ساتھ باہر نکلے، اور ہم اپنے پروردگار پر بھروسہ کرتے ہیں۔",
            sourceReference = "Abu Dawud 5096 • Hisn al-Muslim",
            needsScholarCheck = true
        ),
        DuaItem(
            id = "entering_masjid",
            category = DuaCategory.HOME_MASJID,
            englishTitle = "Entering the Masjid",
            urduTitle = "مسجد میں داخل ہونے کی دعا",
            arabicText = "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
            transliteration = "Allahummaftah li abwaba rahmatik",
            englishTranslation = "O Allah, open the gates of Your mercy for me.",
            urduTranslation = "اے اللہ! میرے لیے اپنی رحمت کے دروازے کھول دے۔",
            sourceReference = "Sahih Muslim 713 • Hisn al-Muslim"
        ),
        DuaItem(
            id = "leaving_masjid",
            category = DuaCategory.HOME_MASJID,
            englishTitle = "Leaving the Masjid",
            urduTitle = "مسجد سے نکلنے کی دعا",
            arabicText = "بِسْمِ اللَّهِ وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ، اللَّهُمَّ اعْصِمْنِي مِنَ الشَّيْطَانِ الرَّجِيمِ",
            transliteration = "Bismillahi was-salatu was-salamu 'ala Rasulillah, Allahumma inni as'aluka min fadlik, Allahumma'simni minash-shaytanir-rajim",
            englishTranslation = "In the Name of Allah, and peace and blessings upon the Messenger of Allah. O Allah, I ask You from Your bounty. O Allah, protect me from the accursed devil.",
            urduTranslation = "اللہ کے نام کے ساتھ، اور درود و سلام ہو اللہ کے رسول پر۔ اے اللہ! میں تجھ سے تیرا فضل مانگتا ہوں، اے اللہ! مجھے شیطان مردود سے بچا۔",
            sourceReference = "Sahih Muslim 713 • Ibn Majah 773 • Hisn al-Muslim",
            needsScholarCheck = true
        ),

        // Wudu & Food
        DuaItem(
            id = "after_wudu",
            category = DuaCategory.WUDU_FOOD,
            englishTitle = "After Completing Wudu",
            urduTitle = "وضو کے بعد کی دعا",
            arabicText = "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ",
            transliteration = "Ash-hadu an la ilaha illallahu wahdahu la sharika lah, wa ash-hadu anna Muhammadan 'abduhu wa rasuluh. Allahummaj-'alni minat-tawwabina waj-'alni minal-mutatahhirin",
            englishTranslation = "I bear witness that none has the right to be worshipped but Allah alone without partner, and Muhammad is His servant and Messenger. O Allah, make me among those who turn in repentance and those who purify themselves.",
            urduTranslation = "میں گواہی دیتا ہوں کہ اللہ کے سوا کوئی معبود نہیں، وہ اکیلا ہے اس کا کوئی شریک نہیں، اور میں گواہی دیتا ہوں کہ محمد (ﷺ) اس کے بندے اور رسول ہیں۔ اے اللہ! مجھے توبہ کرنے والوں میں سے بنا اور مجھے پاک صاف رہنے والوں میں سے بنا۔",
            sourceReference = "Sahih Muslim 234 & At-Tirmidhi 55 • Hisn al-Muslim"
        ),
        DuaItem(
            id = "leaving_restroom",
            category = DuaCategory.WUDU_FOOD,
            englishTitle = "Leaving the Restroom",
            urduTitle = "بیت الخلا سے باہر نکلنے کی دعا",
            arabicText = "غُفْرَانَكَ",
            transliteration = "Ghufranak",
            englishTranslation = "I seek Your forgiveness.",
            urduTranslation = "(اے اللہ!) میں تجھ سے تیری بخشش طلب کرتا ہوں۔",
            sourceReference = "Abu Dawud 30 • At-Tirmidhi 7 • Hisn al-Muslim"
        ),
        DuaItem(
            id = "after_eating",
            category = DuaCategory.WUDU_FOOD,
            englishTitle = "After Finishing Food",
            urduTitle = "کھانا کھانے کے بعد کی دعا",
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا، وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ",
            transliteration = "Alhamdu lillahil-ladhi at'amani hadha, wa razaqanihi min ghayri hawlin minni wa la quwwah",
            englishTranslation = "All praise is for Allah Who fed me this and provided it for me without any might nor power from myself.",
            urduTranslation = "تمام تعریفیں اللہ کے لیے ہیں جس نے مجھے یہ کھانا کھلایا اور میری کسی ذاتی طاقت و قوت کے بغیر مجھے یہ رزق عطا فرمایا۔",
            sourceReference = "Abu Dawud 4023 • At-Tirmidhi 3458 • Hisn al-Muslim"
        ),

        // Travel
        DuaItem(
            id = "travel_mounting",
            category = DuaCategory.TRAVEL,
            englishTitle = "Boarding Transport / Starting Travel",
            urduTitle = "سوار ہونے اور سفر کی دعا",
            arabicText = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ، وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ",
            transliteration = "Subhanal-ladhi sakhkhara lana hadha wa ma kunna lahu muqrinin, wa inna ila Rabbina lamunqalibun",
            englishTranslation = "Glory is to Him Who has subjected this to us, and we could never have had it by our efforts. And surely, unto our Lord we are returning.",
            urduTranslation = "پاک ہے وہ ذات جس نے ہمارے لیے اسے مسخر کر دیا، حالانکہ ہم میں اسے قابو کرنے کی طاقت نہیں تھی، اور بے شک ہم اپنے رب کی طرف لوٹنے والے ہیں۔",
            sourceReference = "Surah Az-Zukhruf 43:13-14 • Sahih Muslim 1342 • Hisn al-Muslim"
        ),

        // Distress & Forgiveness
        DuaItem(
            id = "sayyidul_istighfar",
            category = DuaCategory.DISTRESS_FORGIVENESS,
            englishTitle = "Sayyidul Istighfar (Chief Seeking of Forgiveness)",
            urduTitle = "سید الاستغفار",
            arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            transliteration = "Allahumma Anta Rabbi la ilaha illa Anta, khalaqtani wa ana 'abduka, wa ana 'ala 'ahdika wa wa'dika mastata'tu, a'udhu bika min sharri ma sana'tu, abu'u laka bini'matika 'alayya, wa abu'u bidhanbi faghfir li, fa'innahu la yaghfirudh-dhunuba illa Anta",
            englishTranslation = "O Allah, You are my Lord, none has the right to be worshipped except You. You created me and I am Your servant, and I abide by Your covenant and promise as best I can. I seek refuge in You from the evil I have done. I acknowledge Your favor upon me and I acknowledge my sin, so forgive me, for none forgives sins except You.",
            urduTranslation = "اے اللہ! تو میرا رب ہے، تیرے سوا کوئی معبودِ برحق نہیں۔ تو نے ہی مجھے پیدا کیا اور میں تیرا بندہ ہوں، اور میں اپنی استطاعت کے مطابق تجھ سے کیے ہوئے عہد اور وعدے پر قائم ہوں۔ میں اپنے کیے ہوئے اعمال کے شر سے تیری پناہ مانگتا ہوں۔ میں تیری طرف سے مجھ پر ہونے والی نعمتوں کا اعتراف کرتا ہوں اور اپنے گناہوں کا بھی اقرار کرتا ہوں، پس تو مجھے معاف فرما دے، کیونکہ تیرے سوا کوئی گناہوں کو معاف نہیں کر سکتا۔",
            sourceReference = "Sahih al-Bukhari 6306 • Hisn al-Muslim"
        ),
        DuaItem(
            id = "yunus_kurb",
            category = DuaCategory.DISTRESS_FORGIVENESS,
            englishTitle = "Dua of Prophet Yunus (AS) in Distress",
            urduTitle = "کرب و مصیبت میں دعا (دعائے یونس علیہ السلام)",
            arabicText = "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
            transliteration = "La ilaha illa Anta subhanaka inni kuntu minaz-zalimin",
            englishTranslation = "None has the right to be worshipped except You; glory be to You! Surely I have been of the wrongdoers.",
            urduTranslation = "تیرے سوا کوئی معبودِ برحق نہیں، تو پاک ہے، بے شک میں ہی ظالموں میں سے تھا۔",
            sourceReference = "Surah Al-Anbiya 21:87 • At-Tirmidhi 3505"
        ),
        DuaItem(
            id = "anxiety_grief_debt",
            category = DuaCategory.DISTRESS_FORGIVENESS,
            englishTitle = "Relief From Anxiety, Grief & Debt",
            urduTitle = "فکر، غم اور قرض کے بوجھ سے نجات کی دعا",
            arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ، وَغَلَبَةِ الرِّجَالِ",
            transliteration = "Allahumma inni a'udhu bika minal-hammi wal-hazan, wal-'ajzi wal-kasal, wal-bukhli wal-jubn, wa dala'id-dayni wa ghalabatir-rijal",
            englishTranslation = "O Allah, I seek refuge in You from worry and grief, from incapacity and laziness, from miserliness and cowardice, and from the burden of debt and the overpowering of men.",
            urduTranslation = "اے اللہ! بے شک میں تیری پناہ مانگتا ہوں غم اور فکری پریشانی سے، عاجزی اور سستی سے، بخل اور بزدلی سے، قرض کے بوجھ اور لوگوں کے غلبے سے۔",
            sourceReference = "Sahih al-Bukhari 6369 • Hisn al-Muslim"
        ),
        DuaItem(
            id = "mercy_affairs",
            category = DuaCategory.DISTRESS_FORGIVENESS,
            englishTitle = "Hoping for Mercy & Setting Affairs Right",
            urduTitle = "رحمت کی امید اور تمام معاملات کی درستی کی دعا",
            arabicText = "اللَّهُمَّ رَحْمَتَكَ أَرْجُو، فَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ، وَأَصْلِحْ لِي شَأْنِي كُلَّهُ، لَا إِلَهَ إِلَّا أَنْتَ",
            transliteration = "Allahumma rahmataka arju, fala takilni ila nafsi tarfata 'ayn, wa aslih li sha'ni kullahu, la ilaha illa Anta",
            englishTranslation = "O Allah, it is Your mercy I hope for; do not leave me in charge of my affairs even for the blink of an eye, and rectify all of my affairs for me. None has the right to be worshipped except You.",
            urduTranslation = "اے اللہ! میں تیری رحمت کی امید کرتا ہوں، پس مجھے ایک لمحہ کے لیے بھی میرے نفس کے حوالے نہ کر، اور میرے تمام معاملات کی اصلاح فرما دے، تیرے سوا کوئی معبود نہیں۔",
            sourceReference = "Abu Dawud 5090 • Hisn al-Muslim"
        ),

        // Quranic & Daily
        DuaItem(
            id = "help_dhikr_salah",
            category = DuaCategory.QURANIC_DAILY,
            englishTitle = "Help in Remembrance, Gratitude & Worship",
            urduTitle = "ذکر، شکر اور بہترین عبادت پر مدد کی دعا",
            arabicText = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ",
            transliteration = "Allahumma a'inni 'ala dhikrika, wa shukrika, wa husni 'ibadatik",
            englishTranslation = "O Allah, help me to remember You, to thank You, and to worship You in the best manner.",
            urduTranslation = "اے اللہ! تو میری مدد فرما اپنے ذکر پر، اپنے شکر پر اور اپنی بہترین عبادت کرنے پر۔",
            sourceReference = "Abu Dawud 1522 • An-Nasa'i 1303 • Hisn al-Muslim"
        ),
        DuaItem(
            id = "rabbana_atina",
            category = DuaCategory.QURANIC_DAILY,
            englishTitle = "Good in This World & the Hereafter",
            urduTitle = "دنیا اور آخرت کی بھلائی کی قرآنی دعا",
            arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            transliteration = "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanatan wa qina 'adhaban-nar",
            englishTranslation = "Our Lord, grant us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.",
            urduTranslation = "اے ہمارے رب! ہمیں دنیا میں بھی بھلائی عطا فرما اور آخرت میں بھی بھلائی عطا فرما اور ہمیں آگ (جہنم) کے عذاب سے بچا۔",
            sourceReference = "Surah Al-Baqarah 2:201"
        ),
        DuaItem(
            id = "dua_parents",
            category = DuaCategory.QURANIC_DAILY,
            englishTitle = "Mercy for Parents",
            urduTitle = "والدین کے لیے رحمت کی قرآنی دعا",
            arabicText = "رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
            transliteration = "Rabbir-hamhuma kama rabbayani saghira",
            englishTranslation = "My Lord, have mercy upon them both as they brought me up when I was small.",
            urduTranslation = "اے میرے رب! ان دونوں پر رحم فرما جیسا کہ انہوں نے بچپن میں میری پرورش کی تھی۔",
            sourceReference = "Surah Al-Isra 17:24"
        ),
        DuaItem(
            id = "dua_knowledge",
            category = DuaCategory.QURANIC_DAILY,
            englishTitle = "Increase in Knowledge",
            urduTitle = "علم میں اضافے کی قرآنی دعا",
            arabicText = "رَبِّ زِدْنِي عِلْمًا",
            transliteration = "Rabbi zidni 'ilma",
            englishTranslation = "My Lord, increase me in knowledge.",
            urduTranslation = "اے میرے رب! میرے علم میں اضافہ فرما۔",
            sourceReference = "Surah Taha 20:114"
        )
    )
}
