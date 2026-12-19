package ly.anoma.hex.speech

import android.content.Context
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Labs › Hebrew dictation › Fast model: ivrit.ai's Zipformer2 66M (int8, about 72 MB) through sherpa-onnx. It writes
 * Hebrew without punctuation and handles English words and digits poorly, which is why it is a choice and not the
 * default. The four files download together; [ModelStore] pins each one. */
internal object Zipformer {
    private val stores get() = listOf(ModelStore.zipformerEncoder, ModelStore.zipformerDecoder, ModelStore.zipformerJoiner, ModelStore.zipformerTokens)
    val megabytes get() = ((stores.sumOf { it.bytes } + 500_000) / 1_000_000).toInt()

    /** The set's state as one: Ready once every file is, Loading with the share of bytes in, a retry or a wait for Wi-Fi
     * if any file has one. */
    val state: Flow<ModelStore.State> get() = combine(stores.map { it.state }) { all -> combined(all.toList(), stores.map { it.bytes }) }

    fun download(context: Context) = stores.forEach { it.download(context) }
    fun useMobileData(context: Context) = stores.forEach { it.useMobileData(context) }
    fun delete(context: Context) = stores.forEach { it.delete(context) }
    fun refresh(context: Context) = stores.forEach { it.refresh(context) }
    fun installed(context: Context) = stores.all { it.installed(context) != null }

    internal fun combined(states: List<ModelStore.State>, sizes: List<Long>): ModelStore.State {
        states.filterIsInstance<ModelStore.State.Retry>().firstOrNull()?.let { return it }
        if (states.all { it == ModelStore.State.Ready }) return ModelStore.State.Ready
        if (states.any { it == ModelStore.State.WaitingForWifi }) return ModelStore.State.WaitingForWifi
        if (states.none { it is ModelStore.State.Loading || it == ModelStore.State.Ready }) return ModelStore.State.Available
        val done = states.indices.sumOf { i ->
            when (val state = states[i]) {
                ModelStore.State.Ready -> sizes[i]
                is ModelStore.State.Loading -> sizes[i] * state.percent / 100
                else -> 0L
            }
        }
        return ModelStore.State.Loading((done * 100 / sizes.sum()).toInt().coerceIn(0, 99))
    }

    private var recognizer: OnlineRecognizer? = null
    private var threads = 0

    /** Opens the model (once; the files are hashed once per process), or returns false when a file is missing or fails
     * its SHA-256, or the library fails to load. The caller then uses the Whisper model. */
    @Synchronized fun load(context: Context, threadCount: Int): Boolean {
        if (recognizer != null && threads == threadCount) return true
        free()
        val files = stores.map { it.verified(context) ?: return false }
        return try {
            recognizer = OnlineRecognizer(null, OnlineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                modelConfig = OnlineModelConfig(
                    transducer = OnlineTransducerModelConfig(files[0].absolutePath, files[1].absolutePath, files[2].absolutePath),
                    tokens = files[3].absolutePath, numThreads = threadCount.coerceAtLeast(1), modelType = "zipformer2"),
                enableEndpoint = false, decodingMethod = "greedy_search"))
            threads = threadCount
            true
        } catch (_: Throwable) { // a missing or unloadable library (UnsatisfiedLinkError) or model (RuntimeException)
            free()
            false
        }
    }

    /** The whole dictation as one stream: the audio, then a second of silence so the last chunk (1.28 s) is decoded. Null
     * when it is not loaded or failed. */
    @Synchronized fun decode(pcm: ShortArray, count: Int): String? {
        val engine = recognizer ?: return null
        return try {
            val samples = FloatArray(count + TAIL) { if (it < count) pcm[it] / 32768f else 0f }
            val stream = engine.createStream()
            try {
                stream.acceptWaveform(samples, 16000)
                stream.inputFinished()
                while (engine.isReady(stream)) engine.decode(stream)
                engine.getResult(stream).text.trim()
            } finally { stream.release() }
        } catch (_: Throwable) { free(); null }
    }

    @Synchronized fun free() { recognizer?.release(); recognizer = null }
    private const val TAIL = 16000
}
