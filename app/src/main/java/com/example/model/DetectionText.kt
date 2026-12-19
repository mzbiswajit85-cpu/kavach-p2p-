package com.example.model

/** Texts of the 3-way detection buttons (Sensors tab) and their pop-up messages, in all 11 app languages. */
object DetectionText {
    private val en = mapOf(
        "mode_perm" to "PERMANENT", "mode_temp" to "TEMPORARY", "mode_on" to "ON", "mode_off" to "OFF",
        "mode_temp_title" to "Temporary ON", "mode_perm_title" to "Permanent ON",
        "mode_temp_msg" to "This detection works only while an audio or video call is running, or while chat & media data (messages, files) is being exchanged after pairing. At those times it actively disconnects the call or the pairing. At other times it stays idle.",
        "mode_perm_msg" to "This detection works all the time: in a call or not, in chat or not, and even while waiting for pairing.",
        "ok" to "OK",
        "det_temp_idle" to "Detection ready: starts during a call or chat",
        "armed_none" to "All detections are OFF",
        "armed_n" to "Detections ON: {n} of 3"
    )
    private val hi = mapOf(
        "mode_perm" to "स्थायी", "mode_temp" to "अस्थायी", "mode_on" to "चालू", "mode_off" to "बंद",
        "mode_temp_title" to "अस्थायी चालू", "mode_perm_title" to "स्थायी चालू",
        "mode_temp_msg" to "यह डिटेक्शन केवल तभी काम करेगा जब ऑडियो या वीडियो कॉल चल रही हो, या पेयरिंग के बाद चैट और मीडिया में संदेशों या फ़ाइलों का आदान-प्रदान हो रहा हो। उस समय यह कॉल या पेयरिंग को तुरंत बंद कर देगा। बाकी समय यह निष्क्रिय रहेगा।",
        "mode_perm_msg" to "यह डिटेक्शन हमेशा काम करेगा: कॉल में हों या न हों, चैट में हों या न हों, यहाँ तक कि पेयरिंग का इंतज़ार करते समय भी।",
        "ok" to "ठीक है",
        "det_temp_idle" to "डिटेक्शन तैयार: कॉल या चैट के दौरान शुरू होगा",
        "armed_none" to "सभी डिटेक्शन बंद हैं",
        "armed_n" to "डिटेक्शन चालू: 3 में से {n}"
    )
    private val bn = mapOf(
        "mode_perm" to "স্থায়ী", "mode_temp" to "সাময়িক", "mode_on" to "চালু", "mode_off" to "বন্ধ",
        "mode_temp_title" to "সাময়িক চালু", "mode_perm_title" to "স্থায়ী চালু",
        "mode_temp_msg" to "এই ডিটেকশন শুধু তখনই কাজ করবে যখন অডিও বা ভিডিও কল চলছে, অথবা পেয়ারিং হওয়ার পর চ্যাট ও মিডিয়ায় মেসেজ বা ফাইল আদান-প্রদান হচ্ছে। তখন এটা সক্রিয় থেকে কল বা পেয়ারিং বিচ্ছিন্ন করবে। অন্য সময় বন্ধ থাকবে।",
        "mode_perm_msg" to "এই ডিটেকশন সবসময় কাজ করবে: কলে থাকুন বা না থাকুন, চ্যাটে থাকুন বা না থাকুন, এমনকি পেয়ারিংয়ের অপেক্ষায় থাকলেও।",
        "ok" to "ঠিক আছে",
        "det_temp_idle" to "ডিটেকশন প্রস্তুত: কল বা চ্যাট চললে চালু হবে",
        "armed_none" to "সব ডিটেকশন বন্ধ আছে",
        "armed_n" to "ডিটেকশন চালু: ৩টির মধ্যে {n}টি"
    )
    private val te = mapOf(
        "mode_perm" to "శాశ్వత", "mode_temp" to "తాత్కాలిక", "mode_on" to "ఆన్", "mode_off" to "ఆఫ్",
        "mode_temp_title" to "తాత్కాలిక ఆన్", "mode_perm_title" to "శాశ్వత ఆన్",
        "mode_temp_msg" to "ఈ డిటెక్షన్ ఆడియో లేదా వీడియో కాల్ జరుగుతున్నప్పుడు, లేదా పెయిరింగ్ తర్వాత చాట్ & మీడియాలో సందేశాలు, ఫైళ్లు పంపుకుంటున్నప్పుడు మాత్రమే పని చేస్తుంది. ఆ సమయంలో ఇది కాల్ లేదా పెయిరింగ్ వెంటనే తెగిపోయేలా చేస్తుంది. ఇతర సమయాల్లో నిష్క్రియంగా ఉంటుంది.",
        "mode_perm_msg" to "ఈ డిటెక్షన్ ఎల్లప్పుడూ పని చేస్తుంది: కాల్లో ఉన్నా లేకపోయినా, చాట్లో ఉన్నా లేకపోయినా, పెయిరింగ్ కోసం వేచి ఉన్నప్పుడు కూడా.",
        "ok" to "సరే",
        "det_temp_idle" to "డిటెక్షన్ సిద్ధం: కాల్ లేదా చాట్ సమయంలో ప్రారంభమవుతుంది",
        "armed_none" to "అన్ని డిటెక్షన్లు ఆఫ్ గా ఉన్నాయి",
        "armed_n" to "డిటెక్షన్ ఆన్: 3 లో {n}"
    )
    private val ta = mapOf(
        "mode_perm" to "நிரந்தர", "mode_temp" to "தற்காலிக", "mode_on" to "ஆன்", "mode_off" to "ஆஃப்",
        "mode_temp_title" to "தற்காலிக ஆன்", "mode_perm_title" to "நிரந்தர ஆன்",
        "mode_temp_msg" to "இந்த டிடெக்ஷன் ஆடியோ அல்லது வீடியோ அழைப்பு நடக்கும்போது, அல்லது பேரிங்குக்குப் பிறகு அரட்டை & மீடியாவில் செய்திகள், கோப்புகள் பரிமாறப்படும்போது மட்டுமே செயல்படும். அப்போது அது அழைப்பை அல்லது பேரிங்கை உடனடியாகத் துண்டிக்கும். மற்ற நேரங்களில் செயலற்று இருக்கும்.",
        "mode_perm_msg" to "இந்த டிடெக்ஷன் எப்போதும் செயல்படும்: அழைப்பில் இருந்தாலும் இல்லாவிட்டாலும், அரட்டையில் இருந்தாலும் இல்லாவிட்டாலும், பேரிங்குக்காகக் காத்திருக்கும்போதும் கூட.",
        "ok" to "சரி",
        "det_temp_idle" to "டிடெக்ஷன் தயார்: அழைப்பு அல்லது அரட்டையின்போது தொடங்கும்",
        "armed_none" to "அனைத்து டிடெக்ஷன்களும் ஆஃப்",
        "armed_n" to "டிடெக்ஷன் ஆன்: 3-இல் {n}"
    )
    private val mr = mapOf(
        "mode_perm" to "कायम", "mode_temp" to "तात्पुरते", "mode_on" to "चालू", "mode_off" to "बंद",
        "mode_temp_title" to "तात्पुरते चालू", "mode_perm_title" to "कायम चालू",
        "mode_temp_msg" to "हे डिटेक्शन फक्त तेव्हाच काम करेल जेव्हा ऑडिओ किंवा व्हिडिओ कॉल सुरू असेल, किंवा पेअरिंगनंतर चॅट आणि मीडियामध्ये संदेश किंवा फाइल्सची देवाणघेवाण होत असेल. तेव्हा ते कॉल किंवा पेअरिंग लगेच तोडेल. इतर वेळी ते निष्क्रिय राहील.",
        "mode_perm_msg" to "हे डिटेक्शन नेहमी काम करेल: कॉलमध्ये असाल किंवा नसाल, चॅटमध्ये असाल किंवा नसाल, पेअरिंगची वाट पाहत असतानाही.",
        "ok" to "ठीक आहे",
        "det_temp_idle" to "डिटेक्शन तयार: कॉल किंवा चॅट दरम्यान सुरू होईल",
        "armed_none" to "सर्व डिटेक्शन बंद आहेत",
        "armed_n" to "डिटेक्शन चालू: 3 पैकी {n}"
    )
    private val gu = mapOf(
        "mode_perm" to "કાયમી", "mode_temp" to "કામચલાઉ", "mode_on" to "ચાલુ", "mode_off" to "બંધ",
        "mode_temp_title" to "કામચલાઉ ચાલુ", "mode_perm_title" to "કાયમી ચાલુ",
        "mode_temp_msg" to "આ ડિટેક્શન ફક્ત ત્યારે જ કામ કરશે જ્યારે ઑડિયો અથવા વીડિયો કૉલ ચાલુ હોય, અથવા પેરિંગ પછી ચેટ અને મીડિયામાં સંદેશા કે ફાઇલોની આપ-લે થતી હોય. ત્યારે તે કૉલ અથવા પેરિંગ તરત તોડી નાખશે. બાકીના સમયે તે નિષ્ક્રિય રહેશે.",
        "mode_perm_msg" to "આ ડિટેક્શન હંમેશાં કામ કરશે: કૉલમાં હો કે ન હો, ચેટમાં હો કે ન હો, પેરિંગની રાહ જોતી વખતે પણ.",
        "ok" to "બરાબર",
        "det_temp_idle" to "ડિટેક્શન તૈયાર: કૉલ અથવા ચેટ દરમિયાન શરૂ થશે",
        "armed_none" to "બધા ડિટેક્શન બંધ છે",
        "armed_n" to "ડિટેક્શન ચાલુ: 3 માંથી {n}"
    )
    private val kn = mapOf(
        "mode_perm" to "ಶಾಶ್ವತ", "mode_temp" to "ತಾತ್ಕಾಲಿಕ", "mode_on" to "ಆನ್", "mode_off" to "ಆಫ್",
        "mode_temp_title" to "ತಾತ್ಕಾಲಿಕ ಆನ್", "mode_perm_title" to "ಶಾಶ್ವತ ಆನ್",
        "mode_temp_msg" to "ಈ ಡಿಟೆಕ್ಷನ್ ಆಡಿಯೋ ಅಥವಾ ವೀಡಿಯೋ ಕರೆ ನಡೆಯುತ್ತಿರುವಾಗ, ಅಥವಾ ಪೇರಿಂಗ್ ನಂತರ ಚಾಟ್ ಮತ್ತು ಮೀಡಿಯಾದಲ್ಲಿ ಸಂದೇಶಗಳು, ಕಡತಗಳ ವಿನಿಮಯ ನಡೆಯುತ್ತಿರುವಾಗ ಮಾತ್ರ ಕೆಲಸ ಮಾಡುತ್ತದೆ. ಆಗ ಅದು ಕರೆ ಅಥವಾ ಪೇರಿಂಗ್ ಅನ್ನು ತಕ್ಷಣ ಕಡಿತಗೊಳಿಸುತ್ತದೆ. ಇತರ ಸಮಯದಲ್ಲಿ ನಿಷ್ಕ್ರಿಯವಾಗಿರುತ್ತದೆ.",
        "mode_perm_msg" to "ಈ ಡಿಟೆಕ್ಷನ್ ಯಾವಾಗಲೂ ಕೆಲಸ ಮಾಡುತ್ತದೆ: ಕರೆಯಲ್ಲಿದ್ದರೂ ಇಲ್ಲದಿದ್ದರೂ, ಚಾಟ್ನಲ್ಲಿದ್ದರೂ ಇಲ್ಲದಿದ್ದರೂ, ಪೇರಿಂಗ್ ಗಾಗಿ ಕಾಯುತ್ತಿರುವಾಗಲೂ ಸಹ.",
        "ok" to "ಸರಿ",
        "det_temp_idle" to "ಡಿಟೆಕ್ಷನ್ ಸಿದ್ಧ: ಕರೆ ಅಥವಾ ಚಾಟ್ ಸಮಯದಲ್ಲಿ ಪ್ರಾರಂಭವಾಗುತ್ತದೆ",
        "armed_none" to "ಎಲ್ಲಾ ಡಿಟೆಕ್ಷನ್ ಆಫ್ ಆಗಿವೆ",
        "armed_n" to "ಡಿಟೆಕ್ಷನ್ ಆನ್: 3 ರಲ್ಲಿ {n}"
    )
    private val ml = mapOf(
        "mode_perm" to "സ്ഥിരം", "mode_temp" to "താൽക്കാലികം", "mode_on" to "ഓൺ", "mode_off" to "ഓഫ്",
        "mode_temp_title" to "താൽക്കാലികം ഓൺ", "mode_perm_title" to "സ്ഥിരം ഓൺ",
        "mode_temp_msg" to "ഓഡിയോ അല്ലെങ്കിൽ വീഡിയോ കോൾ നടക്കുമ്പോൾ, അല്ലെങ്കിൽ പെയറിംഗിന് ശേഷം ചാറ്റ് & മീഡിയയിൽ സന്ദേശങ്ങളോ ഫയലുകളോ കൈമാറുമ്പോൾ മാത്രമേ ഈ ഡിറ്റക്ഷൻ പ്രവർത്തിക്കൂ. അപ്പോൾ അത് കോൾ അല്ലെങ്കിൽ പെയറിംഗ് ഉടൻ വിച്ഛേദിക്കും. മറ്റ് സമയങ്ങളിൽ അത് നിഷ്ക്രിയമായിരിക്കും.",
        "mode_perm_msg" to "ഈ ഡിറ്റക്ഷൻ എല്ലായ്പ്പോഴും പ്രവർത്തിക്കും: കോളിൽ ആയാലും അല്ലെങ്കിലും, ചാറ്റിൽ ആയാലും അല്ലെങ്കിലും, പെയറിംഗിനായി കാത്തിരിക്കുമ്പോഴും.",
        "ok" to "ശരി",
        "det_temp_idle" to "ഡിറ്റക്ഷൻ തയ്യാർ: കോളിലോ ചാറ്റിലോ ആരംഭിക്കും",
        "armed_none" to "എല്ലാ ഡിറ്റക്ഷനും ഓഫ് ആണ്",
        "armed_n" to "ഡിറ്റക്ഷൻ ഓൺ: 3-ൽ {n}"
    )
    private val pa = mapOf(
        "mode_perm" to "ਸਥਾਈ", "mode_temp" to "ਅਸਥਾਈ", "mode_on" to "ਚਾਲੂ", "mode_off" to "ਬੰਦ",
        "mode_temp_title" to "ਅਸਥਾਈ ਚਾਲੂ", "mode_perm_title" to "ਸਥਾਈ ਚਾਲੂ",
        "mode_temp_msg" to "ਇਹ ਡਿਟੈਕਸ਼ਨ ਸਿਰਫ਼ ਉਦੋਂ ਕੰਮ ਕਰੇਗੀ ਜਦੋਂ ਆਡੀਓ ਜਾਂ ਵੀਡੀਓ ਕਾਲ ਚੱਲ ਰਹੀ ਹੋਵੇ, ਜਾਂ ਪੇਅਰਿੰਗ ਤੋਂ ਬਾਅਦ ਚੈਟ ਅਤੇ ਮੀਡੀਆ ਵਿੱਚ ਸੁਨੇਹਿਆਂ ਜਾਂ ਫ਼ਾਈਲਾਂ ਦਾ ਆਦਾਨ-ਪ੍ਰਦਾਨ ਹੋ ਰਿਹਾ ਹੋਵੇ। ਉਸ ਵੇਲੇ ਇਹ ਕਾਲ ਜਾਂ ਪੇਅਰਿੰਗ ਨੂੰ ਤੁਰੰਤ ਤੋੜ ਦੇਵੇਗੀ। ਬਾਕੀ ਸਮੇਂ ਇਹ ਨਿਸ਼ਕਿਰਿਆ ਰਹੇਗੀ।",
        "mode_perm_msg" to "ਇਹ ਡਿਟੈਕਸ਼ਨ ਹਮੇਸ਼ਾ ਕੰਮ ਕਰੇਗੀ: ਕਾਲ ਵਿੱਚ ਹੋਵੋ ਜਾਂ ਨਾ, ਚੈਟ ਵਿੱਚ ਹੋਵੋ ਜਾਂ ਨਾ, ਇੱਥੋਂ ਤੱਕ ਕਿ ਪੇਅਰਿੰਗ ਦੀ ਉਡੀਕ ਕਰਦੇ ਸਮੇਂ ਵੀ।",
        "ok" to "ਠੀਕ ਹੈ",
        "det_temp_idle" to "ਡਿਟੈਕਸ਼ਨ ਤਿਆਰ: ਕਾਲ ਜਾਂ ਚੈਟ ਦੌਰਾਨ ਸ਼ੁਰੂ ਹੋਵੇਗੀ",
        "armed_none" to "ਸਾਰੀਆਂ ਡਿਟੈਕਸ਼ਨਾਂ ਬੰਦ ਹਨ",
        "armed_n" to "ਡਿਟੈਕਸ਼ਨ ਚਾਲੂ: 3 ਵਿੱਚੋਂ {n}"
    )
    private val or = mapOf(
        "mode_perm" to "ସ୍ଥାୟୀ", "mode_temp" to "ଅସ୍ଥାୟୀ", "mode_on" to "ଚାଲୁ", "mode_off" to "ବନ୍ଦ",
        "mode_temp_title" to "ଅସ୍ଥାୟୀ ଚାଲୁ", "mode_perm_title" to "ସ୍ଥାୟୀ ଚାଲୁ",
        "mode_temp_msg" to "ଏହି ଡିଟେକ୍ସନ୍ କେବଳ ସେତେବେଳେ କାମ କରିବ ଯେତେବେଳେ ଅଡିଓ କିମ୍ବା ଭିଡିଓ କଲ୍ ଚାଲିଥିବ, କିମ୍ବା ପେୟାରିଂ ପରେ ଚାଟ୍ ଓ ମିଡିଆରେ ମେସେଜ୍ ବା ଫାଇଲ୍ ଆଦାନପ୍ରଦାନ ହେଉଥିବ। ସେତେବେଳେ ଏହା କଲ୍ କିମ୍ବା ପେୟାରିଂକୁ ତୁରନ୍ତ ବିଚ୍ଛିନ୍ନ କରିବ। ଅନ୍ୟ ସମୟରେ ଏହା ନିଷ୍କ୍ରିୟ ରହିବ।",
        "mode_perm_msg" to "ଏହି ଡିଟେକ୍ସନ୍ ସବୁବେଳେ କାମ କରିବ: କଲ୍ ଚାଲିଥାଉ ବା ନଥାଉ, ଚାଟ୍ ହେଉଥାଉ ବା ନହେଉ, ପେୟାରିଂ ପାଇଁ ଅପେକ୍ଷା କରିଥିଲେ ମଧ୍ୟ।",
        "ok" to "ଠିକ୍ ଅଛି",
        "det_temp_idle" to "ଡିଟେକ୍ସନ୍ ପ୍ରସ୍ତୁତ: କଲ୍ କିମ୍ବା ଚାଟ୍ ସମୟରେ ଆରମ୍ଭ ହେବ",
        "armed_none" to "ସମସ୍ତ ଡିଟେକ୍ସନ୍ ବନ୍ଦ ଅଛି",
        "armed_n" to "ଡିଟେକ୍ସନ୍ ଚାଲୁ: 3 ମଧ୍ୟରୁ {n}"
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
