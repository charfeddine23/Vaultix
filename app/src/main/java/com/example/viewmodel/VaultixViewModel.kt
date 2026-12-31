package com.example.viewmodel

import android.app.Application
import android.net.ConnectivityManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.data.PreferencesManager
import com.example.data.SavingsHistoryCodec
import com.example.data.SavingsMovementEntry
import com.example.data.SessionMetaStore
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.data.VaultDisplayStateStore
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import com.example.sms.AlgPosteSmsAnalyzer
import com.example.sms.AlgPosteSmsCodec
import com.example.sms.ArchivedSmsStudyReport
import com.example.sms.SmsBalanceSnapshot
import com.example.sms.SmsFailedTransactionEntry
import com.example.sms.SmsSuggestionEntry
import com.example.sms.SmsTaxAnomalyEntry
import com.example.update.AppUpdateUiState
import com.example.crypto.BinanceCryptoCodec
import com.example.crypto.CryptoHoldingEntry
import com.example.crypto.CryptoMarketPriceEntry
import com.example.market.GoldAssetCodec
import com.example.market.GoldAssetHolding
import com.example.market.SquareMarketCodec
import com.example.market.SquareMarketSnapshot
import com.example.cloud.CloudSyncUiState
import com.example.telemetry.DeveloperConsoleUiState
import com.example.telemetry.DeveloperTelemetryRepository
import com.example.cloud.GoogleAuthUiState
import com.example.cloud.GoogleDriveAutoBackupConfig
import com.example.cloud.GoogleDriveBackupPrefs
import com.example.cloud.VaultixCloudRepository
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth


@OptIn(ExperimentalCoroutinesApi::class)
class VaultixViewModel(application: Application) : AndroidViewModel(application) {
    internal val guestDatabase = AppDatabase.getDatabase(application)
    internal val cloudSessionDatabase = AppDatabase.getCloudSessionDatabase(application)
    internal val prefsManager = PreferencesManager(application)

    internal val _storageRealm = MutableStateFlow(
        when (SessionMetaStore.resolveStartupRealm(application)) {
            SessionMetaStore.REALM_CLOUD -> StorageRealm.CLOUD_MEMORY
            SessionMetaStore.REALM_GUEST -> StorageRealm.GUEST
            else -> StorageRealm.SIGNED_OUT
        }
    )

    internal val _activeCloudUid = MutableStateFlow(
        if (_storageRealm.value == StorageRealm.CLOUD_MEMORY) {
            SessionMetaStore.getLastCloudUid(application)
        } else {
            ""
        }
    )

