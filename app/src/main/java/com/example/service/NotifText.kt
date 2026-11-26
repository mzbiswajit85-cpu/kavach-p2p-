package com.example.service

/**
 * Notification texts in all 11 app languages (the notification is drawn by Android, outside the
 * app screens, so it needs its own small translation table).
 * Order of the texts in every row:
 *  0 video call in progress | 1 audio call in progress | 2 calling | 3 incoming call | 4 connected
 *  5 waiting for the other device | 6 disconnect | 7 decline | 8 answer (unlock)
 *  9 video call | 10 audio call
 */
object NotifText {
    const val VIDEO_ON = 0
    const val AUDIO_ON = 1
    const val CALLING = 2
    const val INCOMING = 3
    const val CONNECTED = 4
    const val WAITING = 5
    const val DISCONNECT = 6
    const val DECLINE = 7
    const val ANSWER = 8
    const val VIDEO = 9
    const val AUDIO = 10

    private val table: Map<String, List<String>> = mapOf(
        "en" to listOf("Video call in progress", "Audio call in progress", "Calling…", "Incoming call",
            "Connected", "Waiting for the other device…", "Disconnect", "Decline", "Answer (unlock)",
            "Video call", "Audio call"),
        "hi" to listOf("वीडियो कॉल चल रही है", "ऑडियो कॉल चल रही है", "कॉल कर रहे हैं…", "इनकमिंग कॉल",
            "जुड़ा हुआ", "दूसरे डिवाइस का इंतज़ार…", "डिस्कनेक्ट करें", "काटें", "उठाएँ (अनलॉक करके)",
            "वीडियो कॉल", "ऑडियो कॉल"),
        "bn" to listOf("ভিডিও কল চলছে", "অডিও কল চলছে", "কল করা হচ্ছে…", "ইনকামিং কল",
            "সংযুক্ত", "অন্য ডিভাইসের অপেক্ষায়…", "বিচ্ছিন্ন করুন", "কেটে দিন", "রিসিভ (আনলক করে)",
            "ভিডিও কল", "অডিও কল"),
        "te" to listOf("వీడియో కాల్ జరుగుతోంది", "ఆడియో కాల్ జరుగుతోంది", "కాల్ చేస్తోంది…", "ఇన్‌కమింగ్ కాల్",
            "కనెక్ట్ అయింది", "మరో పరికరం కోసం వేచి ఉంది…", "డిస్‌కనెక్ట్ చేయండి", "తిరస్కరించండి",
            "సమాధానం (అన్‌లాక్ చేసి)", "వీడియో కాల్", "ఆడియో కాల్"),
        "ta" to listOf("வீடியோ அழைப்பு நடைபெறுகிறது", "ஆடியோ அழைப்பு நடைபெறுகிறது", "அழைக்கிறது…",
            "உள்வரும் அழைப்பு", "இணைக்கப்பட்டது", "மற்ற சாதனத்திற்காகக் காத்திருக்கிறது…", "துண்டிக்கவும்",
            "நிராகரி", "பதிலளி (திறந்து)", "வீடியோ அழைப்பு", "ஆடியோ அழைப்பு"),
        "mr" to listOf("व्हिडिओ कॉल सुरू आहे", "ऑडिओ कॉल सुरू आहे", "कॉल करत आहे…", "इनकमिंग कॉल",
            "कनेक्ट झाले", "दुसऱ्या डिव्हाइसची प्रतीक्षा…", "डिस्कनेक्ट करा", "नाकारा", "उचला (अनलॉक करून)",
            "व्हिडिओ कॉल", "ऑडिओ कॉल"),
        "gu" to listOf("વિડિયો કૉલ ચાલુ છે", "ઑડિયો કૉલ ચાલુ છે", "કૉલ કરી રહ્યા છીએ…", "ઇનકમિંગ કૉલ",
            "જોડાયેલ", "બીજા ડિવાઇસની રાહ જોઈ રહ્યા છીએ…", "ડિસ્કનેક્ટ કરો", "કાપી નાખો", "ઉપાડો (અનલૉક કરીને)",
            "વિડિયો કૉલ", "ઑડિયો કૉલ"),
        "kn" to listOf("ವೀಡಿಯೊ ಕರೆ ನಡೆಯುತ್ತಿದೆ", "ಆಡಿಯೊ ಕರೆ ನಡೆಯುತ್ತಿದೆ", "ಕರೆ ಮಾಡಲಾಗುತ್ತಿದೆ…", "ಒಳಬರುವ ಕರೆ",
            "ಸಂಪರ್ಕಗೊಂಡಿದೆ", "ಇನ್ನೊಂದು ಸಾಧನಕ್ಕಾಗಿ ಕಾಯಲಾಗುತ್ತಿದೆ…", "ಸಂಪರ್ಕ ಕಡಿತಗೊಳಿಸಿ", "ನಿರಾಕರಿಸಿ",
            "ಉತ್ತರಿಸಿ (ಅನ್‌ಲಾಕ್ ಮಾಡಿ)", "ವೀಡಿಯೊ ಕರೆ", "ಆಡಿಯೊ ಕರೆ"),
        "ml" to listOf("വീഡിയോ കോൾ നടക്കുന്നു", "ഓഡിയോ കോൾ നടക്കുന്നു", "വിളിക്കുന്നു…", "ഇൻകമിംഗ് കോൾ",
            "ബന്ധിപ്പിച്ചു", "മറ്റേ ഉപകരണത്തിനായി കാത്തിരിക്കുന്നു…", "വിച്ഛേദിക്കുക", "നിരസിക്കുക",
            "എടുക്കുക (അൺലോക്ക് ചെയ്ത്)", "വീഡിയോ കോൾ", "ഓഡിയോ കോൾ"),
        "pa" to listOf("ਵੀਡੀਓ ਕਾਲ ਚੱਲ ਰਹੀ ਹੈ", "ਆਡੀਓ ਕਾਲ ਚੱਲ ਰਹੀ ਹੈ", "ਕਾਲ ਕਰ ਰਹੇ ਹਾਂ…", "ਇਨਕਮਿੰਗ ਕਾਲ",
            "ਜੁੜਿਆ ਹੋਇਆ", "ਦੂਜੇ ਡਿਵਾਈਸ ਦੀ ਉਡੀਕ…", "ਡਿਸਕਨੈਕਟ ਕਰੋ", "ਕੱਟੋ", "ਚੁੱਕੋ (ਅਨਲੌਕ ਕਰਕੇ)",
            "ਵੀਡੀਓ ਕਾਲ", "ਆਡੀਓ ਕਾਲ"),
        "or" to listOf("ଭିଡିଓ କଲ୍ ଚାଲିଛି", "ଅଡିଓ କଲ୍ ଚାଲିଛି", "କଲ୍ କରାଯାଉଛି…", "ଇନକମିଂ କଲ୍",
            "ସଂଯୁକ୍ତ", "ଅନ୍ୟ ଡିଭାଇସ୍ ପାଇଁ ଅପେକ୍ଷା…", "ବିଚ୍ଛିନ୍ନ କରନ୍ତୁ", "କାଟି ଦିଅନ୍ତୁ", "ଉଠାନ୍ତୁ (ଅନଲକ୍ କରି)",
            "ଭିଡିଓ କଲ୍", "ଅଡିଓ କଲ୍")
    )


