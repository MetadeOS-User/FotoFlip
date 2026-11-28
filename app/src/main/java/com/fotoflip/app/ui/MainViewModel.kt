package com.fotoflip.app.ui

import android.app.Application
import android.content.IntentSender
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fotoflip.app.data.AppSettings
import com.fotoflip.app.data.Decision
import com.fotoflip.app.data.DecisionEntry
import com.fotoflip.app.data.DecisionStore
import com.fotoflip.app.data.GalleryAccess
import com.fotoflip.app.data.GalleryPermissions
import com.fotoflip.app.data.MediaRepository
import com.fotoflip.app.data.Photo
import com.fotoflip.app.data.SettingsRepository
import com.fotoflip.app.data.ThemeMode
import com.fotoflip.app.data.TrashedPhoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Tudo o que as telas precisam desenhar. */
data class UiState(
    val loading: Boolean = true,
    /** Próximas fotos a analisar; a primeira é a que aparece no topo da pilha. */
    val deck: List<Photo> = emptyList(),
    val remaining: Int = 0,
    /** Quantidade de fotos visíveis na galeria (fora da lixeira). */
    val totalVisible: Int = 0,
    val kept: Int = 0,
    /** Descartadas = na fila de descarte + já enviadas para a lixeira. */
    val discarded: Int = 0,
    /** Fila de descarte: deslizadas para a esquerda, ainda na galeria. */
    val pending: List<Photo> = emptyList(),
    /** Fotos que estão na lixeira do Android. */
    val trashed: List<TrashedPhoto> = emptyList(),
    val canUndo: Boolean = false,
) {
    val reviewed: Int get() = kept + discarded

    val progress: Float
        get() {
            val total = reviewed + remaining
            return if (total == 0) 0f else reviewed.toFloat() / total
        }
}

/** Eventos de uso único para a interface. */
sealed interface UiEvent {
    /** Abrir a janela de autorização do sistema (lixeira/restauração). */
    data class LaunchRequest(val sender: IntentSender) : UiEvent

    data class Message(val text: String) : UiEvent
}

private enum class TrashAction { TRASH, RESTORE }

