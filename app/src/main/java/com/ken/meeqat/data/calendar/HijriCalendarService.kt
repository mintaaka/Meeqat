package com.ken.meeqat.data.calendar

import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.CachedOnlineHijri
import java.time.Instant
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

enum class HijriDateSource {
    ONLINE_CACHED,
    LOCAL_UMM_AL_QURA
}

data class HijriDateInfo(
    val day: Int,
    val monthNumber: Int,
    val englishMonthName: String,
    val urduMonthName: String,
    val year: Int,
    val source: HijriDateSource
) {
    fun format(language: AppLanguageOption): String = when (language) {
        AppLanguageOption.ENGLISH -> "$day $englishMonthName $year AH"
        AppLanguageOption.URDU -> "$day $urduMonthName $year ہجری"
    }
}

data class IslamicEventCountdown(
    val id: String,
    val englishTitle: String,
    val urduTitle: String,
    val englishSubtitle: String,
    val urduSubtitle: String,
    val englishHistory: String,
    val urduHistory: String,
    val englishImportance: String,
    val urduImportance: String,
    val hijriInfo: HijriDateInfo,
    val gregorianDate: LocalDate,
    val daysLeft: Long
)

interface HijriCalendarService {
    fun effectiveIslamicCivilDate(
        gregorianDate: LocalDate,
        now: Instant,
        todayMaghribOrIftar: Instant?
    ): LocalDate

    fun getHijriDate(
        gregorianDate: LocalDate,
        adjustmentDays: Int,
        todayGregorian: LocalDate = gregorianDate,
        cachedOnlineHijri: CachedOnlineHijri? = null,
        rolledOverAtMaghrib: Boolean = false
    ): HijriDateInfo

    fun isRamadan(
        gregorianDate: LocalDate,
        adjustmentDays: Int,
        todayGregorian: LocalDate = gregorianDate,
        cachedOnlineHijri: CachedOnlineHijri? = null,
        rolledOverAtMaghrib: Boolean = false
    ): Boolean

    fun getUpcomingEvents(
        today: LocalDate,
        adjustmentDays: Int,
        rolledOverAtMaghrib: Boolean = false
    ): List<IslamicEventCountdown>
}

class UmmAlQuraHijriCalendarService : HijriCalendarService {

    override fun effectiveIslamicCivilDate(
        gregorianDate: LocalDate,
        now: Instant,
        todayMaghribOrIftar: Instant?
    ): LocalDate {
        return if (todayMaghribOrIftar != null && !now.isBefore(todayMaghribOrIftar)) {
            gregorianDate.plusDays(1)
        } else {
            gregorianDate
        }
    }

    override fun getHijriDate(
        gregorianDate: LocalDate,
        adjustmentDays: Int,
        todayGregorian: LocalDate,
        cachedOnlineHijri: CachedOnlineHijri?,
        rolledOverAtMaghrib: Boolean
    ): HijriDateInfo {
        if (cachedOnlineHijri != null && cachedOnlineHijri.gregorianDateIso == todayGregorian.toString()) {
            val baseOnline = runCatching {
                HijrahDate.of(cachedOnlineHijri.year, cachedOnlineHijri.month, cachedOnlineHijri.day)
            }.getOrNull()
            if (baseOnline != null) {
                val adjustedDate = if (adjustmentDays == 0) {
                    baseOnline
                } else {
                    HijrahDate.from(LocalDate.from(baseOnline).plusDays(adjustmentDays.toLong()))
                }
                return toHijriDateInfo(adjustedDate, HijriDateSource.ONLINE_CACHED)
            }
        }

        val rolloverDays = if (rolledOverAtMaghrib) 1L else 0L
        val shiftedGregorian = gregorianDate.plusDays(rolloverDays + adjustmentDays.toLong())
        val hijrahDate = HijrahDate.from(shiftedGregorian)
        return toHijriDateInfo(hijrahDate, HijriDateSource.LOCAL_UMM_AL_QURA)
    }

    override fun isRamadan(
        gregorianDate: LocalDate,
        adjustmentDays: Int,
        todayGregorian: LocalDate,
        cachedOnlineHijri: CachedOnlineHijri?,
        rolledOverAtMaghrib: Boolean
    ): Boolean {
        return getHijriDate(
            gregorianDate = gregorianDate,
            adjustmentDays = adjustmentDays,
            todayGregorian = todayGregorian,
            cachedOnlineHijri = cachedOnlineHijri,
            rolledOverAtMaghrib = rolledOverAtMaghrib
        ).monthNumber == RAMADAN_MONTH
    }