    // Extra texts: 0 missed call | 1 new message | 2 auto-start title | 3 auto-start text |
    //              4 open settings | 5 later
    const val MISSED = 0
    const val NEW_MSG = 1
    const val AUTO_TITLE = 2
    const val AUTO_BODY = 3
    const val AUTO_OPEN = 4
    const val AUTO_LATER = 5

    private val extra: Map<String, List<String>> = mapOf(
        "en" to listOf("Missed call", "New message", "Keep calls working",
            "To receive calls while the app is in the background, allow “Auto-start” for Kavach P2P on the next screen.",
            "Open settings", "Later"),
        "hi" to listOf("मिस्ड कॉल", "नया संदेश", "कॉल चालू रखें",
            "ऐप बैकग्राउंड में हो तब भी कॉल पाने के लिए अगली स्क्रीन में Kavach P2P के लिए “ऑटो-स्टार्ट” की अनुमति दें।",
            "सेटिंग खोलें", "बाद में"),
        "bn" to listOf("মিসড কল", "নতুন মেসেজ", "কল চালু রাখুন",
            "অ্যাপ ব্যাকগ্রাউন্ডে থাকলেও কল পেতে পরের স্ক্রিনে Kavach P2P-এর জন্য “অটোস্টার্ট” অনুমতি দিন।",
            "সেটিংস খুলুন", "পরে"),
        "te" to listOf("మిస్డ్ కాల్", "కొత్త సందేశం", "కాల్స్ పనిచేయనివ్వండి",
            "యాప్ బ్యాక్‌గ్రౌండ్‌లో ఉన్నా కాల్స్ రావడానికి, తదుపరి స్క్రీన్‌లో Kavach P2P కోసం “ఆటో-స్టార్ట్” అనుమతించండి.",
            "సెట్టింగ్స్ తెరవండి", "తర్వాత"),
        "ta" to listOf("தவறிய அழைப்பு", "புதிய செய்தி", "அழைப்புகள் வேலை செய்ய",
            "பயன்பாடு பின்னணியில் இருக்கும்போதும் அழைப்புகள் வர, அடுத்த திரையில் Kavach P2P-க்கு “தானியங்கி தொடக்கம்” அனுமதியுங்கள்.",
            "அமைப்புகளைத் திற", "பின்னர்"),
        "mr" to listOf("मिस्ड कॉल", "नवीन संदेश", "कॉल सुरू ठेवा",
            "अ‍ॅप बॅकग्राउंडमध्ये असतानाही कॉल येण्यासाठी पुढील स्क्रीनवर Kavach P2P साठी “ऑटो-स्टार्ट” परवानगी द्या.",
            "सेटिंग्ज उघडा", "नंतर"),
        "gu" to listOf("મિસ્ડ કૉલ", "નવો સંદેશ", "કૉલ ચાલુ રાખો",
            "ઍપ બૅકગ્રાઉન્ડમાં હોય ત્યારે પણ કૉલ મેળવવા, આગલી સ્ક્રીન પર Kavach P2P માટે “ઑટો-સ્ટાર્ટ” મંજૂરી આપો.",
            "સેટિંગ્સ ખોલો", "પછી"),
        "kn" to listOf("ಮಿಸ್ಡ್ ಕಾಲ್", "ಹೊಸ ಸಂದೇಶ", "ಕರೆಗಳು ಕೆಲಸ ಮಾಡಲಿ",
            "ಆ್ಯಪ್ ಹಿನ್ನೆಲೆಯಲ್ಲಿದ್ದರೂ ಕರೆಗಳು ಬರಲು, ಮುಂದಿನ ಪರದೆಯಲ್ಲಿ Kavach P2P ಗೆ “ಆಟೋ-ಸ್ಟಾರ್ಟ್” ಅನುಮತಿಸಿ.",
            "ಸೆಟ್ಟಿಂಗ್‌ಗಳನ್ನು ತೆರೆಯಿರಿ", "ನಂತರ"),
        "ml" to listOf("മിസ്ഡ് കോൾ", "പുതിയ സന്ദേശം", "കോളുകൾ പ്രവർത്തിക്കാൻ",
            "ആപ്പ് പശ്ചാത്തലത്തിലായിരിക്കുമ്പോഴും കോളുകൾ ലഭിക്കാൻ, അടുത്ത സ്ക്രീനിൽ Kavach P2P-ന് “ഓട്ടോ-സ്റ്റാർട്ട്” അനുവദിക്കുക.",
            "ക്രമീകരണങ്ങൾ തുറക്കുക", "പിന്നീട്"),
        "pa" to listOf("ਮਿਸ ਕਾਲ", "ਨਵਾਂ ਸੁਨੇਹਾ", "ਕਾਲਾਂ ਚਾਲੂ ਰੱਖੋ",
            "ਐਪ ਬੈਕਗ੍ਰਾਊਂਡ ਵਿੱਚ ਹੋਣ ਤੇ ਵੀ ਕਾਲਾਂ ਲਈ, ਅਗਲੀ ਸਕ੍ਰੀਨ ਤੇ Kavach P2P ਲਈ “ਆਟੋ-ਸਟਾਰਟ” ਦੀ ਇਜਾਜ਼ਤ ਦਿਓ।",
            "ਸੈਟਿੰਗਾਂ ਖੋਲ੍ਹੋ", "ਬਾਅਦ ਵਿੱਚ"),
        "or" to listOf("ମିସ୍ଡ୍ କଲ୍", "ନୂଆ ମେସେଜ୍", "କଲ୍ ଚାଲୁ ରଖନ୍ତୁ",
            "ଆପ୍ ବ୍ୟାକଗ୍ରାଉଣ୍ଡରେ ଥିଲେ ମଧ୍ୟ କଲ୍ ପାଇବାକୁ, ପରବର୍ତ୍ତୀ ସ୍କ୍ରିନରେ Kavach P2P ପାଇଁ “ଅଟୋ-ଷ୍ଟାର୍ଟ” ଅନୁମତି ଦିଅନ୍ତୁ।",
            "ସେଟିଂସ୍ ଖୋଲନ୍ତୁ", "ପରେ")
    )


