package pl.friday.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.biometric.BiometricManager
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricPrompt
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executor
import java.util.concurrent.Executors

class MainActivity : FragmentActivity(), TextToSpeech.OnInitListener {
    private val bg = Color.rgb(5, 10, 20)
    private val panel = Color.rgb(13, 25, 42)
    private val cyan = Color.rgb(58, 220, 255)
    private val pale = Color.rgb(230, 245, 255)
    private val muted = Color.rgb(130, 160, 188)
    private val green = Color.rgb(76, 230, 165)

    // Wpisz IPv4 komputera z ipconfig.
    private val pcIp = "192.168.1.100"
    private val bridgePort = 8765

    private lateinit var tts: TextToSpeech
    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var input: EditText
    private lateinit var listenButton: Button
    private lateinit var voiceButton: Button
    private lateinit var content: LinearLayout
    private lateinit var chatTab: Button
    private lateinit var bioTab: Button
    private lateinit var jarvisTab: Button
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var mutedVoice = false
    private var waitingForQuestion = false
    private var biometricUnlocked = false
    private var currentTab = "FRIDAY"
    private val executor = Executors.newSingleThreadExecutor()
    private val uiExecutor: Executor = Executor { command -> runOnUiThread(command) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        tts = TextToSpeech(this, this)
        requestAudioPermission()
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(18, 22, 18, 16)
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply {
            text = "F R I D A Y"; textSize = 25f; setTextColor(cyan); typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, -2, 1f))
        status = TextView(this).apply { text = "● GOTOWA"; textSize = 11f; setTextColor(green) }
        header.addView(status)
        root.addView(header)
        root.addView(TextView(this).apply {
            text = "PERSONAL AI  /  JARVIS SYSTEM"; textSize = 10f; setTextColor(muted); setPadding(0, 4, 0, 14)
        })

        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        chatTab = makeButton("FRIDAY AI") { openTab("FRIDAY") }
        bioTab = makeButton("BIOMETRIA") { openTab("BIOMETRIA") }
        jarvisTab = makeButton("JARVIS") { openTab("JARVIS") }
        tabs.addView(chatTab, LinearLayout.LayoutParams(0, 48, 1f).apply { rightMargin = 5 })
        tabs.addView(bioTab, LinearLayout.LayoutParams(0, 48, 1f).apply { rightMargin = 5 })
        tabs.addView(jarvisTab, LinearLayout.LayoutParams(0, 48, 1f))
        root.addView(tabs)

        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(14, 14, 14, 14); setBackgroundColor(panel) }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 12; bottomMargin = 10 })
        setContentView(root)
        renderTab("FRIDAY")
    }

    private fun makeButton(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label; textSize = 10f; isAllCaps = false
        setTextColor(Color.rgb(3, 15, 25)); setBackgroundColor(cyan); typeface = Typeface.DEFAULT_BOLD
        setOnClickListener { action() }
    }

    private fun label(text: String, size: Float = 14f, color: Int = pale) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(color)
    }

    private fun openTab(tab: String) {
        if (tab == "FRIDAY" || tab == "JARVIS") {
            authenticateFingerprint("Dostęp do $tab") { biometricUnlocked = true; renderTab(tab) }
        } else renderTab(tab)
    }

    private fun renderTab(tab: String) {
        currentTab = tab
        content.removeAllViews()
        chatTab.alpha = if (tab == "FRIDAY") 1f else .62f
        bioTab.alpha = if (tab == "BIOMETRIA") 1f else .62f
        jarvisTab.alpha = if (tab == "JARVIS") 1f else .62f
        when (tab) {
            "BIOMETRIA" -> {
                content.addView(label("FRIDAY SECURITY", 19f, cyan))
                content.addView(label("Dostęp do FRIDAY AI i panelu JARVIS wymaga silnej biometrii. PIN, wzór i hasło nie są używane jako zamiennik.", 13f))
                content.addView(makeButton("SPRAWDŹ ODCISK PALCA") {
                    authenticateFingerprint("Weryfikacja użytkownika") {
                        biometricUnlocked = true
                        Toast.makeText(this, "Tożsamość potwierdzona", Toast.LENGTH_SHORT).show()
                    }
                }, LinearLayout.LayoutParams(-1, 54).apply { topMargin = 20 })
                content.addView(makeButton("ZABLOKUJ SESJĘ FRIDAY") {
                    biometricUnlocked = false
                    Toast.makeText(this, "Sesja zablokowana", Toast.LENGTH_SHORT).show()
                }, LinearLayout.LayoutParams(-1, 54).apply { topMargin = 10 })
                content.addView(label("Weryfikacja używa Android BiometricPrompt z BIOMETRIC_STRONG. Android nie udostępnia aplikacjom niezawodnego przełącznika wyboru wyłącznie czytnika palca; słabsze rozpoznawanie twarzy jest wykluczone.", 11f, muted))
            }
            "JARVIS" -> {
                content.addView(label("JARVIS ACCESS CONTROL", 19f, cyan))
                content.addView(label("Sterowanie blokadą JARVIS na komputerze. Każda komenda jest chroniona biometrią.", 13f))
                content.addView(makeButton("🔒  LOCK JARVIS  /  ZABLOKUJ") { sendJarvisControl("LOCK JARVIS") },
                    LinearLayout.LayoutParams(-1, 62).apply { topMargin = 24 })
                content.addView(makeButton("🔓  UNLOCK JARVIS  /  ODBLOKUJ") { sendJarvisControl("UNLOCK JARVIS") },
                    LinearLayout.LayoutParams(-1, 62).apply { topMargin = 12 })
                content.addView(label("Komendy głosowe: „FRIDAY, zablokuj JARVIS” oraz „FRIDAY, odblokuj JARVIS”.", 12f, muted))
                content.addView(label("Uwaga: animacja maski i faktyczne blokowanie ekranu PC wymagają jeszcze zmian w aplikacji JARVIS na komputerze.", 11f, muted))
            }
            else -> renderChat()
        }
    }

    private fun renderChat() {
        content.addView(label("FRIDAY AI", 19f, cyan))
        content.addView(label("Napisz wiadomość albo użyj przycisku mikrofonu.", 12f, muted))
        val scroll = ScrollView(this)
        transcript = TextView(this).apply { textSize = 14f; setTextColor(pale); setLineSpacing(5f, 1f); setPadding(2, 8, 2, 8) }
        scroll.addView(transcript)
        content.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 8; bottomMargin = 8 })
        input = EditText(this).apply {
            hint = "Napisz wiadomość do FRIDAY…"; setHintTextColor(muted); setTextColor(pale)
            textSize = 15f; minLines = 1; maxLines = 3; setPadding(12, 10, 12, 10)
            setBackgroundColor(Color.rgb(22, 39, 59))
        }
        content.addView(input, LinearLayout.LayoutParams(-1, -2))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(makeButton("WYŚLIJ  ➤") { sendTypedMessage() }, LinearLayout.LayoutParams(0, 54, 1f).apply { rightMargin = 6; topMargin = 8 })
        listenButton = makeButton("🎙  FRIDAY") { toggleListening() }
        row.addView(listenButton, LinearLayout.LayoutParams(0, 54, 1f).apply { leftMargin = 6; topMargin = 8 })
        content.addView(row)
        voiceButton = makeButton(if (mutedVoice) "GŁOS WYŁĄCZONY" else "GŁOS WŁĄCZONY") { toggleVoice() }
        content.addView(voiceButton, LinearLayout.LayoutParams(-1, 44).apply { topMargin = 6 })
        addLine("SYSTEM", "Powiedz „FRIDAY”, poczekaj na „Słucham” i zadaj pytanie.")
    }

    private fun addLine(who: String, text: String) {
        runOnUiThread { if (::transcript.isInitialized && currentTab == "FRIDAY") transcript.append("$who\n$text\n\n") }
    }

    private fun sendTypedMessage() {
        if (!biometricUnlocked) { authenticateFingerprint("Dostęp do FRIDAY AI") { biometricUnlocked = true; sendTypedMessage() }; return }
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        input.setText("")
        sendToJarvis(message)
    }

    private fun sendJarvisControl(command: String) {
        if (!biometricUnlocked) { authenticateFingerprint("Sterowanie JARVIS") { biometricUnlocked = true; sendJarvisControl(command) }; return }
        status.text = "● WYSYŁANIE KOMENDY"
        sendRequest(command)
    }

    private fun sendToJarvis(message: String) {
        addLine("TY", message); status.text = "● JARVIS ANALIZUJE"; sendRequest(message)
    }

    private fun sendRequest(message: String) {
        executor.execute {
            try {
                val escaped = message.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "")
                val conn = (URL("http://$pcIp:$bridgePort/ask").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"; connectTimeout = 5000; readTimeout = 125000; doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                conn.outputStream.use { it.write("{\"text\":\"$escaped\"}".toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val response = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val reply = Regex("\"reply\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"").find(response)?.groupValues?.get(1)
                    ?.replace("\\n", "\n")?.replace("\\\"", "\"")?.replace("\\\\", "\\")
                    ?: if (code in 200..299) "Komenda dotarła do JARVIS." else response
                runOnUiThread {
                    status.text = if (code in 200..299) "● POŁĄCZONO" else "● BŁĄD JARVIS"
                    addLine(if (message == "LOCK JARVIS" || message == "UNLOCK JARVIS") "FRIDAY" else "JARVIS", reply)
                    speak(reply)
                }
                conn.disconnect()
            } catch (_: Exception) {
                runOnUiThread { status.text = "● BRAK POŁĄCZENIA"; addLine("BŁĄD", "Sprawdź IP, uruchomiony JARVIS i zaporę Windows.") }
            }
        }
    }

    private fun requestAudioPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 40)
    }

    private fun toggleListening() {
        if (listening) {
            listening = false; waitingForQuestion = false; recognizer?.cancel()
            listenButton.text = "🎙  FRIDAY"; status.text = "● NASŁUCH WYŁĄCZONY"; return
        }
        if (!biometricUnlocked) { authenticateFingerprint("Uruchomienie FRIDAY AI") { biometricUnlocked = true; startListeningNow() }; return }
        startListeningNow()
    }

    private fun startListeningNow() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { requestAudioPermission(); return }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { addLine("SYSTEM", "Brak usługi rozpoznawania mowy w Androidzie."); return }
        listening = true; waitingForQuestion = false; listenButton.text = "■  ZATRZYMAJ"; startRecognition()
    }

    private fun startRecognition() {
        if (!listening || isFinishing) return
        recognizer?.destroy(); recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status.text = if (waitingForQuestion) "● SŁUCHAM PYTANIA" else "● NASŁUCH: FRIDAY" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { restartRecognition() }
            override fun onResults(results: Bundle?) {
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                processRecognized(heard)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pl-PL")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        try { recognizer?.startListening(intent) } catch (_: Exception) { restartRecognition() }
    }

    private fun processRecognized(raw: String) {
        if (raw.isBlank()) { restartRecognition(); return }
        val normalized = raw.lowercase(Locale("pl", "PL"))
        if (waitingForQuestion) {
            waitingForQuestion = false; sendToJarvis(raw)
        } else if (Regex("\\b(friday|frejdi|frejday)\\b").containsMatchIn(normalized)) {
            when {
                normalized.contains("zablokuj jarvis") || normalized.contains("lock jarvis") -> sendJarvisControl("LOCK JARVIS")
                normalized.contains("odblokuj jarvis") || normalized.contains("unlock jarvis") -> sendJarvisControl("UNLOCK JARVIS")
                else -> { waitingForQuestion = true; addLine("FRIDAY", "Słucham. Co mam zrobić?"); speak("Słucham. Co mam zrobić?") }
            }
        }
        restartRecognition()
    }

    private fun restartRecognition() { if (listening) window.decorView.postDelayed({ startRecognition() }, 500) }
    private fun toggleVoice() { mutedVoice = !mutedVoice; voiceButton.text = if (mutedVoice) "GŁOS WYŁĄCZONY" else "GŁOS WŁĄCZONY"; if (mutedVoice) tts.stop() }
    private fun speak(text: String) { if (!mutedVoice && ::tts.isInitialized) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "friday_reply") }
    override fun onInit(code: Int) { if (code == TextToSpeech.SUCCESS) { tts.setLanguage(Locale("pl", "PL")); tts.setSpeechRate(0.94f) } }

    private fun authenticateFingerprint(reason: String, onSuccess: () -> Unit) {
        val strong = BiometricManager.Authenticators.BIOMETRIC_STRONG
        if (BiometricManager.from(this).canAuthenticate(strong) != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(this, "Dodaj odcisk palca w ustawieniach telefonu.", Toast.LENGTH_LONG).show(); return
        }
        val prompt = BiometricPrompt(this, uiExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { biometricUnlocked = true; onSuccess() }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { Toast.makeText(this@MainActivity, "Dostęp anulowany: $errString", Toast.LENGTH_SHORT).show() }
        })
        val info = BiometricPrompt.PromptInfo.Builder().setTitle("FRIDAY SECURITY").setSubtitle(reason)
            .setDescription("Potwierdź silną biometrią. PIN i wzór nie są akceptowane.")
            .setAllowedAuthenticators(strong).setNegativeButtonText("ANULUJ").build()
        prompt.authenticate(info)
    }

    override fun onPause() { super.onPause(); biometricUnlocked = false }
    override fun onDestroy() { listening = false; recognizer?.destroy(); if (::tts.isInitialized) tts.shutdown(); executor.shutdownNow(); super.onDestroy() }
}
