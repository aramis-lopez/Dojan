package com.EcoBit.PlanetGo.data

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.EcoBit.PlanetGo.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val uid: String, val displayName: String, val email: String, val demo: Boolean) : AuthState
}

/**
 * Fuente de datos única: Firebase Auth + Firestore.
 * También tiene un "modo demo" local (sin cuenta) para presentar la app aunque no haya red.
 * Todas las escrituras se aplican primero en memoria (UI instantánea) y luego se sincronizan.
 */
class Repository(private val context: Context, private val content: Content) {

    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    private val db: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull()
    private val prefs = context.getSharedPreferences("planetgo", Context.MODE_PRIVATE)

    private val _auth = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _auth.asStateFlow()

    private val _family = MutableStateFlow<Family?>(null)
    val family: StateFlow<Family?> = _family.asStateFlow()

    /** true cuando ya sabemos si la familia existe (para decidir si mostrar el registro). */
    private val _familyLoaded = MutableStateFlow(false)
    val familyLoaded: StateFlow<Boolean> = _familyLoaded.asStateFlow()

    private val _receipts = MutableStateFlow<List<Receipt>>(emptyList())
    val receipts: StateFlow<List<Receipt>> = _receipts.asStateFlow()

    private val _sensors = MutableStateFlow(SensorState())
    val sensors: StateFlow<SensorState> = _sensors.asStateFlow()

    private val _events = MutableStateFlow(content.events)
    val events: StateFlow<List<EcoEvent>> = _events.asStateFlow()

    private var familyReg: ListenerRegistration? = null
    private var receiptsReg: ListenerRegistration? = null
    private var deviceReg: ListenerRegistration? = null
    private var eventsReg: ListenerRegistration? = null
    private var listenedDevice = ""

    private val isDemo get() = (_auth.value as? AuthState.SignedIn)?.demo == true
    private val uid get() = (_auth.value as? AuthState.SignedIn)?.uid

    init {
        val user = auth?.currentUser
        when {
            prefs.getBoolean("demo", false) -> startDemo()
            user != null -> onSignedIn(user.uid, user.displayName ?: "", user.email ?: "")
            else -> _auth.value = AuthState.SignedOut
        }
        listenEvents()
    }

    // region Autenticación