    val activeVaultSessionKey: StateFlow<String> = combine(_storageRealm, _activeCloudUid) { realm, uid ->
        when (realm) {
            StorageRealm.CLOUD_MEMORY -> "cloud_${uid.ifBlank { "session" }}"
            StorageRealm.GUEST -> "guest_local"
            StorageRealm.SIGNED_OUT -> "signed_out"
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        when (_storageRealm.value) {
            StorageRealm.CLOUD_MEMORY -> "cloud_${SessionMetaStore.getLastCloudUid(application).ifBlank { "session" }}"
            StorageRealm.GUEST -> "guest_local"
            StorageRealm.SIGNED_OUT -> "signed_out"
        }
    )

    internal fun activeDatabase(): AppDatabase =
        if (_storageRealm.value == StorageRealm.GUEST) guestDatabase else cloudSessionDatabase

    internal fun activeDao() = activeDatabase().appDao()

    val settings: StateFlow<UserSettings> = prefsManager.settingsFlow

    val allTransactions: StateFlow<List<TransactionEntity>> = _storageRealm
        .flatMapLatest { realm ->
            when (realm) {
                StorageRealm.GUEST -> guestDatabase.appDao().getAllTransactions()
                StorageRealm.CLOUD_MEMORY -> cloudSessionDatabase.appDao().getAllTransactions()
                StorageRealm.SIGNED_OUT -> flowOf(emptyList())
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allDebts: StateFlow<List<DebtEntity>> = _storageRealm
        .flatMapLatest { realm ->
            when (realm) {
                StorageRealm.GUEST -> guestDatabase.appDao().getAllDebts()
                StorageRealm.CLOUD_MEMORY -> cloudSessionDatabase.appDao().getAllDebts()
                StorageRealm.SIGNED_OUT -> flowOf(emptyList())
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Live financial calculations: Balance = Total Income - Total Expenses - Savings Wallet
    val financialSummary: StateFlow<FinancialSummary> = combine(
        allTransactions,
        allDebts,
        settings
    ) { transactions, debts, userSettings ->
        val (cycleStartMillis, cycleEndMillis) = computeSalaryCycleBoundsMillis(
            referenceMillis = System.currentTimeMillis(),
            paydayOfMonth = userSettings.salaryPayday
        )

        var totalInc = 0.0
        var totalExp = 0.0
        var monthInc = 0.0
        var monthExp = 0.0

        for (t in transactions) {
            val isCurrentCycle = t.dateMillis in cycleStartMillis until cycleEndMillis

            if (t.type == TransactionType.INCOME) {
                totalInc += t.amount
                if (isCurrentCycle) monthInc += t.amount
            } else {
                totalExp += t.amount
                if (isCurrentCycle) monthExp += t.amount
            }
        }

        var owedByMe = 0.0
        var owedToMe = 0.0
        for (d in debts) {
            if (!d.isPaid) {
                val rem = if (d.remainingAmount > 0) d.remainingAmount else d.amount
                if (d.type == DebtType.OWED_BY_ME) owedByMe += rem
                else owedToMe += rem
            }
        }

        val savings = userSettings.savingsWalletBalance
        val externalSavings = userSettings.savingsExternalBalance.coerceAtLeast(0.0)
        val grossBalance = totalInc - totalExp
        // Dashboard Balance reflects available spendable funds after wallet-funded Savings;
        // outside-wallet deposits offset savings without reducing Wallet balance or adding Income.
        val availableBalance = grossBalance - savings + externalSavings

        FinancialSummary(
            totalBalance = availableBalance,
            grossBalance = grossBalance,
            savingsBalance = savings,
            monthlyIncome = monthInc,
            monthlyExpenses = monthExp,
            pendingDebtsOwedByMe = owedByMe,
            pendingDebtsOwedToMe = owedToMe
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, FinancialSummary())

    internal val initialStartupRealm: StorageRealm = _storageRealm.value
    internal val initialStartupCloudUid: String = if (initialStartupRealm == StorageRealm.CLOUD_MEMORY) {
        SessionMetaStore.getLastCloudUid(application)
    } else {
        ""
    }
    internal val hasStartupCloudBiometricGate: Boolean =
        initialStartupRealm != StorageRealm.CLOUD_MEMORY ||
            SessionMetaStore.hasCloudBiometricGate(application, initialStartupCloudUid)

    @Volatile
    internal var userInteractedWithLockThisLaunch: Boolean = false

    // App lock state (resolved synchronously on Frame 0 for BOTH Guest and Cloud sessions)
    internal val _isAppLocked = MutableStateFlow(
        when (initialStartupRealm) {
            StorageRealm.GUEST -> settings.value.biometricEnabled
            StorageRealm.CLOUD_MEMORY -> SessionMetaStore.isCloudBiometricGateEnabled(application, initialStartupCloudUid)
            StorageRealm.SIGNED_OUT -> false
        }
    )
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    internal val _isAwaitingUnknownCloudLockGate = MutableStateFlow(
        initialStartupRealm == StorageRealm.CLOUD_MEMORY && !hasStartupCloudBiometricGate
    )
    val isAwaitingUnknownCloudLockGate: StateFlow<Boolean> = _isAwaitingUnknownCloudLockGate.asStateFlow()

    // Session-scoped expand & reveal states for Keys and CCPs:
    // Preserved across screen switches inside the app, and auto-collapsed when exiting the app.
    internal val _expandedKeyIds = MutableStateFlow<Set<String>>(emptySet())
    val expandedKeyIds: StateFlow<Set<String>> = _expandedKeyIds.asStateFlow()

    internal val _revealedKeyIds = MutableStateFlow<Set<String>>(emptySet())
    val revealedKeyIds: StateFlow<Set<String>> = _revealedKeyIds.asStateFlow()

    internal val _expandedCcpIds = MutableStateFlow<Set<String>>(emptySet())
    val expandedCcpIds: StateFlow<Set<String>> = _expandedCcpIds.asStateFlow()

    internal val _hiddenCcpIds = MutableStateFlow(
        if (initialStartupRealm != StorageRealm.SIGNED_OUT) {
            VaultDisplayStateStore.getHiddenCcpIds(application, activeVaultSessionKey.value)
        } else {
            emptySet()
        }
    )
    val hiddenCcpIds: StateFlow<Set<String>> = _hiddenCcpIds.asStateFlow()

    // In-App GitHub Update state
    internal val _updateUiState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val updateUiState: StateFlow<AppUpdateUiState> = _updateUiState.asStateFlow()

    internal val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    internal var downloadJob: Job? = null

    // Pending BaridiMob / ALG Poste SMS transaction suggestions
    val pendingSmsSuggestions: StateFlow<List<SmsSuggestionEntry>> = settings
        .map { AlgPosteSmsCodec.parseSuggestions(it.pendingSmsSuggestionsJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Caught hidden bank fees / tax discrepancies from ALG Poste SMS balance diffs
    val detectedSmsTaxes: StateFlow<List<SmsTaxAnomalyEntry>> = settings
        .map { AlgPosteSmsCodec.parseTaxAnomalies(it.detectedSmsTaxesJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Caught Failed / Ghost Transactions ("التعاملات الفاشلة") reversed silently or via cancellation SMS
    val detectedFailedSmsTransactions: StateFlow<List<SmsFailedTransactionEntry>> = settings
        .map { AlgPosteSmsCodec.parseFailedTransactions(it.detectedFailedSmsTransactionsJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Room ledger TransactionEntity IDs that contradict a detected Failed Transaction (if already logged prior to reversal)
    val conflictingLedgerTransactionIdsByFailedId: StateFlow<Map<String, List<Long>>> = combine(
        detectedFailedSmsTransactions,
        allTransactions
    ) { failedList, transactions ->
        buildMap {
            for (entry in failedList) {
                val matchedIds = findMatchingConflictingTransactions(entry, transactions).map { it.id }
                if (matchedIds.isNotEmpty()) {
                    put(entry.id, matchedIds)
                }
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Extracted balance history timeline from ALG Poste / BaridiMob SMS messages
    val smsBalanceHistory: StateFlow<List<SmsBalanceSnapshot>> = settings
        .map { AlgPosteSmsCodec.parseBalanceHistory(it.smsBalanceHistoryJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Permanent non-deletable archive of every ALG Poste SMS (survives phone SMS deletion)
    val archivedAlgPosteSms: StateFlow<List<ArchivedAlgPosteSmsEntity>> = _storageRealm
        .flatMapLatest { realm ->
            when (realm) {
                StorageRealm.GUEST -> guestDatabase.appDao().getAllArchivedAlgPosteSms()
                StorageRealm.CLOUD_MEMORY -> cloudSessionDatabase.appDao().getAllArchivedAlgPosteSms()
                StorageRealm.SIGNED_OUT -> flowOf(emptyList())
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Live algorithm study metrics computed from the permanent archive & caught taxes
    val archiveStudyReport: StateFlow<ArchivedSmsStudyReport> = combine(
        archivedAlgPosteSms,
        detectedSmsTaxes
    ) { archived, taxes ->
        AlgPosteSmsAnalyzer.buildStudyReport(archived, taxes)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ArchivedSmsStudyReport())

    // Binance Card Crypto Portfolio & Live Hourly Market Prices
    val binanceHoldings: StateFlow<List<CryptoHoldingEntry>> = settings
        .map { BinanceCryptoCodec.parseHoldings(it.binanceHoldingsJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val binancePrices: StateFlow<Map<String, CryptoMarketPriceEntry>> = settings
        .map { BinanceCryptoCodec.parsePrices(it.binancePricesJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    internal val _isRefreshingCryptoPrices = MutableStateFlow(false)
    val isRefreshingCryptoPrices: StateFlow<Boolean> = _isRefreshingCryptoPrices.asStateFlow()

    internal val _cryptoPriceError = MutableStateFlow<String?>(null)
    val cryptoPriceError: StateFlow<String?> = _cryptoPriceError.asStateFlow()

    // Square Market (Gold All Karats in DZD & USD + Hard Currencies Bank vs Parallel)
    val squareSnapshot: StateFlow<SquareMarketSnapshot?> = settings
        .map { SquareMarketCodec.parseSnapshot(it.squareMarketSnapshotJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Savings Wallet Movement History
    val savingsHistory: StateFlow<List<SavingsMovementEntry>> = settings
        .map { SavingsHistoryCodec.parse(it.savingsHistoryJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Stored Physical Gold Assets (paired with live Square rates)
    val goldHoldings: StateFlow<List<GoldAssetHolding>> = settings
        .map { GoldAssetCodec.parseHoldings(it.goldAssetHoldingsJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    internal val _isRefreshingSquareMarket = MutableStateFlow(false)
    val isRefreshingSquareMarket: StateFlow<Boolean> = _isRefreshingSquareMarket.asStateFlow()

    internal val _squareMarketError = MutableStateFlow<String?>(null)
    val squareMarketError: StateFlow<String?> = _squareMarketError.asStateFlow()

    // Notification events for UI banners
    internal val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    // Firebase Auth & Cloud-Only vs Guest-Only Session Metadata
    internal val _googleAuthState = MutableStateFlow<GoogleAuthUiState>(GoogleAuthUiState.SignedOut)
    val googleAuthState: StateFlow<GoogleAuthUiState> = _googleAuthState.asStateFlow()

    internal val _developerConsoleState = MutableStateFlow(DeveloperConsoleUiState())
    val developerConsoleState: StateFlow<DeveloperConsoleUiState> = _developerConsoleState.asStateFlow()
    internal var lastVerifiedTelemetryUid: String? = null

    val googleDriveConfig: StateFlow<GoogleDriveAutoBackupConfig> = GoogleDriveBackupPrefs.observe(application)

    internal val _savedQuickAccountActive = MutableStateFlow(
        SessionMetaStore.getQuickAccountActive(application)
    )
    internal val _savedQuickAccountName = MutableStateFlow(
        SessionMetaStore.getQuickAccountName(application)
    )
    internal val _savedQuickAccountEmail = MutableStateFlow(
        SessionMetaStore.getQuickAccountEmail(application)
    )
    internal val _savedQuickAccountIsCloud = MutableStateFlow(
        SessionMetaStore.getQuickAccountIsCloud(application)
    )
    internal val _savedQuickAccountUid = MutableStateFlow(
        SessionMetaStore.getQuickAccountUid(application)
    )

    val savedAuthAccount: StateFlow<SavedAuthAccount?> = combine(
        googleAuthState,
        settings,
        _savedQuickAccountActive,
        _savedQuickAccountName,
        _savedQuickAccountEmail,
        _savedQuickAccountIsCloud
    ) { values ->
        val googleState = values[0] as GoogleAuthUiState
        val userSettings = values[1] as UserSettings
        val quickActive = values[2] as Boolean
        val quickName = values[3] as String
        val quickEmail = values[4] as String
        val quickIsCloud = values[5] as Boolean
        when (googleState) {
            is GoogleAuthUiState.SignedIn -> {
                val fullLocalName = listOf(userSettings.firstName, userSettings.lastName)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { userSettings.localUsername }
                SavedAuthAccount(
                    displayName = googleState.displayName.ifBlank { fullLocalName },
                    email = googleState.email,
                    photoUrl = googleState.photoUrl,
                    isCloudLinked = true
                )
            }
            else -> {
                if (!quickActive) {
                    null
                } else {
                    val settingsName = listOf(userSettings.firstName, userSettings.lastName)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { userSettings.localUsername }
                    val resolvedName = quickName.ifBlank { settingsName }
                        .ifBlank { quickEmail.substringBefore('@') }
                    if (resolvedName.isBlank()) {
                        null
                    } else {
                        SavedAuthAccount(
                            displayName = resolvedName,
                            email = quickEmail,
                            photoUrl = null,
                            isCloudLinked = quickIsCloud
                        )
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)


    internal val _authTransitionState = MutableStateFlow<AuthTransitionState>(AuthTransitionState.None)
    val authTransitionState: StateFlow<AuthTransitionState> = _authTransitionState.asStateFlow()
    internal var authTransitionJob: Job? = null

    internal val _isSigningOutWithCloudSync = MutableStateFlow(false)
    val isSigningOutWithCloudSync: StateFlow<Boolean> = _isSigningOutWithCloudSync.asStateFlow()


    internal val _cloudSyncState = MutableStateFlow<CloudSyncUiState>(CloudSyncUiState.Idle)
    val cloudSyncState: StateFlow<CloudSyncUiState> = _cloudSyncState.asStateFlow()

    // Shown ONLY once during explicit sign-in / sign-up, never on normal cold app opens
    internal val _isRestoringCloudSession = MutableStateFlow(false)
    val isRestoringCloudSession: StateFlow<Boolean> = _isRestoringCloudSession.asStateFlow()

    // Quiet background pull flag for cold launches in an existing Cloud session (prevents onboarding dialog flash)
    internal val _isInitialCloudLaunchSyncPending = MutableStateFlow(
        _storageRealm.value == StorageRealm.CLOUD_MEMORY
    )
    val isInitialCloudLaunchSyncPending: StateFlow<Boolean> = _isInitialCloudLaunchSyncPending.asStateFlow()

    internal val _hasCloudSessionSnapshotSynced = MutableStateFlow(false)
    internal val _isHomeRetrySyncing = MutableStateFlow(false)


    internal val _isOnline = MutableStateFlow(checkNetworkConnected(application))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    internal var connectivityManagerRef: ConnectivityManager? = null
    internal var networkCallbackRef: ConnectivityManager.NetworkCallback? = null

    internal val homeSyncUiFlags: StateFlow<HomeSyncUiFlags> = combine(
        _storageRealm,
        _isInitialCloudLaunchSyncPending,
        _isRestoringCloudSession,
        _isHomeRetrySyncing,
        _cloudSyncState,
        _hasCloudSessionSnapshotSynced
    ) { values ->
        resolveHomeSyncUiFlags(
            realm = values[0] as StorageRealm,
            initialPending = values[1] as Boolean,
            restoring = values[2] as Boolean,
            retrySyncing = values[3] as Boolean,
            cloudState = values[4] as CloudSyncUiState,
            snapshotSynced = values[5] as Boolean
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        resolveHomeSyncUiFlags(
            realm = _storageRealm.value,
            initialPending = _storageRealm.value == StorageRealm.CLOUD_MEMORY,
            restoring = false,
            retrySyncing = false,
            cloudState = _cloudSyncState.value,
            snapshotSynced = false
        )
    )

    val isSyncing: StateFlow<Boolean> = homeSyncUiFlags
        .map { it.isSyncing }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            _storageRealm.value == StorageRealm.CLOUD_MEMORY
        )

    val isSynced: StateFlow<Boolean> = homeSyncUiFlags
        .map { it.isSynced }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            _storageRealm.value == StorageRealm.GUEST
        )

    val syncState: StateFlow<SyncState> = homeSyncUiFlags
        .map { it.syncState }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            if (_storageRealm.value == StorageRealm.CLOUD_MEMORY) SyncState.SYNCING else SyncState.SYNCED
        )

    internal val _lastCloudSyncMillis = MutableStateFlow(
        SessionMetaStore.getLastCloudSyncMillis(application)
    )
    val lastCloudSyncMillis: StateFlow<Long> = _lastCloudSyncMillis.asStateFlow()

    internal val cloudSessionMutex = Mutex()
    internal val cloudSyncPushMutex = Mutex()
    internal val salarySchedulerMutex = Mutex()
    internal val cloudSyncTriggerFlow = MutableSharedFlow<Unit>(
        replay = 0,
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    @Volatile
    internal var activeCloudTransitionJob: Job? = null
    internal var cloudAutoSyncJob: Job? = null
    @Volatile
    internal var activeAutoSyncUid: String? = null
    @Volatile
    internal var silentGoogleSignInAttempted = false
    @Volatile
    internal var isApplyingCloudPull: Boolean = false
    @Volatile
    internal var hasLocalCloudSettingEdits: Boolean = false
    @Volatile
    internal var hasLocalCloudAppearanceEdits: Boolean = false
    @Volatile
    internal var lastPendingCacheSaveAtMillis: Long = 0L
    @Volatile
    internal var initialCloudHandshakeDoneForUid: String? = null
    @Volatile
    internal var needsInitialCloudPullBeforePushForUid: String? = null
    @Volatile
    internal var lastSyncedSettingsHash: Long = 0L
    @Volatile
    internal var lastSyncedAppearanceHash: Long = 0L
    @Volatile
    internal var lastSyncedTxHash: Long = 0L
    @Volatile
    internal var lastSyncedDebtHash: Long = 0L
    @Volatile
    internal var lastSyncedArchivedSmsHash: Long = 0L
    @Volatile
    internal var lastSyncedAvatarBase64: String = ""
    @Volatile
    internal var hasPendingRoomSyncWork: Boolean = false
    @Volatile
    internal var secretsDecryptionBlockedUid: String? = null
    internal val localCloudMutationVersion = java.util.concurrent.atomic.AtomicLong(0L)
    internal val avatarCacheLock = Any()
    internal var cachedAvatarPath: String = ""
    internal var cachedAvatarLastModifiedMs: Long = -1L
    internal var cachedAvatarFileSize: Long = -1L
    internal var cachedAvatarBase64: String = ""
    internal val pendingDirtyFieldsLock = Any()
    internal val pendingDirtySettingFields = HashSet<String>()
    internal val pendingDeletedVaultKeyIds = HashSet<String>()
    internal val pendingDeletedCcpIds = HashSet<String>()
    internal val lastGoogleCredentialPhotoUrlByUid = java.util.concurrent.ConcurrentHashMap<String, String>()

    internal val firebaseAuth: FirebaseAuth? by lazy {
        runCatching {
            val appCtx = getApplication<Application>()
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            Firebase.auth
        }.getOrNull()
    }

    internal val cloudRepository: VaultixCloudRepository? by lazy {
        val auth = firebaseAuth ?: return@lazy null
        runCatching {
            VaultixCloudRepository(
                db = VaultixCloudRepository.resolveFirestore(getApplication()),
                auth = auth
            )
        }.getOrNull()
    }

    internal val developerTelemetryRepository: DeveloperTelemetryRepository? by lazy {
        val auth = firebaseAuth ?: return@lazy null
        runCatching {
            DeveloperTelemetryRepository(
                db = VaultixCloudRepository.resolveFirestore(getApplication()),
                auth = auth
            )
        }.getOrNull()
    }

    internal val firebaseAuthStateListener = FirebaseAuth.AuthStateListener { auth ->
        updateGoogleAuthFromFirebaseUser(auth.currentUser)
    }

    init {
        setupCloudMemoryUpdateHook()
        startStartupBootstrap()
        startBackgroundMaintenanceAndMarketsLoops()
    }

    // App Lock & Auto-Lock Lifecycle Security
    internal var backgroundedAtMillis: Long = 0L
    @Volatile
    internal var suppressNextAutoLockOnce: Boolean = false


    internal var lastUpdateCheckElapsedMillis: Long = 0L
    internal var dismissedUpdateVersionTag: String? = null
    internal var activeDownloadTag: String? = null


    override fun onCleared() {
        runCatching { flushPendingSettingsSync() }
        stopCloudProfileListener()
        runCatching {
            val cb = networkCallbackRef
            if (cb != null) {
                connectivityManagerRef?.unregisterNetworkCallback(cb)
            }
            networkCallbackRef = null
            connectivityManagerRef = null
        }
        runCatching {
            firebaseAuth?.removeAuthStateListener(firebaseAuthStateListener)
        }
        super.onCleared()
    }
}
