package com.example.model

/** Texts of the 3-way detection buttons (Sensors tab). English and Bengali; other languages show English. */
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

    fun get(lang: IndianLanguage, key: String): String {
        val m = if (lang == IndianLanguage.BENGALI) bn else en
        return m[key] ?: en[key] ?: key
    }
}