    suspend fun signInWithGoogle(activityContext: Context): Result<Unit> = runCatching {
        val fbAuth = auth ?: error("Firebase no está configurado")
        val option = GetSignInWithGoogleOption.Builder(context.getString(R.string.default_web_client_id)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = CredentialManager.create(activityContext).getCredential(activityContext, request)
        val credential = result.credential
        require(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Credencial inesperada"
        }
        val google = GoogleIdTokenCredential.createFrom(credential.data)
        val user = fbAuth.signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await().user
            ?: error("No se pudo iniciar sesión")
        prefs.edit().putBoolean("demo", false).apply()
        onSignedIn(user.uid, user.displayName ?: google.displayName ?: "", user.email ?: "")
    }

    fun startDemo() {
        prefs.edit().putBoolean("demo", true).apply()
        _auth.value = AuthState.SignedIn("demo", "", "", demo = true)
        _family.value = prefs.getString("demo_family", null)?.let { runCatching { Family.from("demo", jsonToMap(JSONObject(it))) }.getOrNull() }
        _receipts.value = prefs.getString("demo_receipts", null)?.let { s ->
            runCatching { JSONArray(s).let { a -> (0 until a.length()).map { Receipt.from(jsonToMap(a.getJSONObject(it))) } } }.getOrNull()
        } ?: emptyList()
        _familyLoaded.value = true
    }

    fun signOut() {
        detach()
        auth?.signOut()
        prefs.edit().putBoolean("demo", false).remove("profile").apply()
        _family.value = null
        _receipts.value = emptyList()
        _sensors.value = SensorState()
        _familyLoaded.value = false
        _auth.value = AuthState.SignedOut
    }

    private fun onSignedIn(uid: String, name: String, email: String) {
        _auth.value = AuthState.SignedIn(uid, name, email, demo = false)
        _familyLoaded.value = false
        val store = db ?: return
        familyReg?.remove()
        familyReg = store.collection("families").document(uid).addSnapshotListener { snap, err ->
            if (err != null) { _familyLoaded.value = true; return@addSnapshotListener }
            val data = snap?.data
            if (data != null) {
                val fam = Family.from(uid, data)
                // Evita que un eco viejo pise un cambio local más reciente.
                val local = _family.value
                if (local == null || fam.updatedAt >= local.updatedAt - 1) _family.value = fam
                listenDevice(fam.deviceCode)
            } else if (snap?.metadata?.isFromCache == true) {
                // Caché vacía (instalación nueva): esperamos la respuesta del servidor.
                return@addSnapshotListener
            } else {
                _family.value = null
            }
            _familyLoaded.value = true
        }
        receiptsReg?.remove()
        receiptsReg = store.collection("families").document(uid).collection("receipts")
            .addSnapshotListener { snap, _ ->
                _receipts.value = snap?.documents?.mapNotNull { it.data?.let(Receipt::from) }?.sortedByDescending { it.createdAt } ?: emptyList()
            }
    }

    private fun detach() {
        familyReg?.remove(); receiptsReg?.remove(); deviceReg?.remove()
        familyReg = null; receiptsReg = null; deviceReg = null; listenedDevice = ""
    }

    // endregion

    // region Familia

    fun saveFamily(f: Family) {
        val updated = f.copy(updatedAt = System.currentTimeMillis())
        _family.value = updated
        if (isDemo) {
            prefs.edit().putString("demo_family", JSONObject(updated.toMap()).toString()).apply()
            listenDevice(updated.deviceCode)
            return
        }
        val id = uid ?: return
        db?.collection("families")?.document(id)?.set(updated.toMap())
        listenDevice(updated.deviceCode)
    }

    fun updateFamily(block: (Family) -> Family) {
        val current = _family.value ?: return
        saveFamily(block(current))
    }

    fun updateProfile(profileId: String, block: (Profile) -> Profile) = updateFamily { f ->
        f.copy(profiles = f.profiles.map { if (it.id == profileId) block(it) else it })
    }

    fun addReceipt(r: Receipt) {
        val withKg = r.copy(kg = Footprint.receiptKg(r, content.factors))
        _receipts.value = (listOf(withKg) + _receipts.value.filter { it.id != r.id }).sortedByDescending { it.createdAt }
        if (isDemo) { persistDemoReceipts(); return }
        val id = uid ?: return
        db?.collection("families")?.document(id)?.collection("receipts")?.document(withKg.id)?.set(withKg.toMap(), SetOptions.merge())
    }

    fun deleteReceipt(r: Receipt) {
        _receipts.value = _receipts.value.filter { it.id != r.id }
        if (isDemo) { persistDemoReceipts(); return }
        val id = uid ?: return
        db?.collection("families")?.document(id)?.collection("receipts")?.document(r.id)?.delete()
    }

    private fun persistDemoReceipts() {
        prefs.edit().putString("demo_receipts", JSONArray(_receipts.value.map { JSONObject(it.toMap()) }).toString()).apply()
    }

    /** Borra todos los datos de la familia (y la cuenta si es posible). */
    suspend fun deleteAllData(): Result<Unit> = runCatching {
        if (isDemo) {
            prefs.edit().clear().apply()
        } else {
            val id = uid ?: return@runCatching
            val store = db ?: return@runCatching
            val receipts = store.collection("families").document(id).collection("receipts").get().await()
            receipts.documents.forEach { it.reference.delete().await() }
            _family.value?.deviceCode?.takeIf { it.isNotBlank() }?.let { runCatching { store.collection("devices").document(it).delete().await() } }
            store.collection("families").document(id).delete().await()
            runCatching { auth?.currentUser?.delete()?.await() }
        }
        signOut()
    }

    // endregion

    // region Medidores y eventos

    private fun listenDevice(code: String) {
        if (code == listenedDevice) return
        deviceReg?.remove(); deviceReg = null
        listenedDevice = code
        if (code.isBlank()) { _sensors.value = SensorState(); return }
        val store = db ?: return
        deviceReg = store.collection("devices").document(code).addSnapshotListener { snap, _ ->
            _sensors.value = if (snap?.exists() == true) SensorState.from(snap.data) else SensorState()
        }
    }

    /** Registra el código de medidores para que el simulador web pueda escribir en él. */
    fun registerDevice(code: String) {
        val id = uid ?: return
        if (isDemo) return
        db?.collection("devices")?.document(code)?.set(mapOf("familyId" to id, "createdAt" to System.currentTimeMillis()), SetOptions.merge())
    }

    private fun listenEvents() {
        val store = db ?: return
        eventsReg = store.collection("events").addSnapshotListener { snap, _ ->
            val remote = snap?.documents?.mapNotNull { d ->
                d.data?.let { runCatching { Content.parseEvent(JSONObject(it + ("id" to d.id))) }.getOrNull() }
            } ?: emptyList()
            val merged = (content.events.associateBy { it.id } + remote.associateBy { it.id }).values
            _events.value = merged.sortedBy { it.date + it.time }
        }
    }

    // endregion

    var savedProfileId: String?
        get() = prefs.getString("profile", null)
        set(value) { prefs.edit().putString("profile", value).apply() }

    companion object {
        fun jsonToMap(o: JSONObject): Map<String, Any?> = o.keys().asSequence().associateWith { k -> unwrap(o.get(k)) }
        private fun unwrap(v: Any?): Any? = when (v) {
            is JSONObject -> jsonToMap(v)
            is JSONArray -> (0 until v.length()).map { unwrap(v.get(it)) }
            JSONObject.NULL -> null
            else -> v
        }
    }
}
