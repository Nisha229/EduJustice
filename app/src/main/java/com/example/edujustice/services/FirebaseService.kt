package com.example.edujusticeai.services

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.tasks.await

object FirebaseService {
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val storage: FirebaseStorage by lazy { FirebaseStorage.getInstance() }

    fun currentUser() = auth.currentUser

    suspend fun register(name: String, email: String, password: String): Result<Unit> = runCatching {
        auth.createUserWithEmailAndPassword(email, password).await()
        val uid = auth.currentUser!!.uid
        val data = mapOf(
            "name" to name,
            "email" to email,
            "createdAt" to System.currentTimeMillis()
        )
        db.collection("users").document(uid).set(data).await()
    }

    suspend fun login(email: String, password: String): Result<Unit> = runCatching {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun signInAnonymously(): Result<Unit> = runCatching {
        auth.signInAnonymously().await()
    }

    fun signOut() { auth.signOut() }

    suspend fun getUserProfile(): Result<Map<String, Any>?> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching null
        val snap = db.collection("users").document(uid).get().await()
        if (snap.exists()) snap.data else null
    }

    suspend fun setUserInstitute(instituteId: String): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: throw IllegalStateException("Not logged in")
        db.collection("users").document(uid).set(mapOf("instituteId" to instituteId), com.google.firebase.firestore.SetOptions.merge()).await()
    }

    suspend fun setUserProfile(name: String?, gender: String?, institution: String?, place: String?): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: throw IllegalStateException("Not logged in")
        val data = mutableMapOf<String, Any>()
        if (!name.isNullOrBlank()) data["name"] = name
        if (!gender.isNullOrBlank()) data["gender"] = gender
        if (!institution.isNullOrBlank()) data["institution"] = institution
        if (!place.isNullOrBlank()) data["place"] = place
        db.collection("users").document(uid).set(data, com.google.firebase.firestore.SetOptions.merge()).await()
    }

    suspend fun signInWithGoogle(idToken: String): Result<Unit> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).await()
    }

    suspend fun uploadImage(userId: String?, uri: Uri): Result<String> = runCatching {
        // Ensure we have an auth context for Storage rules
        val uid = userId ?: auth.currentUser?.uid ?: run {
            auth.signInAnonymously().await()
            auth.currentUser?.uid
        }
        val path = "complaints/${uid ?: "anon"}/${System.currentTimeMillis()}.jpg"
        val ref = storage.reference.child(path)
        val meta = StorageMetadata.Builder()
            .setContentType("image/jpeg")
            .build()
        ref.putFile(uri, meta).await()
        ref.downloadUrl.await().toString()
    }

    suspend fun submitComplaint(c: Complaint): Result<String> = runCatching {
        val uid = auth.currentUser?.uid
        val base = c.toMap().toMutableMap()
        if (uid != null) {
            base["reporterId"] = uid
            val prof = db.collection("users").document(uid).get().await()
            base["reporterName"] = prof.getString("name") ?: ""
            base["reporterGender"] = prof.getString("gender") ?: ""
            base["reporterInstitution"] = prof.getString("institution") ?: ""
            base["reporterPlace"] = prof.getString("place") ?: ""
        }
        val ref = db.collection("complaints").add(base).await()
        val id = ref.id
        if (uid != null) {
            db.collection("users").document(uid).collection("complaints").document(id).set(base + mapOf("id" to id)).await()
        }
        id
    }

    suspend fun queueToInstitute(complaintId: String, instituteId: String): Result<Unit> = runCatching {
        val data = mapOf(
            "instituteId" to instituteId,
            "status" to "SentToInstitute",
            "lastUpdateAt" to System.currentTimeMillis(),
            "deadlineAt" to System.currentTimeMillis() + 36L * 60 * 60 * 1000 // default 36h SLA
        )
        db.collection("complaints").document(complaintId).update(data).await()
        db.collection("institutes").document(instituteId)
            .collection("queue").document(complaintId).set(mapOf("createdAt" to System.currentTimeMillis())).await()
    }

    suspend fun getUserInstituteAndRole(): Result<Pair<String?, String?>> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching null to null
        val snap = db.collection("users").document(uid).get().await()
        val instituteId = snap.getString("instituteId")
        val role = snap.getString("role")
        instituteId to role
    }

    suspend fun listInstituteQueue(instituteId: String): Result<List<Map<String, Any?>>> = runCatching {
        val q = db.collection("institutes").document(instituteId).collection("queue").get().await()
        val items = mutableListOf<Map<String, Any?>>()
        for (doc in q.documents) {
            val cid = doc.id
            val cSnap = db.collection("complaints").document(cid).get().await()
            if (cSnap.exists()) {
                val data = cSnap.data ?: emptyMap()
                items.add(data + mapOf("id" to cid))
            }
        }
        items
    }

    suspend fun acknowledgeComplaint(complaintId: String, instituteId: String): Result<Unit> = runCatching {
        db.collection("complaints").document(complaintId).update(
            mapOf(
                "status" to "InReview",
                "lastUpdateAt" to System.currentTimeMillis()
            )
        ).await()
        db.collection("institutes").document(instituteId).collection("queue").document(complaintId).delete().await()
    }

    suspend fun escalateComplaint(complaintId: String, to: String): Result<Unit> = runCatching {
        db.collection("complaints").document(complaintId).update(
            mapOf(
                "status" to "Escalated",
                "escalatedTo" to to,
                "lastUpdateAt" to System.currentTimeMillis()
            )
        ).await()
    }

    suspend fun markEscalated(complaintId: String, target: String): Result<Unit> = runCatching {
        db.collection("complaints").document(complaintId).update(
            mapOf(
                "status" to "Escalated",
                "escalatedTo" to target,
                "lastUpdateAt" to System.currentTimeMillis()
            )
        ).await()
    }

    fun complaintsQueryForUser(uid: String?) = db.collection("complaints")
        .whereEqualTo("userId", uid)
        .orderBy("timestamp")

    // Mentor chat
    suspend fun sendMentorMessage(text: String, anonymous: Boolean): Result<Unit> = runCatching {
        val uid = if (anonymous) null else currentUser()?.uid
        val data = mapOf(
            "userId" to uid,
            "text" to text,
            "timestamp" to System.currentTimeMillis()
        )
        db.collection("mentor_chats").add(data).await()
    }

    fun mentorMessagesQuery() = db.collection("mentor_chats").orderBy("timestamp")

    // Aid list (NGO/Scholarships)
    suspend fun fetchAidList(): Result<List<Map<String, Any>>> = runCatching {
        val snap = db.collection("aid").get().await()
        snap.documents.mapNotNull { it.data }
    }

    // User-side complaints (per-user subcollection)
    suspend fun listUserComplaints(): Result<List<Map<String, Any?>>> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching emptyList()
        val q = db.collection("users").document(uid).collection("complaints").orderBy("timestamp").get().await()
        q.documents.map { (it.data ?: emptyMap()) + mapOf("id" to it.id) }
    }

    // Safety zones for map overlays
    suspend fun fetchZones(): Result<List<Map<String, Any>>> = runCatching {
        val snap = db.collection("zones").get().await()
        snap.documents.mapNotNull { it.data }
    }
}

data class Complaint(
    val userId: String?,
    val category: String,
    val description: String,
    val imageURL: String?,
    val isAnonymous: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "Submitted",
    val instituteId: String? = null,
    val lastUpdateAt: Long = System.currentTimeMillis(),
    val deadlineAt: Long? = null,
    val escalatedTo: String? = null
) {
    fun toMap() = mapOf(
        "userId" to userId,
        "category" to category,
        "description" to description,
        "imageURL" to imageURL,
        "isAnonymous" to isAnonymous,
        "timestamp" to timestamp,
        "status" to status,
        "instituteId" to instituteId,
        "lastUpdateAt" to lastUpdateAt,
        "deadlineAt" to deadlineAt,
        "escalatedTo" to escalatedTo
    )
}