    // More texts: 0 reply | 1 "Missed calls: %d" | 2 "New messages: %d"
    const val REPLY = 0
    const val MISSED_N = 1
    const val MSG_N = 2

    private val more: Map<String, List<String>> = mapOf(
        "en" to listOf("Reply", "Missed calls: %d", "New messages: %d"),
        "hi" to listOf("जवाब दें", "मिस्ड कॉल: %d", "नए संदेश: %d"),
        "bn" to listOf("উত্তর দিন", "মিসড কল: %d", "নতুন মেসেজ: %d"),
        "te" to listOf("సమాధానం", "మిస్డ్ కాల్స్: %d", "కొత్త సందేశాలు: %d"),
        "ta" to listOf("பதில்", "தவறிய அழைப்புகள்: %d", "புதிய செய்திகள்: %d"),
        "mr" to listOf("उत्तर द्या", "मिस्ड कॉल: %d", "नवीन संदेश: %d"),
        "gu" to listOf("જવાબ આપો", "મિસ્ડ કૉલ: %d", "નવા સંદેશ: %d"),
        "kn" to listOf("ಉತ್ತರಿಸಿ", "ಮಿಸ್ಡ್ ಕಾಲ್‌ಗಳು: %d", "ಹೊಸ ಸಂದೇಶಗಳು: %d"),
        "ml" to listOf("മറുപടി", "മിസ്ഡ് കോളുകൾ: %d", "പുതിയ സന്ദേശങ്ങൾ: %d"),
        "pa" to listOf("ਜਵਾਬ ਦਿਓ", "ਮਿਸ ਕਾਲਾਂ: %d", "ਨਵੇਂ ਸੁਨੇਹੇ: %d"),
        "or" to listOf("ଉତ୍ତର ଦିଅନ୍ତୁ", "ମିସ୍ଡ୍ କଲ୍: %d", "ନୂଆ ମେସେଜ୍: %d")
    )

    fun getMore(lang: String, index: Int): String =
        (more[lang] ?: more.getValue("en")).getOrElse(index) { more.getValue("en")[index] }

    fun getExtra(lang: String, index: Int): String =
        (extra[lang] ?: extra.getValue("en")).getOrElse(index) { extra.getValue("en")[index] }

    fun get(lang: String, index: Int): String =
        (table[lang] ?: table.getValue("en")).getOrElse(index) { table.getValue("en")[index] }
}
