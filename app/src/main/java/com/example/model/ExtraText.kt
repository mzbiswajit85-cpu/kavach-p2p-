package com.example.model

/** Small extra texts of the call / sensor / chat screens in all 11 app languages. */
object ExtraText {
    private val en = mapOf(
        "accept" to "Accept", "decline" to "Decline", "connected" to "Connected", "more" to "More",
        "screen_share" to "Screen Share", "camera_toggle" to "Camera On/Off", "switch_camera" to "Switch Camera",
        "speaker_toggle" to "Speaker On/Off", "unlock_to_answer" to "Unlock the phone to answer",
        "force_title" to "Both back to login on disconnect",
        "force_sub" to "When ON, Disconnect or a detection sends both phones to login",
        "cancel" to "Cancel", "retry" to "Retry", "copied" to "Copied"
    )
    private val hi = mapOf(
        "accept" to "स्वीकार करें", "decline" to "अस्वीकार करें", "connected" to "जुड़ा हुआ", "more" to "और",
        "screen_share" to "स्क्रीन शेयर", "camera_toggle" to "कैमरा चालू/बंद", "switch_camera" to "कैमरा बदलें",
        "speaker_toggle" to "स्पीकर चालू/बंद", "unlock_to_answer" to "जवाब देने के लिए पहले फ़ोन अनलॉक करें",
        "force_title" to "डिस्कनेक्ट होने पर दोनों लॉगिन पर",
        "force_sub" to "चालू होने पर डिस्कनेक्ट या डिटेक्शन से दोनों फ़ोन लॉगिन स्क्रीन पर लौटेंगे",
        "cancel" to "रद्द करें", "retry" to "फिर कोशिश करें", "copied" to "कॉपी हो गया"
    )
    private val bn = mapOf(
        "accept" to "রিসিভ", "decline" to "প্রত্যাখ্যান", "connected" to "সংযুক্ত", "more" to "আরও",
        "screen_share" to "স্ক্রিন শেয়ার", "camera_toggle" to "ক্যামেরা চালু/বন্ধ", "switch_camera" to "ক্যামেরা পাল্টান",
        "speaker_toggle" to "স্পিকার চালু/বন্ধ", "unlock_to_answer" to "রিসিভ করতে আগে ফোন আনলক করুন",
        "force_title" to "ডিসকানেক্ট হলে দুজনেই লগইনে",
        "force_sub" to "চালু থাকলে ডিসকানেক্ট বা ডিটেকশনে দুই ফোনই লগইন স্ক্রিনে ফিরবে",
        "cancel" to "বাতিল", "retry" to "আবার চেষ্টা", "copied" to "কপি হয়েছে"
    )
    private val te = mapOf(
        "accept" to "అంగీకరించు", "decline" to "తిరస్కరించు", "connected" to "కనెక్ట్ అయింది", "more" to "మరిన్ని",
        "screen_share" to "స్క్రీన్ షేర్", "camera_toggle" to "కెమెరా ఆన్/ఆఫ్", "switch_camera" to "కెమెరా మార్చు",
        "speaker_toggle" to "స్పీకర్ ఆన్/ఆఫ్", "unlock_to_answer" to "సమాధానం ఇవ్వడానికి ముందు ఫోన్ అన్‌లాక్ చేయండి",
        "force_title" to "డిస్‌కనెక్ట్ అయితే ఇద్దరూ లాగిన్‌కు",
        "force_sub" to "ఆన్‌లో ఉంటే డిస్‌కనెక్ట్ లేదా డిటెక్షన్ వల్ల రెండు ఫోన్లు లాగిన్ స్క్రీన్‌కు తిరిగి వస్తాయి",
        "cancel" to "రద్దు చేయి", "retry" to "మళ్లీ ప్రయత్నించు", "copied" to "కాపీ అయింది"
    )
    private val ta = mapOf(
        "accept" to "ஏற்கவும்", "decline" to "நிராகரி", "connected" to "இணைக்கப்பட்டது", "more" to "மேலும்",
        "screen_share" to "திரை பகிர்வு", "camera_toggle" to "கேமரா ஆன்/ஆஃப்", "switch_camera" to "கேமராவை மாற்று",
        "speaker_toggle" to "ஸ்பீக்கர் ஆன்/ஆஃப்", "unlock_to_answer" to "பதிலளிக்க முதலில் தொலைபேசியைத் திறக்கவும்",
        "force_title" to "இணைப்பு துண்டிக்கப்பட்டால் இருவரும் உள்நுழைவுக்கு",
        "force_sub" to "இயக்கத்தில் இருந்தால் துண்டிப்பு அல்லது கண்டறிதலால் இரு தொலைபேசிகளும் உள்நுழைவுத் திரைக்குத் திரும்பும்",
        "cancel" to "ரத்து செய்", "retry" to "மீண்டும் முயற்சி", "copied" to "நகலெடுக்கப்பட்டது"
    )
    private val mr = mapOf(
        "accept" to "स्वीकारा", "decline" to "नाकारा", "connected" to "जोडले गेले", "more" to "अधिक",
        "screen_share" to "स्क्रीन शेअर", "camera_toggle" to "कॅमेरा चालू/बंद", "switch_camera" to "कॅमेरा बदला",
        "speaker_toggle" to "स्पीकर चालू/बंद", "unlock_to_answer" to "उत्तर देण्यापूर्वी फोन अनलॉक करा",
        "force_title" to "डिस्कनेक्ट झाल्यावर दोघेही लॉगिनवर",
        "force_sub" to "चालू असल्यास डिस्कनेक्ट किंवा डिटेक्शनमुळे दोन्ही फोन लॉगिन स्क्रीनवर परततील",
        "cancel" to "रद्द करा", "retry" to "पुन्हा प्रयत्न करा", "copied" to "कॉपी केले"
    )
    private val gu = mapOf(
        "accept" to "સ્વીકારો", "decline" to "નકારો", "connected" to "જોડાયેલ", "more" to "વધુ",
        "screen_share" to "સ્ક્રીન શેર", "camera_toggle" to "કેમેરા ચાલુ/બંધ", "switch_camera" to "કેમેરા બદલો",
        "speaker_toggle" to "સ્પીકર ચાલુ/બંધ", "unlock_to_answer" to "જવાબ આપતાં પહેલાં ફોન અનલૉક કરો",
        "force_title" to "ડિસ્કનેક્ટ થાય ત્યારે બંને લૉગિન પર",
        "force_sub" to "ચાલુ હોય તો ડિસ્કનેક્ટ અથવા ડિટેક્શનથી બંને ફોન લૉગિન સ્ક્રીન પર પાછા જશે",
        "cancel" to "રદ કરો", "retry" to "ફરી પ્રયાસ કરો", "copied" to "કૉપિ થયું"
    )
    private val kn = mapOf(
        "accept" to "ಸ್ವೀಕರಿಸಿ", "decline" to "ತಿರಸ್ಕರಿಸಿ", "connected" to "ಸಂಪರ್ಕಗೊಂಡಿದೆ", "more" to "ಇನ್ನಷ್ಟು",
        "screen_share" to "ಸ್ಕ್ರೀನ್ ಹಂಚಿಕೆ", "camera_toggle" to "ಕ್ಯಾಮೆರಾ ಆನ್/ಆಫ್", "switch_camera" to "ಕ್ಯಾಮೆರಾ ಬದಲಿಸಿ",
        "speaker_toggle" to "ಸ್ಪೀಕರ್ ಆನ್/ಆಫ್", "unlock_to_answer" to "ಉತ್ತರಿಸಲು ಮೊದಲು ಫೋನ್ ಅನ್‌ಲಾಕ್ ಮಾಡಿ",
        "force_title" to "ಸಂಪರ್ಕ ಕಡಿದಾಗ ಇಬ್ಬರೂ ಲಾಗಿನ್‌ಗೆ",
        "force_sub" to "ಆನ್ ಇದ್ದರೆ ಡಿಸ್ಕನೆಕ್ಟ್ ಅಥವಾ ಪತ್ತೆಯಿಂದ ಎರಡೂ ಫೋನ್‌ಗಳು ಲಾಗಿನ್ ಪರದೆಗೆ ಮರಳುತ್ತವೆ",
        "cancel" to "ರದ್ದುಮಾಡಿ", "retry" to "ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ", "copied" to "ನಕಲಿಸಲಾಗಿದೆ"
    )
    private val ml = mapOf(
        "accept" to "സ്വീകരിക്കുക", "decline" to "നിരസിക്കുക", "connected" to "ബന്ധിപ്പിച്ചു", "more" to "കൂടുതൽ",
        "screen_share" to "സ്ക്രീൻ ഷെയർ", "camera_toggle" to "ക്യാമറ ഓൺ/ഓഫ്", "switch_camera" to "ക്യാമറ മാറ്റുക",
        "speaker_toggle" to "സ്പീക്കർ ഓൺ/ഓഫ്", "unlock_to_answer" to "മറുപടി നൽകാൻ ആദ്യം ഫോൺ അൺലോക്ക് ചെയ്യുക",
        "force_title" to "വിച്ഛേദിച്ചാൽ ഇരുവരും ലോഗിനിലേക്ക്",
        "force_sub" to "ഓൺ ആണെങ്കിൽ വിച്ഛേദനമോ ഡിറ്റക്ഷനോ രണ്ട് ഫോണുകളെയും ലോഗിൻ സ്ക്രീനിലേക്ക് തിരികെ കൊണ്ടുപോകും",
        "cancel" to "റദ്ദാക്കുക", "retry" to "വീണ്ടും ശ്രമിക്കുക", "copied" to "പകർത്തി"
    )
    private val pa = mapOf(
        "accept" to "ਸਵੀਕਾਰ ਕਰੋ", "decline" to "ਇਨਕਾਰ ਕਰੋ", "connected" to "ਜੁੜਿਆ ਹੋਇਆ", "more" to "ਹੋਰ",
        "screen_share" to "ਸਕ੍ਰੀਨ ਸ਼ੇਅਰ", "camera_toggle" to "ਕੈਮਰਾ ਚਾਲੂ/ਬੰਦ", "switch_camera" to "ਕੈਮਰਾ ਬਦਲੋ",
        "speaker_toggle" to "ਸਪੀਕਰ ਚਾਲੂ/ਬੰਦ", "unlock_to_answer" to "ਜਵਾਬ ਦੇਣ ਤੋਂ ਪਹਿਲਾਂ ਫ਼ੋਨ ਅਨਲੌਕ ਕਰੋ",
        "force_title" to "ਡਿਸਕਨੈਕਟ ਹੋਣ 'ਤੇ ਦੋਵੇਂ ਲੌਗਇਨ 'ਤੇ",
        "force_sub" to "ਚਾਲੂ ਹੋਵੇ ਤਾਂ ਡਿਸਕਨੈਕਟ ਜਾਂ ਡਿਟੈਕਸ਼ਨ ਨਾਲ ਦੋਵੇਂ ਫ਼ੋਨ ਲੌਗਇਨ ਸਕ੍ਰੀਨ 'ਤੇ ਵਾਪਸ ਜਾਣਗੇ",
        "cancel" to "ਰੱਦ ਕਰੋ", "retry" to "ਦੁਬਾਰਾ ਕੋਸ਼ਿਸ਼ ਕਰੋ", "copied" to "ਕਾਪੀ ਹੋ ਗਿਆ"
    )
    private val or = mapOf(
        "accept" to "ଗ୍ରହଣ କରନ୍ତୁ", "decline" to "ପ୍ରତ୍ୟାଖ୍ୟାନ କରନ୍ତୁ", "connected" to "ସଂଯୁକ୍ତ", "more" to "ଅଧିକ",
        "screen_share" to "ସ୍କ୍ରିନ୍ ସେୟାର୍", "camera_toggle" to "କ୍ୟାମେରା ଚାଲୁ/ବନ୍ଦ", "switch_camera" to "କ୍ୟାମେରା ବଦଳାନ୍ତୁ",
        "speaker_toggle" to "ସ୍ପିକର୍ ଚାଲୁ/ବନ୍ଦ", "unlock_to_answer" to "ଉତ୍ତର ଦେବା ପୂର୍ବରୁ ଫୋନ୍ ଅନଲକ୍ କରନ୍ତୁ",
        "force_title" to "ଡିସକନେକ୍ଟ ହେଲେ ଦୁହେଁ ଲଗଇନ୍‌କୁ",
        "force_sub" to "ଚାଲୁ ଥିଲେ ଡିସକନେକ୍ଟ କିମ୍ବା ଡିଟେକ୍ସନ୍ ଦ୍ୱାରା ଉଭୟ ଫୋନ୍ ଲଗଇନ୍ ସ୍କ୍ରିନ୍‌କୁ ଫେରିବ",
        "cancel" to "ବାତିଲ୍ କରନ୍ତୁ", "retry" to "ପୁଣି ଚେଷ୍ଟା କରନ୍ତୁ", "copied" to "କପି ହୋଇଗଲା"
    )

    fun get(lang: IndianLanguage, key: String): String {
        val m = when (lang) {
            IndianLanguage.HINDI -> hi
            IndianLanguage.BENGALI -> bn
            IndianLanguage.TELUGU -> te
            IndianLanguage.TAMIL -> ta
            IndianLanguage.MARATHI -> mr
            IndianLanguage.GUJARATI -> gu
            IndianLanguage.KANNADA -> kn
            IndianLanguage.MALAYALAM -> ml
            IndianLanguage.PUNJABI -> pa
            IndianLanguage.ODIA -> or
            else -> en
        }
        return m[key] ?: en[key] ?: key
    }
}
