package com.example.service

import android.os.Handler
import android.os.Looper
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

data class PeerInfo(val deviceId: String, val session: String, val name: String)

data class SignalMsg(
    val from: String,
    val fromSession: String,
    val kind: String,      // "sdp" | "ice"
    val payload: String,   // JSON text
    val seq: Long
)

/**
 * Minimal rendezvous over Firestore. It is used ONLY for the very first WebRTC handshake
 * (SDP offer/answer + ICE candidates). As soon as the WebRTC DataChannel opens, the engine calls
 * [leave], deletes everything it wrote here, and all further traffic (calls, chat, files) goes
 * directly phone-to-phone.
 *
 * Firestore layout:
 *   channels/{channelId}/peers/{deviceId}      -> presence (session, name, seen)
 *   channels/{channelId}/signals/{autoId}      -> handshake messages (deleted once read)
 *
 * channelId is a PBKDF2 hash of username+password, so only devices that typed the same
 * credentials end up in the same channel.
 */
class FirestoreSignaling(
    private val channelId: String,
    private val deviceId: String,
    val session: String,
    private val deviceName: String,
    private val onPeers: (List<PeerInfo>) -> Unit,
    private val onSignal: (SignalMsg) -> Unit,
    private val onError: (String) -> Unit
) {
    private val main = Handler(Looper.getMainLooper())
    private val db = FirebaseFirestore.getInstance()
    private val channelRef = db.collection("channels").document(channelId)
    private val peersRef = channelRef.collection("peers")
    private val signalsRef = channelRef.collection("signals")
    private val meRef = peersRef.document(deviceId)

    private var peersReg: ListenerRegistration? = null
    private var signalsReg: ListenerRegistration? = null
    private var seq = 0L
    private var running = false

    private val heartbeat = object : Runnable {
        override fun run() {
            if (!running) return
            meRef.update("seen", FieldValue.serverTimestamp())
            main.postDelayed(this, HEARTBEAT_MS)
        }
    }

    fun join() {
        running = true
        meRef.set(
            mapOf(
                "session" to session,
                "name" to deviceName,
                "seen" to FieldValue.serverTimestamp()
            )
        ).addOnFailureListener { onError("Firestore: ${it.message}") }

        peersReg = peersRef.addSnapshotListener { snap, e ->
            if (e != null) {
                onError("Firestore: ${e.message}")
                return@addSnapshotListener
            }
            if (snap == null || !running) return@addSnapshotListener

            // Compare server timestamps only (never the phone clock) so clock skew can't matter.
            val own = snap.documents.firstOrNull { it.id == deviceId } ?: return@addSnapshotListener
            if (own.metadata.hasPendingWrites()) return@addSnapshotListener
            val ownSeen = own.getTimestamp("seen")?.seconds ?: return@addSnapshotListener

            val others = snap.documents
                .filter { it.id != deviceId }
                .mapNotNull { d ->
                    val seen = d.getTimestamp("seen")?.seconds ?: return@mapNotNull null
                    if (ownSeen - seen > STALE_SECONDS) null
                    else PeerInfo(
                        deviceId = d.id,
                        session = d.getString("session") ?: "",
                        name = d.getString("name") ?: "Peer"
                    )
                }
            main.post { if (running) onPeers(others) }
        }

        signalsReg = signalsRef.whereEqualTo("to", deviceId).addSnapshotListener { snap, e ->
            if (e != null) {
                onError("Firestore: ${e.message}")
                return@addSnapshotListener
            }
            if (snap == null || !running) return@addSnapshotListener
            val batch = ArrayList<SignalMsg>()
            for (change in snap.documentChanges) {
                if (change.type != DocumentChange.Type.ADDED) continue
                val doc = change.document
                val forMe = doc.getString("toSession") == session
                if (forMe) {
                    batch += SignalMsg(
                        from = doc.getString("from") ?: "",
                        fromSession = doc.getString("fromSession") ?: "",
                        kind = doc.getString("kind") ?: "",
                        payload = doc.getString("payload") ?: "",
                        seq = doc.getLong("seq") ?: 0L
                    )
                }
                doc.reference.delete() // read once, then gone (also clears stale leftovers)
            }
            batch.sortedBy { it.seq }.forEach { m -> main.post { if (running) onSignal(m) } }
        }

        main.postDelayed(heartbeat, HEARTBEAT_MS)
    }

    fun send(toDevice: String, toSession: String, kind: String, payload: String) {
        if (!running) return
        signalsRef.add(
            mapOf(
                "from" to deviceId,
                "fromSession" to session,
                "to" to toDevice,
                "toSession" to toSession,
                "kind" to kind,
                "payload" to payload,
                "seq" to seq++,
                "ts" to FieldValue.serverTimestamp()
            )
        ).addOnFailureListener { onError("Firestore: ${it.message}") }
    }

    /** Stops listening and removes our presence document. */
    fun leave() {
        if (!running) return
        running = false
        main.removeCallbacks(heartbeat)
        peersReg?.remove(); peersReg = null
        signalsReg?.remove(); signalsReg = null
        meRef.delete()
    }

    companion object {
        private const val HEARTBEAT_MS = 15_000L
        private const val STALE_SECONDS = 60L
    }
}