    override fun getUpcomingEvents(
        today: LocalDate,
        adjustmentDays: Int,
        rolledOverAtMaghrib: Boolean
    ): List<IslamicEventCountdown> {
        val currentHijriYear = getHijriDate(
            gregorianDate = today,
            adjustmentDays = adjustmentDays,
            rolledOverAtMaghrib = rolledOverAtMaghrib
        ).year

        val specs = listOf(
            IslamicEventSpec(
                id = "islamic_new_year",
                englishTitle = "Islamic New Year",
                urduTitle = "نیا اسلامی سال",
                englishSubtitle = "1 Muharram • Beginning of the Hijri calendar",
                urduSubtitle = "یکم محرم الحرام • ہجری سال کا آغاز",
                englishHistory = "Established during the caliphate of Umar ibn al-Khattab (RA), the Islamic calendar begins in 622 CE with the Prophet Muhammad's ﷺ Hijrah (migration) from Makkah to Madinah.",
                urduHistory = "اسلامی ہجری سال کا آغاز حضرت عمر فاروق رضی اللہ عنہ کے دورِ خلافت میں نبی اکرم ﷺ کی مکہ مکرمہ سے مدینہ منورہ کی ہجرت (622ء) کی یاد میں مقرر کیا گیا۔",
                englishImportance = "Marks spiritual renewal, reflection on sacrifice for faith, and the sanctity of Muharram—one of the four sacred months mentioned in the Qur'an.",
                urduImportance = "یہ دن تجدیدِ عہد، ایمان پر استقامت اور حرمت والے مہینے محرم الحرام کی عظمت کو یاد کرنے کا موقع فراہم کرتا ہے۔",
                hijriMonth = 1,
                hijriDay = 1
            ),
            IslamicEventSpec(
                id = "tasua",
                englishTitle = "Day of Tasu'a",
                urduTitle = "یومِ تاسوعہ",
                englishSubtitle = "9 Muharram • Day preceding Ashura",
                urduSubtitle = "9 محرم الحرام • عاشورہ سے قبل کا دن",
                englishHistory = "Prophet Muhammad ﷺ expressed the intention to observe the 9th of Muharram alongside the 10th so the fast of Muharram remains distinct.",
                urduHistory = "نبی کریم ﷺ نے 10 محرم کے ساتھ 9 محرم کا روزہ رکھنے کی خواہش کا اظہار فرمایا تاکہ مسلمانوں کے روزے کی الگ شناخت برقرار رہے۔",
                englishImportance = "Many Muslims fast on the 9th and 10th of Muharram together in remembrance and devotion.",
                urduImportance = "مسلمان سنتِ نبوی ﷺ کی پیروی میں نویں اور دسویں محرم کو ملا کر روزے رکھتے ہیں۔",
                hijriMonth = 1,
                hijriDay = 9
            ),
            IslamicEventSpec(
                id = "ashura",
                englishTitle = "Day of Ashura",
                urduTitle = "یومِ عاشورہ",
                englishSubtitle = "10 Muharram • Sacred Day of Ashura",
                urduSubtitle = "10 محرم الحرام • یومِ عاشورہ",
                englishHistory = "On 10 Muharram, Allah delivered Prophet Musa (AS) and his people from Pharaoh. Centuries later in 61 AH, Imam al-Husayn ibn Ali (RA) and his companions were martyred at Karbala.",
                urduHistory = "اسی دن اللہ تعالیٰ نے حضرت موسیٰ علیہ السلام اور بنی اسرائیل کو فرعون سے نجات عطا فرمائی، اور 61 ہجری میں میدانِ کربلا میں حضرت امام حسین رضی اللہ عنہ اور ان کے رفقا نے شہادت پائی۔",
                englishImportance = "Fasting on Ashura expiates the sins of the previous year, while the day also calls believers to stand for truth, justice, and compassion.",
                urduImportance = "عاشورہ کا روزہ پچھلے ایک سال کے گناہوں کا کفارہ بنتا ہے اور یہ دن حق و صداقت پر ڈٹ جانے کا درس دیتا ہے۔",
                hijriMonth = 1,
                hijriDay = 10
            ),
            IslamicEventSpec(
                id = "mawlid",
                englishTitle = "Mawlid an-Nabi ﷺ",
                urduTitle = "عید میلاد النبی ﷺ",
                englishSubtitle = "12 Rabi' al-Awwal • Birth of Prophet Muhammad ﷺ",
                urduSubtitle = "12 ربیع الاول • ولادتِ باسعادت",
                englishHistory = "Widely observed on 12 Rabi' al-Awwal to commemorate the birth of the Final Messenger, Prophet Muhammad ﷺ, in Makkah (570 CE).",
                urduHistory = "12 ربیع الاول کو رحمت اللعالمین حضرت محمد ﷺ کی مکہ مکرمہ میں ولادتِ باسعادت کی یاد بڑے عقیدت و احترام سے منائی جاتی ہے۔",
                englishImportance = "A time for sending abundant Salawat (blessings), studying the Seerah (prophetic biography), charity, and reviving prophetic character.",
                urduImportance = "اس موقع پر کثرت سے درود و سلام، سیرتِ طیبہ کا مطالعہ، صدقہ و خیرات اور اخلاقِ نبوی اپنانے کی ترغیب دی جاتی ہے۔",
                hijriMonth = 3,
                hijriDay = 12
            ),
            IslamicEventSpec(
                id = "isra_miraj",
                englishTitle = "Isra & Mi'raj",
                urduTitle = "شبِ معراج",
                englishSubtitle = "27 Rajab • The Night Journey & Ascension",
                urduSubtitle = "27 رجب • واقعۂ اسراء و معراج",
                englishHistory = "Commemorates the miraculous night journey of Prophet Muhammad ﷺ from Masjid al-Haram in Makkah to Masjid al-Aqsa in Jerusalem, and his ascension through the heavens.",
                urduHistory = "اس مقدس رات نبی اکرم ﷺ کو مسجد الحرام سے مسجد اقصیٰ اور وہاں سے آسمانوں کی سیر کرائی گئی اور امت کو پنج وقتہ نماز کا تحفہ عطا ہوا۔",
                englishImportance = "During the Mi'raj, the five daily obligatory prayers (Salah) were prescribed as a direct spiritual link between the believer and Allah.",
                urduImportance = "معراج کی شب پنج وقتہ نماز فرض ہوئی جو مومن اور اللہ تعالیٰ کے درمیان براہِ راست روحانی تعلق کا ذریعہ ہے۔",
                hijriMonth = 7,
                hijriDay = 27
            ),
            IslamicEventSpec(
                id = "shab_e_barat",
                englishTitle = "Shab-e-Barat",
                urduTitle = "شبِ برات",
                englishSubtitle = "15 Sha'ban • Night of Forgiveness & Mercy",
                urduSubtitle = "15 شعبان • لیلۃ البراءۃ",
                englishHistory = "Known in South Asia and Kashmir as Shab-e-Barat (the night of mid-Sha'ban), observed as a precursor to Ramadan.",
                urduHistory = "نصف شعبان کی اس بابرکت رات کو برصغیر اور کشمیر میں شبِ برات کے طور پر عبادت و استغفار کے ساتھ منایا جاتا ہے۔",
                englishImportance = "A night dedicated to seeking Allah's forgiveness, mending broken ties, optional night prayer, and fasting on the 15th of Sha'ban.",
                urduImportance = "اس رات توبہ و استغفار، نفلی عبادات، باہمی رنجشیں ختم کرنے اور 15 شعبان کے روزے کا اہتمام کیا جاتا ہے۔",
                hijriMonth = 8,
                hijriDay = 15
            ),
            IslamicEventSpec(
                id = "ramadan_1",
                englishTitle = "Start of Ramadan",
                urduTitle = "آغازِ رمضان المبارک",
                englishSubtitle = "1 Ramadan • Beginning of the Blessed Month",
                urduSubtitle = "یکم رمضان • ماہِ صیام کا آغاز",
                englishHistory = "Ramadan is the ninth Islamic month, during which the first verses of the Noble Qur'an were revealed to Prophet Muhammad ﷺ.",
                urduHistory = "رمضان المبارک اسلامی سال کا نواں مہینہ ہے جس میں قرآن مجید کا نزول شروع ہوا اور روزے فرض کیے گئے۔",
                englishImportance = "Fasting from dawn (Fajr) to sunset (Iftar), Taraweeh prayers, heightened charity, and cultivating God-consciousness (Taqwa).",
                urduImportance = "فجر سے غروبِ آفتاب تک روزے، تراویح، تلاوتِ قرآن، صدقہ و خیرات اور تقویٰ کے حصول کا بہترین موسم ہے۔",
                hijriMonth = 9,
                hijriDay = 1
            ),
            IslamicEventSpec(
                id = "badr_nuzul",
                englishTitle = "Day of Badr & Nuzul al-Qur'an",
                urduTitle = "یومِ بدر و نزولِ قرآن",
                englishSubtitle = "17 Ramadan • Historic milestone of faith",
                urduSubtitle = "17 رمضان • غزوۂ بدر کا تاریخی دن",
                englishHistory = "On 17 Ramadan 2 AH, the small community of early Muslims stood firm at Badr, and in many traditions the revelation of the Qur'an is also honored on this date.",
                urduHistory = "17 رمضان 2 ہجری کو غزوۂ بدر پیش آیا جس میں حق کو فتح نصیب ہوئی اور کئی روایات میں نزولِ قرآن کی یاد بھی اس دن سے وابستہ ہے۔",
                englishImportance = "Reminds believers that sincerity, prayer, and reliance upon Allah prevail regardless of outward numbers.",
                urduImportance = "یہ دن اخلاص، دعا اور اللہ پر توکل کی طاقت اور قرآنِ مجید سے تعلق مضبوط کرنے کا پیغام دیتا ہے۔",
                hijriMonth = 9,
                hijriDay = 17
            ),
            IslamicEventSpec(
                id = "laylatul_qadr",
                englishTitle = "Laylatul Qadr",
                urduTitle = "شبِ قدر",
                englishSubtitle = "Night of 27 Ramadan (commonly observed)",
                urduSubtitle = "27 رمضان کی رات (معمول کے مطابق)",
                englishHistory = "The Night of Decree, in which the Qur'an was sent down. Believers seek it across all odd nights of the last ten days of Ramadan, especially the 27th night.",
                urduHistory = "لیلۃ القدر وہ مبارک رات ہے جس میں قرآنِ حکیم نازل ہوا۔ مسلمان اسے رمضان کے آخری عشرے کی طاق راتوں، خصوصاً 27ویں شب کو تلاش کرتے ہیں۔",
                englishImportance = "Described in Surah al-Qadr as better than a thousand months of worship, filled with peace until the break of dawn.",
                urduImportance = "سورۃ القدر کے مطابق اس ایک رات کی عبادت ہزار مہینوں کی عبادت سے بہتر ہے اور فجر تک سلامتی رہتی ہے۔",
                hijriMonth = 9,
                hijriDay = 27
            ),
            IslamicEventSpec(
                id = "eid_ul_fitr",
                englishTitle = "Eid ul Fitr",
                urduTitle = "عید الفطر",
                englishSubtitle = "1 Shawwal • Festival of Breaking the Fast",
                urduSubtitle = "یکم شوال • رمضان کے بعد شکرانے کی عید",
                englishHistory = "Instituted in Madinah after the first Ramadan fast (2 AH) as a communal day of gratitude, prayer, and joy.",
                urduHistory = "2 ہجری میں رمضان کے پہلے روزوں کی تکمیل کے بعد مدینہ منورہ میں اللہ کے شکرانے اور اجتماعی خوشی کے دن کے طور پر مقرر ہوئی۔",
                englishImportance = "Begins with Zakat al-Fitr (to ensure everyone shares in the celebration) followed by the congregational Eid prayer and family gatherings.",
                urduImportance = "عید کی نماز سے قبل صدقۂ فطر ادا کیا جاتا ہے تاکہ مستحق افراد بھی خوشیوں میں شریک ہوں، پھر نمازِ عید اور صلہ رحمی کی جاتی ہے۔",
                hijriMonth = 10,
                hijriDay = 1
            ),
            IslamicEventSpec(
                id = "hajj_days",
                englishTitle = "Days of Hajj (Yawm al-Tarwiyah)",
                urduTitle = "ایامِ حج (یومِ ترویہ)",
                englishSubtitle = "8 Dhu al-Hijjah • Start of annual pilgrimage rites",
                urduSubtitle = "8 ذوالحجہ • مناسکِ حج کا آغاز",
                englishHistory = "On 8 Dhu al-Hijjah, pilgrims in Ihram depart Makkah for Mina, beginning the five core days of Hajj (8–12 Dhu al-Hijjah).",
                urduHistory = "8 ذوالحجہ کو حجاجِ کرام احرام باندھ کر مکہ مکرمہ سے منیٰ روانہ ہوتے ہیں جہاں سے مناسکِ حج کا باقاعدہ آغاز ہوتا ہے۔",
                englishImportance = "Represents unity, humility before Allah regardless of race or status, and the legacy of Prophet Ibrahim (AS).",
                urduImportance = "حج عالمگیر اسلامی اخوت، مساوات اور حضرت ابراہیم علیہ السلام کی قربانی و اطاعت کی زندہ یادگار ہے۔",
                hijriMonth = 12,
                hijriDay = 8
            ),
            IslamicEventSpec(
                id = "arafah",
                englishTitle = "Day of Arafah",
                urduTitle = "یومِ عرفہ",
                englishSubtitle = "9 Dhu al-Hijjah • Pinnacle day of Hajj",
                urduSubtitle = "9 ذوالحجہ • حج کا سب سے اہم رکن",
                englishHistory = "Pilgrims gather on the plain of Arafat where Prophet Muhammad ﷺ delivered his Farewell Sermon in 10 AH and the verse completing the religion was revealed.",
                urduHistory = "10 ہجری کو میدانِ عرفات میں نبی اکرم ﷺ نے خطبۂ حجۃ الوداع ارشاد فرمایا اور دین کی تکمیل کی آیت نازل ہوئی۔",
                englishImportance = "For non-pilgrims, fasting on the Day of Arafah expiates sins of two years—the past year and the coming year—alongside abundant Dua.",
                urduImportance = "غیر حجاج کے لیے یومِ عرفہ کا روزہ گذشتہ اور آئندہ دو سالوں کے گناہوں کا کفارہ بنتا ہے اور یہ دعاؤں کی قبولیت کا خاص دن ہے۔",
                hijriMonth = 12,
                hijriDay = 9
            ),
            IslamicEventSpec(
                id = "eid_ul_adha",
                englishTitle = "Eid ul Adha",
                urduTitle = "عید الاضحیٰ",
                englishSubtitle = "10 Dhu al-Hijjah • Festival of Sacrifice",
                urduSubtitle = "10 ذوالحجہ • سنتِ ابراہیمی و عیدِ قرباں",
                englishHistory = "Honors Prophet Ibrahim's (AS) unwavering willingness to sacrifice for Allah's command and the ransom provided by Allah.",
                urduHistory = "حضرت ابراہیم علیہ السلام اور حضرت اسماعیل علیہ السلام کی بے مثال اطاعت اور اللہ کے حکم پر قربانی پیش کرنے کی یاد میں منائی جاتی ہے۔",
                englishImportance = "Centered on Eid prayer, Qurbani (Udhiyah) shared generously with family, neighbors, and the poor, and Takbeerat of Tashreeq.",
                urduImportance = "عید کی نماز، قربانی کے گوشت کو مستحقین، رشتہ داروں اور پڑوسیوں میں تقسیم کرنے اور تکبیراتِ تشریق پڑھنے کا دن ہے۔",
                hijriMonth = 12,
                hijriDay = 10
            ),
            IslamicEventSpec(
                id = "tashreeq",
                englishTitle = "Days of Tashreeq",
                urduTitle = "ایامِ تشریق",
                englishSubtitle = "11–13 Dhu al-Hijjah • Remembrance & gratitude",
                urduSubtitle = "11 تا 13 ذوالحجہ • ذکرِ الٰہی کے دن",
                englishHistory = "Concluding days of Hajj in Mina (11–13 Dhu al-Hijjah), originally named for curing sacrificial meat in the sun while pilgrims completed the stoning rites.",
                urduHistory = "حج کے آخری ایام جب حجاج منیٰ میں قیام کرتے اور رمیِ جمرات کے ساتھ اللہ کا ذکر کرتے ہیں؛ سنت کے مطابق ان ایام میں روزہ ممنوع ہے۔",
                englishImportance = "Described by the Prophet ﷺ as days of eating, drinking, and remembering Allah with Takbeer after obligatory prayers.",
                urduImportance = "نبی کریم ﷺ نے انہیں کھانے پینے اور فرض نمازوں کے بعد تکبیرات کے ذریعے اللہ کو یاد کرنے کے دن قرار دیا۔",
                hijriMonth = 12,
                hijriDay = 11
            ),
            IslamicEventSpec(
                id = "ghadir",
                englishTitle = "Eid al-Ghadir",
                urduTitle = "عیدِ غدیر",
                englishSubtitle = "18 Dhu al-Hijjah • Sermon at Ghadir Khumm",
                urduSubtitle = "18 ذوالحجہ • خطبۂ غدیرِ خم",
                englishHistory = "Commemorates the gathering at the pond of Ghadir Khumm on 18 Dhu al-Hijjah 10 AH as the Prophet ﷺ returned from his Farewell Pilgrimage.",
                urduHistory = "10 ہجری کو حجۃ الوداع سے واپسی پر غدیرِ خم کے مقام پر نبی اکرم ﷺ کے تاریخی خطاب کی یاد میں منایا جاتا ہے۔",
                englishImportance = "Widely honored especially in the Ja'fari tradition for reaffirming loyalty, brotherhood, and devotion to the Ahl al-Bayt.",
                urduImportance = "خصوصاً فقہِ جعفریہ میں اس دن کو اخوت، وفاداری اور اہلِ بیت اطہار علیہم السلام سے محبت کی تجدید کے دن کے طور پر منایا جاتا ہے۔",
                hijriMonth = 12,
                hijriDay = 18
            )
        )

        return specs.map { spec ->
            var targetHijriDate = HijrahDate.of(currentHijriYear, spec.hijriMonth, spec.hijriDay)
            var targetGregorian = LocalDate.from(targetHijriDate).minusDays(adjustmentDays.toLong())
            if (targetGregorian.isBefore(today)) {
                targetHijriDate = HijrahDate.of(currentHijriYear + 1, spec.hijriMonth, spec.hijriDay)
                targetGregorian = LocalDate.from(targetHijriDate).minusDays(adjustmentDays.toLong())
            }
            val hijriInfo = toHijriDateInfo(targetHijriDate, HijriDateSource.LOCAL_UMM_AL_QURA)
            val daysLeft = ChronoUnit.DAYS.between(today, targetGregorian).coerceAtLeast(0L)
            IslamicEventCountdown(
                id = spec.id,
                englishTitle = spec.englishTitle,
                urduTitle = spec.urduTitle,
                englishSubtitle = spec.englishSubtitle,
                urduSubtitle = spec.urduSubtitle,
                englishHistory = spec.englishHistory,
                urduHistory = spec.urduHistory,
                englishImportance = spec.englishImportance,
                urduImportance = spec.urduImportance,
                hijriInfo = hijriInfo,
                gregorianDate = targetGregorian,
                daysLeft = daysLeft
            )
        }.sortedBy { it.daysLeft }
    }