private data class PendingRequest(val action: TrashAction, val ids: List<Long>)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app: Application = application
    private val media = MediaRepository(application)
    private val store = DecisionStore(application)
    private val settingsRepo = SettingsRepository(application)

    val settings: StateFlow<AppSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private val _access = MutableStateFlow(GalleryPermissions.currentAccess(application))
    val access: StateFlow<GalleryAccess> = _access.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = _events.receiveAsFlow()

    // Estado interno (sempre acessado na thread principal).
    private var allPhotos: List<Photo> = emptyList() // mais recentes primeiro
    private var photoIndex: Map<Long, Photo> = emptyMap()
    private var trashed: List<TrashedPhoto> = emptyList()
    private val decisions = HashMap<Long, DecisionEntry>()
    private val decisionsLoaded = CompletableDeferred<Unit>()
    private var snapshotLoaded = false
    private var refreshJob: Job? = null
    private var pendingRequest: PendingRequest? = null

    init {
        viewModelScope.launch {
            decisions.putAll(store.loadAll())
            decisionsLoaded.complete(Unit)
            publish()
        }
        viewModelScope.launch {
            // Se o usuário trocar a ordem das fotos, a pilha é recalculada.
            settings.map { it.newestFirst }.distinctUntilChanged().collect { publish() }
        }
    }

    // ---------------------------------------------------------------- acesso e leitura

    /** Relê a permissão atual e, se houver acesso, recarrega a galeria. */
    fun checkAccess() {
        val current = GalleryPermissions.currentAccess(app)
        _access.value = current
        if (current != GalleryAccess.NONE) refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            decisionsLoaded.await()
            val snapshot = try {
                media.loadSnapshot()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (snapshot != null) {
                allPhotos = snapshot.photos
                photoIndex = snapshot.photos.associateBy { it.id }
                trashed = snapshot.trashed
                reconcile()
            }
            snapshotLoaded = true
            publish()
        }
    }

    /**
     * Corrige decisões que ficaram para trás. Exemplo: o app foi encerrado pelo sistema enquanto a
     * janela de autorização estava aberta. Se uma foto da fila já está na lixeira do Android,
     * ela passa para o estado "na lixeira".
     */
    private fun reconcile() {
        val trashedIds = HashSet<Long>()
        trashed.forEach { trashedIds.add(it.photo.id) }
        val nowTrashed = ArrayList<Long>()
        for ((id, entry) in decisions) {
            if (entry.state == Decision.PENDING && trashedIds.contains(id)) nowTrashed.add(id)
        }
        if (nowTrashed.isNotEmpty()) {
            applyState(nowTrashed, Decision.TRASHED, System.currentTimeMillis())
        }
    }

    // ---------------------------------------------------------------- decisões

    /** Deslizar: direita = manter, esquerda = colocar na fila de descarte. */
    fun decide(photo: Photo, keep: Boolean) {
        val state = if (keep) Decision.KEPT else Decision.PENDING
        val now = System.currentTimeMillis()
        decisions[photo.id] = DecisionEntry(state, now)
        publish()
        viewModelScope.launch { store.putAll(listOf(photo.id), state, now) }
    }

    /** Desfaz a decisão mais recente (mantida ou na fila). Fotos já na lixeira se restauram por lá. */
    fun undoLast() {
        val id = undoTarget() ?: return
        decisions.remove(id)
        publish()
        viewModelScope.launch { store.removeAll(listOf(id)) }
    }

    private fun undoTarget(): Long? {
        var bestId: Long? = null
        var bestAt = Long.MIN_VALUE
        for ((id, entry) in decisions) {
            if (entry.state == Decision.TRASHED || !photoIndex.containsKey(id)) continue
            if (entry.decidedAt >= bestAt) {
                bestAt = entry.decidedAt
                bestId = id
            }
        }
        return bestId
    }

    /** Tira fotos da fila de descarte e as devolve para a pilha de análise. */
    fun returnToDeck(ids: Collection<Long>) {
        val toRemove = ids.filter { decisions[it]?.state == Decision.PENDING }
        if (toRemove.isEmpty()) return
        toRemove.forEach { decisions.remove(it) }
        publish()
        viewModelScope.launch { store.removeAll(toRemove) }
    }

    private fun applyState(ids: List<Long>, state: Decision, now: Long) {
        ids.forEach { decisions[it] = DecisionEntry(state, now) }
        publish()
        viewModelScope.launch { store.putAll(ids, state, now) }
    }

    // ---------------------------------------------------------------- lixeira do Android

    /** Envia a fila de descarte para a lixeira com UMA autorização do sistema (em lote). */
    fun sendQueueToTrash() {
        val ids = _ui.value.pending.map { it.id }.take(MAX_BATCH)
        if (ids.isEmpty()) return
        startRequest(TrashAction.TRASH, ids)
    }

    /** Tira fotos da lixeira do Android (o sistema pede autorização). */
    fun restoreFromTrash(ids: Collection<Long>) {
        val list = ids.toList().take(MAX_BATCH)
        if (list.isEmpty()) return
        startRequest(TrashAction.RESTORE, list)
    }

    private fun startRequest(action: TrashAction, ids: List<Long>) {
        val sender = try {
            media.createTrashRequest(ids, trash = action == TrashAction.TRASH)
        } catch (e: Exception) {
            sendMessage("Não foi possível abrir o pedido de autorização do Android.")
            return
        }
        pendingRequest = PendingRequest(action, ids)
        _events.trySend(UiEvent.LaunchRequest(sender))
    }

    /** Chamado quando a janela de autorização do sistema é fechada. */
    fun onRequestResult(approved: Boolean) {
        val request = pendingRequest ?: return
        pendingRequest = null
        if (!approved) {
            sendMessage("Nada foi alterado. Suas fotos continuam como estavam.")
            return
        }
        val now = System.currentTimeMillis()
        when (request.action) {
            TrashAction.TRASH -> {
                applyState(request.ids, Decision.TRASHED, now)
                val left = _ui.value.pending.size
                val extra = if (left > 0) " Ainda restam ${photosText(left)} na fila." else ""
                sendMessage("${photosText(request.ids.size)} na lixeira do Android.$extra")
            }
            TrashAction.RESTORE -> {
                applyState(request.ids, Decision.KEPT, now)
                sendMessage("${photosText(request.ids.size)} restaurada(s) e marcada(s) como mantida(s).")
            }
        }
        refresh()
    }

    // ---------------------------------------------------------------- configurações

    fun setNewestFirst(value: Boolean) {
        viewModelScope.launch { settingsRepo.setNewestFirst(value) }
    }

    fun setHaptics(value: Boolean) {
        viewModelScope.launch { settingsRepo.setHaptics(value) }
    }

    fun setTheme(value: ThemeMode) {
        viewModelScope.launch { settingsRepo.setTheme(value) }
    }

    /** Apaga só o histórico de decisões do app. Nenhuma foto é alterada. */
    fun resetProgress() {
        decisions.clear()
        publish()
        viewModelScope.launch { store.clear() }
        sendMessage("Progresso reiniciado. Nenhuma foto foi alterada.")
    }

    // ---------------------------------------------------------------- estado da interface

    private fun publish() {
        val ordered: List<Photo> = if (settings.value.newestFirst) allPhotos else allPhotos.asReversed()

        val deck = ArrayList<Photo>(DECK_SIZE)
        var remaining = 0
        for (photo in ordered) {
            if (decisions.containsKey(photo.id)) continue
            remaining++
            if (deck.size < DECK_SIZE) deck.add(photo)
        }

        var kept = 0
        var discarded = 0
        var canUndo = false
        val queued = ArrayList<Pair<Photo, Long>>()
        for ((id, entry) in decisions) {
            when (entry.state) {
                Decision.KEPT -> kept++
                Decision.PENDING -> {
                    discarded++
                    val photo = photoIndex[id]
                    if (photo != null) queued.add(photo to entry.decidedAt)
                }
                Decision.TRASHED -> discarded++
            }
            if (entry.state != Decision.TRASHED && photoIndex.containsKey(id)) canUndo = true
        }
        queued.sortByDescending { it.second }

        _ui.value = UiState(
            loading = !snapshotLoaded,
            deck = deck,
            remaining = remaining,
            totalVisible = allPhotos.size,
            kept = kept,
            discarded = discarded,
            pending = queued.map { it.first },
            trashed = trashed,
            canUndo = canUndo,
        )
    }

    private fun sendMessage(text: String) {
        _events.trySend(UiEvent.Message(text))
    }

    private fun photosText(count: Int): String = if (count == 1) "1 foto" else "$count fotos"

    private companion object {
        /** Quantidade de cartas desenhadas na pilha. */
        const val DECK_SIZE = 3

        /**
         * Máximo de fotos por pedido de autorização. Pedidos gigantes podem estourar o limite de
         * dados entre processos do Android; acima disso o app pede em mais de uma rodada.
         */
        const val MAX_BATCH = 500
    }
}
