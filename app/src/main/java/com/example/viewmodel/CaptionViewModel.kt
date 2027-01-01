package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthHelper
import com.example.data.CaptionRepository
import com.example.model.CaptionCategory
import com.example.model.CaptionItem
import com.example.model.DefaultSeedData
import com.example.util.CaptionImageExporter
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DownloadModalState {
    data object Hidden : DownloadModalState
    data class Countdown(val caption: CaptionItem, val secondsLeft: Int) : DownloadModalState
    data class Rendering(val caption: CaptionItem) : DownloadModalState
    data class Success(val caption: CaptionItem, val shareUri: Uri) : DownloadModalState
    data class Error(val caption: CaptionItem, val message: String) : DownloadModalState
}

data class AdminState(
    val isSignedIn: Boolean = false,
    val isAdmin: Boolean = false,
    val email: String? = null,
    val checkingRole: Boolean = false,
    val showAuthDialog: Boolean = false,
    val showPanelSheet: Boolean = false,
    val editingCaption: CaptionItem? = null,
    val isBusy: Boolean = false,
)

class CaptionViewModel(
    private val repository: CaptionRepository,
) : ViewModel() {

    private val auth: FirebaseAuth = Firebase.auth

    private val _selectedCategoryId = MutableStateFlow(ALL_CATEGORY_ID)
    val selectedCategoryId: StateFlow<String> = _selectedCategoryId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchVisible = MutableStateFlow(false)
    val isSearchVisible: StateFlow<Boolean> = _isSearchVisible.asStateFlow()

    private val _downloadState = MutableStateFlow<DownloadModalState>(DownloadModalState.Hidden)
    val downloadState: StateFlow<DownloadModalState> = _downloadState.asStateFlow()

    private val _adminState = MutableStateFlow(AdminState())
    val adminState: StateFlow<AdminState> = _adminState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    // Live Firestore streams with graceful fallback to default Bengali data
    private val firestoreCategories: StateFlow<Pair<List<CaptionCategory>, Boolean>> =
        repository.observeCategories()
            .map<List<CaptionCategory>, Pair<List<CaptionCategory>, Boolean>> { list ->
                list to true
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Using fallback categories due to Firestore stream error", firestoreError ?: error)
                emit(emptyList<CaptionCategory>() to false)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList<CaptionCategory>() to false,
            )

    private val firestoreCaptions: StateFlow<Pair<List<CaptionItem>, Boolean>> =
        repository.observeCaptions()
            .map<List<CaptionItem>, Pair<List<CaptionItem>, Boolean>> { list ->
                list to true
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Using fallback captions due to Firestore stream error", firestoreError ?: error)
                emit(emptyList<CaptionItem>() to false)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList<CaptionItem>() to false,
            )

    val isUsingDemoData: StateFlow<Boolean> = firestoreCaptions
        .map { (list, _) -> list.isEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = true,
        )

    val isFirestoreConnected: StateFlow<Boolean> = combine(
        firestoreCategories,
        firestoreCaptions,
    ) { cats, caps -> cats.second || caps.second }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = false,
        )

    val categories: StateFlow<List<CaptionCategory>> = firestoreCategories
        .map { (list, _) -> if (list.isNotEmpty()) list else DefaultSeedData.categories }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DefaultSeedData.categories,
        )

    val allCaptions: StateFlow<List<CaptionItem>> = firestoreCaptions
        .map { (list, _) -> if (list.isNotEmpty()) list else DefaultSeedData.captions }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DefaultSeedData.captions,
        )

    val filteredCaptions: StateFlow<List<CaptionItem>> = combine(
        allCaptions,
        _selectedCategoryId,
        _searchQuery,
    ) { items, categoryId, query ->
        val normalizedQuery = query.trim().lowercase()
        items.filter { item ->
            val matchesCategory = categoryId == ALL_CATEGORY_ID || item.categoryId == categoryId
            val matchesSearch = normalizedQuery.isEmpty() ||
                item.text.lowercase().contains(normalizedQuery) ||
                item.categoryName.lowercase().contains(normalizedQuery)
            matchesCategory && matchesSearch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DefaultSeedData.captions,
    )

    private var downloadJob: Job? = null
    private val headerTapTimestamps = mutableListOf<Long>()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user == null) {
            _adminState.value = _adminState.value.copy(
                isSignedIn = false,
                isAdmin = false,
                email = null,
                checkingRole = false,
                showPanelSheet = false,
                editingCaption = null,
            )
        } else {
            val isBootstrapped = AuthHelper.isBootstrappedAdminEmail(
                user.email,
                user.isEmailVerified,
            )
            _adminState.value = _adminState.value.copy(
                isSignedIn = true,
                isAdmin = isBootstrapped,
                email = user.email,
                checkingRole = !isBootstrapped,
            )
            if (!isBootstrapped) {
                viewModelScope.launch {
                    val allowed = repository.checkAdminRole(
                        uid = user.uid,
                        email = user.email,
                        emailVerified = user.isEmailVerified,
                    )
                    _adminState.value = _adminState.value.copy(
                        isAdmin = allowed,
                        checkingRole = false,
                    )
                }
            }
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
        downloadJob?.cancel()
    }

    fun selectCategory(categoryId: String) {
        _selectedCategoryId.value = categoryId
    }

    fun toggleSearch() {
        val next = !_isSearchVisible.value
        _isSearchVisible.value = next
        if (!next) {
            _searchQuery.value = ""
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun notifyMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    /**
     * Hidden Admin Trigger: tapping the header title 5 times within 3 seconds
     * opens the Secret Admin Login modal.
     */
    fun onHeaderTitleTapped(): Boolean {
        val now = System.currentTimeMillis()
        headerTapTimestamps.add(now)
        headerTapTimestamps.removeAll { now - it > SECRET_TAP_WINDOW_MS }
        if (headerTapTimestamps.size >= SECRET_TAP_COUNT) {
            headerTapTimestamps.clear()
            if (_adminState.value.isAdmin) {
                _adminState.value = _adminState.value.copy(showPanelSheet = true, editingCaption = null)
            } else {
                _adminState.value = _adminState.value.copy(showAuthDialog = true)
            }
            return true
        }
        return false
    }

    fun dismissAuthDialog() {
        _adminState.value = _adminState.value.copy(showAuthDialog = false)
    }

    fun openAdminPanel(editingCaption: CaptionItem? = null) {
        if (!_adminState.value.isAdmin) return
        _adminState.value = _adminState.value.copy(
            showPanelSheet = true,
            editingCaption = editingCaption,
        )
    }

    fun closeAdminPanel() {
        _adminState.value = _adminState.value.copy(
            showPanelSheet = false,
            editingCaption = null,
        )
    }

    fun startDownloadFlow(context: Context, caption: CaptionItem) {
        downloadJob?.cancel()
        val appContext = context.applicationContext
        downloadJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _downloadState.value = DownloadModalState.Countdown(caption, sec)
                delay(1000L)
            }
            _downloadState.value = DownloadModalState.Rendering(caption)
            val result = CaptionImageExporter.exportCaptionPng(appContext, caption)
            result.onSuccess { exported ->
                _downloadState.value = DownloadModalState.Success(caption, exported.shareUri)
            }.onFailure { error ->
                _downloadState.value = DownloadModalState.Error(
                    caption,
                    error.localizedMessage ?: "ছবি তৈরি করা যায়নি। আবার চেষ্টা করুন।",
                )
            }
        }
    }

    fun dismissDownloadModal() {
        downloadJob?.cancel()
        _downloadState.value = DownloadModalState.Hidden
    }

    fun addCategory(name: String, emoji: String) {
        if (!_adminState.value.isAdmin) return
        viewModelScope.launch {
            _adminState.value = _adminState.value.copy(isBusy = true)
            val nextOrder = (categories.value.maxOfOrNull { it.order } ?: -1L) + 1L
            val result = repository.addCategory(name, emoji, nextOrder)
            _adminState.value = _adminState.value.copy(isBusy = false)
            result.onSuccess {
                notifyMessage("নতুন ক্যাটাগরি যোগ করা হয়েছে!")
            }.onFailure { e ->
                notifyMessage(e.localizedMessage ?: "ক্যাটাগরি যোগ করা যায়নি।")
            }
        }
    }

    fun deleteCategory(category: CaptionCategory) {
        if (!_adminState.value.isAdmin) return
        viewModelScope.launch {
            _adminState.value = _adminState.value.copy(isBusy = true)
            val result = repository.deleteCategory(category.id)
            _adminState.value = _adminState.value.copy(isBusy = false)
            result.onSuccess {
                if (_selectedCategoryId.value == category.id) {
                    _selectedCategoryId.value = ALL_CATEGORY_ID
                }
                notifyMessage("ক্যাটাগরি মুছে ফেলা হয়েছে।")
            }.onFailure { e ->
                notifyMessage(e.localizedMessage ?: "ক্যাটাগরি মুছা যায়নি।")
            }
        }
    }

    fun saveCaption(
        editingCaption: CaptionItem?,
        category: CaptionCategory,
        text: String,
        gradientId: String,
        imageUrl: String,
    ) {
        if (!_adminState.value.isAdmin) return
        viewModelScope.launch {
            _adminState.value = _adminState.value.copy(isBusy = true)
            val result = if (editingCaption != null && !editingCaption.id.startsWith("demo_")) {
                repository.updateCaption(
                    captionId = editingCaption.id,
                    category = category,
                    text = text,
                    gradientId = gradientId,
                    imageUrl = imageUrl,
                )
            } else {
                repository.addCaption(
                    category = category,
                    text = text,
                    gradientId = gradientId,
                    imageUrl = imageUrl,
                )
            }
            _adminState.value = _adminState.value.copy(
                isBusy = false,
                editingCaption = null,
            )
            result.onSuccess {
                notifyMessage(
                    if (editingCaption != null) "ক্যাপশন আপডেট হয়েছে!" else "নতুন ক্যাপশন প্রকাশ হয়েছে!",
                )
                _adminState.value = _adminState.value.copy(showPanelSheet = false)
            }.onFailure { e ->
                notifyMessage(e.localizedMessage ?: "ক্যাপশন সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun deleteCaption(caption: CaptionItem) {
        if (!_adminState.value.isAdmin) return
        if (caption.id.startsWith("demo_")) {
            notifyMessage("এটি ডেমো ক্যাপশন। আগে ডিফল্ট ডেটা ইমপোর্ট করুন।")
            return
        }
        viewModelScope.launch {
            _adminState.value = _adminState.value.copy(isBusy = true)
            val result = repository.deleteCaption(caption.id)
            _adminState.value = _adminState.value.copy(isBusy = false)
            result.onSuccess {
                notifyMessage("ক্যাপশন মুছে ফেলা হয়েছে।")
            }.onFailure { e ->
                notifyMessage(e.localizedMessage ?: "ক্যাপশন মুছা যায়নি।")
            }
        }
    }

    fun seedDefaultDataToFirestore() {
        if (!_adminState.value.isAdmin) return
        viewModelScope.launch {
            _adminState.value = _adminState.value.copy(isBusy = true)
            val result = repository.seedDefaultData()
            _adminState.value = _adminState.value.copy(isBusy = false)
            result.onSuccess {
                notifyMessage("ডিফল্ট ক্যাটাগরি ও ক্যাপশন Firestore-এ সেভ হয়েছে!")
            }.onFailure { e ->
                notifyMessage(e.localizedMessage ?: "ডেটা ইমপোর্ট করা যায়নি।")
            }
        }
    }

    companion object {
        const val ALL_CATEGORY_ID = "all"
        private const val SECRET_TAP_COUNT = 5
        private const val SECRET_TAP_WINDOW_MS = 3000L
        private const val TAG = "CaptionVM"
    }
}
