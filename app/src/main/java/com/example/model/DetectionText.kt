package com.example.model

/** Texts of the 3-way detection buttons (Sensors tab) and their pop-up messages, in all 11 app languages. */
object DetectionText {
    private val en = mapOf(
        "mode_perm" to "PERMANENT", "mode_temp" to "TEMPORARY", "mode_on" to "ON", "mode_off" to "OFF",
        "mode_temp_title" to "Temporary ON", "mode_perm_title" to "Permanent ON",
        "mode_temp_msg" to "This detection waits until pairing is successful. After that it works only while an audio or video call is running, and then it actively disconnects the call or the pairing. At other times it stays idle.",
        "mode_perm_msg" to "This detection waits until pairing is successful. After that it works all the time, in a call or not, in chat or not.",
        "ok" to "OK",
        "det_wait_pair" to "Waiting for pairing to succeed",
        "det_wait_call" to "Ready: starts when a call begins",
        "armed_none" to "All detections are OFF",
        "armed_n" to "Detections ON: {n} of 3"
    )
    private val hi = mapOf(
        "mode_perm" to "स्थायी", "mode_temp" to "अस्थायी", "mode_on" to "चालू", "mode_off" to "बंद",
        "mode_temp_title" to "अस्थायी चालू", "mode_perm_title" to "स्थायी चालू",
        "mode_temp_msg" to "यह डिटेक्शन पेयरिंग सफल होने तक इंतज़ार करेगा। उसके बाद यह केवल तभी काम करेगा जब ऑडियो या वीडियो कॉल चल रही हो, और तब यह कॉल या पेयरिंग को तुरंत बंद कर देगा। बाकी समय यह निष्क्रिय रहेगा।",
        "mode_perm_msg" to "यह डिटेक्शन पेयरिंग सफल होने तक इंतज़ार करेगा। उसके बाद यह हमेशा काम करेगा: कॉल में हों या न हों, चैट में हों या न हों।",
        "ok" to "ठीक है",
        "det_wait_pair" to "पेयरिंग सफल होने का इंतज़ार",
        "det_wait_call" to "तैयार: कॉल शुरू होने पर चालू होगा",
        "armed_none" to "सभी डिटेक्शन बंद हैं",
        "armed_n" to "डिटेक्शन चालू: 3 में से {n}"
    )
    private val bn = mapOf(
        "mode_perm" to "স্থায়ী", "mode_temp" to "সাময়িক", "mode_on" to "চালু", "mode_off" to "বন্ধ",
        "mode_temp_title" to "সাময়িক চালু", "mode_perm_title" to "স্থায়ী চালু",
        "mode_temp_msg" to "এই ডিটেকশন পেয়ারিং সফল হওয়া পর্যন্ত অপেক্ষা করবে। এরপর শুধু তখনই কাজ করবে যখন অডিও বা ভিডিও কল চলছে, আর তখন কল বা পেয়ারিং বিচ্ছিন্ন করবে। অন্য সময় বন্ধ থাকবে।",
        "mode_perm_msg" to "এই ডিটেকশন পেয়ারিং সফল হওয়া পর্যন্ত অপেক্ষা করবে। এরপর সবসময় কাজ করবে: কলে থাকুন বা না থাকুন, চ্যাটে থাকুন বা না থাকুন।",
        "ok" to "ঠিক আছে",
        "det_wait_pair" to "পেয়ারিং সফল হওয়ার অপেক্ষায়",
        "det_wait_call" to "প্রস্তুত: কল শুরু হলে চালু হবে",
        "armed_none" to "সব ডিটেকশন বন্ধ আছে",
        "armed_n" to "ডিটেকশন চালু: ৩টির মধ্যে {n}টি"
    )
    private val te = mapOf(
        "mode_perm" to "శాశ్వత", "mode_temp" to "తాత్కాలిక", "mode_on" to "ఆన్", "mode_off" to "ఆఫ్",
        "mode_temp_title" to "తాత్కాలిక ఆన్", "mode_perm_title" to "శాశ్వత ఆన్",
        "mode_temp_msg" to "ఈ డిటెక్షన్ పెయిరింగ్ విజయవంతం అయ్యే వరకు వేచి ఉంటుంది. ఆ తర్వాత ఆడియో లేదా వీడియో కాల్ జరుగుతున్నప్పుడు మాత్రమే పని చేస్తుంది, అప్పుడు కాల్ లేదా పెయిరింగ్ వెంటనే తెగిపోయేలా చేస్తుంది. ఇతర సమయాల్లో నిష్క్రియంగా ఉంటుంది.",
        "mode_perm_msg" to "ఈ డిటెక్షన్ పెయిరింగ్ విజయవంతం అయ్యే వరకు వేచి ఉంటుంది. ఆ తర్వాత ఎల్లప్పుడూ పని చేస్తుంది: కాల్లో ఉన్నా లేకపోయినా, చాట్లో ఉన్నా లేకపోయినా.",
        "ok" to "సరే",
        "det_wait_pair" to "పెయిరింగ్ విజయవంతం కావడం కోసం వేచి ఉంది",
        "det_wait_call" to "సిద్ధం: కాల్ మొదలైనప్పుడు ప్రారంభమవుతుంది",
        "armed_none" to "అన్ని డిటెక్షన్లు ఆఫ్ గా ఉన్నాయి",
        "armed_n" to "డిటెక్షన్ ఆన్: 3 లో {n}"
    )
    private val ta = mapOf(
        "mode_perm" to "நிரந்தர", "mode_temp" to "தற்காலிக", "mode_on" to "ஆன்", "mode_off" to "ஆஃப்",
        "mode_temp_title" to "தற்காலிக ஆன்", "mode_perm_title" to "நிரந்தர ஆன்",
        "mode_temp_msg" to "இந்த டிடெக்ஷன் பேரிங் வெற்றிகரமாக முடியும் வரை காத்திருக்கும். அதன் பிறகு ஆடியோ அல்லது வீடியோ அழைப்பு நடக்கும்போது மட்டுமே செயல்படும்; அப்போது அழைப்பை அல்லது பேரிங்கை உடனடியாகத் துண்டிக்கும். மற்ற நேரங்களில் செயலற்று இருக்கும்.",
        "mode_perm_msg" to "இந்த டிடெக்ஷன் பேரிங் வெற்றிகரமாக முடியும் வரை காத்திருக்கும். அதன் பிறகு எப்போதும் செயல்படும்: அழைப்பில் இருந்தாலும் இல்லாவிட்டாலும், அரட்டையில் இருந்தாலும் இல்லாவிட்டாலும்.",
        "ok" to "சரி",
        "det_wait_pair" to "பேரிங் வெற்றி பெறக் காத்திருக்கிறது",
        "det_wait_call" to "தயார்: அழைப்பு தொடங்கும்போது இயங்கும்",
        "armed_none" to "அனைத்து டிடெக்ஷன்களும் ஆஃப்",
        "armed_n" to "டிடெக்ஷன் ஆன்: 3-இல் {n}"
    )
    private val mr = mapOf(
        "mode_perm" to "कायम", "mode_temp" to "तात्पुरते", "mode_on" to "चालू", "mode_off" to "बंद",
        "mode_temp_title" to "तात्पुरते चालू", "mode_perm_title" to "कायम चालू",
        "mode_temp_msg" to "हे डिटेक्शन पेअरिंग यशस्वी होईपर्यंत वाट पाहील. त्यानंतर ते फक्त ऑडिओ किंवा व्हिडिओ कॉल सुरू असतानाच काम करेल, आणि तेव्हा कॉल किंवा पेअरिंग लगेच तोडेल. इतर वेळी ते निष्क्रिय राहील.",
        "mode_perm_msg" to "हे डिटेक्शन पेअरिंग यशस्वी होईपर्यंत वाट पाहील. त्यानंतर ते नेहमी काम करेल: कॉलमध्ये असाल किंवा नसाल, चॅटमध्ये असाल किंवा नसाल.",
        "ok" to "ठीक आहे",
        "det_wait_pair" to "पेअरिंग यशस्वी होण्याची वाट पाहत आहे",
        "det_wait_call" to "तयार: कॉल सुरू झाल्यावर चालू होईल",
        "armed_none" to "सर्व डिटेक्शन बंद आहेत",
        "armed_n" to "डिटेक्शन चालू: 3 पैकी {n}"
    )
    private val gu = mapOf(
        "mode_perm" to "કાયમી", "mode_temp" to "કામચલાઉ", "mode_on" to "ચાલુ", "mode_off" to "બંધ",
        "mode_temp_title" to "કામચલાઉ ચાલુ", "mode_perm_title" to "કાયમી ચાલુ",
        "mode_temp_msg" to "આ ડિટેક્શન પેરિંગ સફળ થાય ત્યાં સુધી રાહ જોશે. ત્યારબાદ તે ફક્ત ઑડિયો અથવા વીડિયો કૉલ ચાલુ હોય ત્યારે જ કામ કરશે, અને ત્યારે કૉલ અથવા પેરિંગ તરત તોડી નાખશે. બાકીના સમયે તે નિષ્ક્રિય રહેશે.",
        "mode_perm_msg" to "આ ડિટેક્શન પેરિંગ સફળ થાય ત્યાં સુધી રાહ જોશે. ત્યારબાદ તે હંમેશાં કામ કરશે: કૉલમાં હો કે ન હો, ચેટમાં હો કે ન હો.",
        "ok" to "બરાબર",
        "det_wait_pair" to "પેરિંગ સફળ થવાની રાહ જોઈ રહ્યું છે",
        "det_wait_call" to "તૈયાર: કૉલ શરૂ થાય ત્યારે ચાલુ થશે",
        "armed_none" to "બધા ડિટેક્શન બંધ છે",
        "armed_n" to "ડિટેક્શન ચાલુ: 3 માંથી {n}"
    )
    private val kn = mapOf(
        "mode_perm" to "ಶಾಶ್ವತ", "mode_temp" to "ತಾತ್ಕಾಲಿಕ", "mode_on" to "ಆನ್", "mode_off" to "ಆಫ್",
        "mode_temp_title" to "ತಾತ್ಕಾಲಿಕ ಆನ್", "mode_perm_title" to "ಶಾಶ್ವತ ಆನ್",
        "mode_temp_msg" to "ಈ ಡಿಟೆಕ್ಷನ್ ಪೇರಿಂಗ್ ಯಶಸ್ವಿಯಾಗುವವರೆಗೆ ಕಾಯುತ್ತದೆ. ನಂತರ ಆಡಿಯೋ ಅಥವಾ ವೀಡಿಯೋ ಕರೆ ನಡೆಯುತ್ತಿರುವಾಗ ಮಾತ್ರ ಕೆಲಸ ಮಾಡುತ್ತದೆ, ಆಗ ಕರೆ ಅಥವಾ ಪೇರಿಂಗ್ ಅನ್ನು ತಕ್ಷಣ ಕಡಿತಗೊಳಿಸುತ್ತದೆ. ಇತರ ಸಮಯದಲ್ಲಿ ನಿಷ್ಕ್ರಿಯವಾಗಿರುತ್ತದೆ.",
        "mode_perm_msg" to "ಈ ಡಿಟೆಕ್ಷನ್ ಪೇರಿಂಗ್ ಯಶಸ್ವಿಯಾಗುವವರೆಗೆ ಕಾಯುತ್ತದೆ. ನಂತರ ಯಾವಾಗಲೂ ಕೆಲಸ ಮಾಡುತ್ತದೆ: ಕರೆಯಲ್ಲಿದ್ದರೂ ಇಲ್ಲದಿದ್ದರೂ, ಚಾಟ್ನಲ್ಲಿದ್ದರೂ ಇಲ್ಲದಿದ್ದರೂ.",
        "ok" to "ಸರಿ",
        "det_wait_pair" to "ಪೇರಿಂಗ್ ಯಶಸ್ವಿಯಾಗಲು ಕಾಯುತ್ತಿದೆ",
        "det_wait_call" to "ಸಿದ್ಧ: ಕರೆ ಪ್ರಾರಂಭವಾದಾಗ ಶುರುವಾಗುತ್ತದೆ",
        "armed_none" to "ಎಲ್ಲಾ ಡಿಟೆಕ್ಷನ್ ಆಫ್ ಆಗಿವೆ",
        "armed_n" to "ಡಿಟೆಕ್ಷನ್ ಆನ್: 3 ರಲ್ಲಿ {n}"
    )
    private val ml = mapOf(
        "mode_perm" to "സ്ഥിരം", "mode_temp" to "താൽക്കാലികം", "mode_on" to "ഓൺ", "mode_off" to "ഓഫ്",
        "mode_temp_title" to "താൽക്കാലികം ഓൺ", "mode_perm_title" to "സ്ഥിരം ഓൺ",
        "mode_temp_msg" to "പെയറിംഗ് വിജയിക്കുന്നതുവരെ ഈ ഡിറ്റക്ഷൻ കാത്തിരിക്കും. അതിനുശേഷം ഓഡിയോ അല്ലെങ്കിൽ വീഡിയോ കോൾ നടക്കുമ്പോൾ മാത്രം പ്രവർത്തിക്കും, അപ്പോൾ കോൾ അല്ലെങ്കിൽ പെയറിംഗ് ഉടൻ വിച്ഛേദിക്കും. മറ്റ് സമയങ്ങളിൽ അത് നിഷ്ക്രിയമായിരിക്കും.",
        "mode_perm_msg" to "പെയറിംഗ് വിജയിക്കുന്നതുവരെ ഈ ഡിറ്റക്ഷൻ കാത്തിരിക്കും. അതിനുശേഷം എല്ലായ്പ്പോഴും പ്രവർത്തിക്കും: കോളിൽ ആയാലും അല്ലെങ്കിലും, ചാറ്റിൽ ആയാലും അല്ലെങ്കിലും.",
        "ok" to "ശരി",
        "det_wait_pair" to "പെയറിംഗ് വിജയിക്കാൻ കാത്തിരിക്കുന്നു",
        "det_wait_call" to "തയ്യാർ: കോൾ തുടങ്ങുമ്പോൾ ആരംഭിക്കും",
        "armed_none" to "എല്ലാ ഡിറ്റക്ഷനും ഓഫ് ആണ്",
        "armed_n" to "ഡിറ്റക്ഷൻ ഓൺ: 3-ൽ {n}"
    )
    private val pa = mapOf(
        "mode_perm" to "ਸਥਾਈ", "mode_temp" to "ਅਸਥਾਈ", "mode_on" to "ਚਾਲੂ", "mode_off" to "ਬੰਦ",
        "mode_temp_title" to "ਅਸਥਾਈ ਚਾਲੂ", "mode_perm_title" to "ਸਥਾਈ ਚਾਲੂ",
        "mode_temp_msg" to "ਇਹ ਡਿਟੈਕਸ਼ਨ ਪੇਅਰਿੰਗ ਸਫਲ ਹੋਣ ਤੱਕ ਉਡੀਕ ਕਰੇਗੀ। ਉਸ ਤੋਂ ਬਾਅਦ ਇਹ ਸਿਰਫ਼ ਉਦੋਂ ਕੰਮ ਕਰੇਗੀ ਜਦੋਂ ਆਡੀਓ ਜਾਂ ਵੀਡੀਓ ਕਾਲ ਚੱਲ ਰਹੀ ਹੋਵੇ, ਅਤੇ ਉਦੋਂ ਕਾਲ ਜਾਂ ਪੇਅਰਿੰਗ ਨੂੰ ਤੁਰੰਤ ਤੋੜ ਦੇਵੇਗੀ। ਬਾਕੀ ਸਮੇਂ ਇਹ ਨਿਸ਼ਕਿਰਿਆ ਰਹੇਗੀ।",
        "mode_perm_msg" to "ਇਹ ਡਿਟੈਕਸ਼ਨ ਪੇਅਰਿੰਗ ਸਫਲ ਹੋਣ ਤੱਕ ਉਡੀਕ ਕਰੇਗੀ। ਉਸ ਤੋਂ ਬਾਅਦ ਇਹ ਹਮੇਸ਼ਾ ਕੰਮ ਕਰੇਗੀ: ਕਾਲ ਵਿੱਚ ਹੋਵੋ ਜਾਂ ਨਾ, ਚੈਟ ਵਿੱਚ ਹੋਵੋ ਜਾਂ ਨਾ।",
        "ok" to "ਠੀਕ ਹੈ",
        "det_wait_pair" to "ਪੇਅਰਿੰਗ ਸਫਲ ਹੋਣ ਦੀ ਉਡੀਕ",
        "det_wait_call" to "ਤਿਆਰ: ਕਾਲ ਸ਼ੁਰੂ ਹੋਣ ਉੱਤੇ ਚਾਲੂ ਹੋਵੇਗੀ",
        "armed_none" to "ਸਾਰੀਆਂ ਡਿਟੈਕਸ਼ਨਾਂ ਬੰਦ ਹਨ",
        "armed_n" to "ਡਿਟੈਕਸ਼ਨ ਚਾਲੂ: 3 ਵਿੱਚੋਂ {n}"
    )
    private val or = mapOf(
        "mode_perm" to "ସ୍ଥାୟୀ", "mode_temp" to "ଅସ୍ଥାୟୀ", "mode_on" to "ଚାଲୁ", "mode_off" to "ବନ୍ଦ",
        "mode_temp_title" to "ଅସ୍ଥାୟୀ ଚାଲୁ", "mode_perm_title" to "ସ୍ଥାୟୀ ଚାଲୁ",
        "mode_temp_msg" to "ଏହି ଡିଟେକ୍ସନ୍ ପେୟାରିଂ ସଫଳ ହେବା ପର୍ଯ୍ୟନ୍ତ ଅପେକ୍ଷା କରିବ। ଏହାପରେ ଏହା କେବଳ ଅଡିଓ କିମ୍ବା ଭିଡିଓ କଲ୍ ଚାଲିଥିବା ବେଳେ କାମ କରିବ, ଏବଂ ସେତେବେଳେ କଲ୍ କିମ୍ବା ପେୟାରିଂକୁ ତୁରନ୍ତ ବିଚ୍ଛିନ୍ନ କରିବ। ଅନ୍ୟ ସମୟରେ ଏହା ନିଷ୍କ୍ରିୟ ରହିବ।",
        "mode_perm_msg" to "ଏହି ଡିଟେକ୍ସନ୍ ପେୟାରିଂ ସଫଳ ହେବା ପର୍ଯ୍ୟନ୍ତ ଅପେକ୍ଷା କରିବ। ଏହାପରେ ଏହା ସବୁବେଳେ କାମ କରିବ: କଲ୍ ଚାଲିଥାଉ ବା ନଥାଉ, ଚାଟ୍ ହେଉଥାଉ ବା ନହେଉ।",
        "ok" to "ଠିକ୍ ଅଛି",
        "det_wait_pair" to "ପେୟାରିଂ ସଫଳ ହେବା ପାଇଁ ଅପେକ୍ଷା",
        "det_wait_call" to "ପ୍ରସ୍ତୁତ: କଲ୍ ଆରମ୍ଭ ହେଲେ ଚାଲୁ ହେବ",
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