    private fun toHijriDateInfo(hijrahDate: HijrahDate, source: HijriDateSource): HijriDateInfo {
        val day = hijrahDate.get(ChronoField.DAY_OF_MONTH)
        val month = hijrahDate.get(ChronoField.MONTH_OF_YEAR)
        val year = hijrahDate.get(ChronoField.YEAR)
        return HijriDateInfo(
            day = day,
            monthNumber = month,
            englishMonthName = ENGLISH_HIJRI_MONTHS.getOrElse(month - 1) { "Month $month" },
            urduMonthName = URDU_HIJRI_MONTHS.getOrElse(month - 1) { "ماہ $month" },
            year = year,
            source = source
        )
    }

    private data class IslamicEventSpec(
        val id: String,
        val englishTitle: String,
        val urduTitle: String,
        val englishSubtitle: String,
        val urduSubtitle: String,
        val englishHistory: String,
        val urduHistory: String,
        val englishImportance: String,
        val urduImportance: String,
        val hijriMonth: Int,
        val hijriDay: Int
    )

    companion object {
        private const val RAMADAN_MONTH = 9

        private val ENGLISH_HIJRI_MONTHS = listOf(
            "Muharram",
            "Safar",
            "Rabi' al-Awwal",
            "Rabi' al-Thani",
            "Jumada al-Awwal",
            "Jumada al-Thani",
            "Rajab",
            "Sha'ban",
            "Ramadan",
            "Shawwal",
            "Dhu al-Qi'dah",
            "Dhu al-Hijjah"
        )

        private val URDU_HIJRI_MONTHS = listOf(
            "محرم",
            "صفر",
            "ربیع الاول",
            "ربیع الثانی",
            "جمادی الاول",
            "جمادی الثانی",
            "رجب",
            "شعبان",
            "رمضان",
            "شوال",
            "ذوالقعدہ",
            "ذوالحجہ"
        )
    }
}
