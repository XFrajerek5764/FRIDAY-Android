package pl.friday.assistant

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.hardware.biometrics.BiometricPrompt
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val bg = Color.rgb(8, 13, 24)
    private val panel = Color.rgb(16, 26, 43)
    private val cyan = Color.rgb(66, 217, 255)
    private val pale = Color.rgb(232, 244, 255)
    private val muted = Color.rgb(141, 166, 191)
    private val green = Color.rgb(85, 230, 165)

    // Enter the Windows PC's LAN IPv4 address here, e.g. 192.168.1.25
    private val pcIp = "192.168.1.100"
    private val bridgePort = 8765

    private lateinit var tts: TextToSpeech
    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var input: EditText
    private lateinit var listenButton: Button
    private lateinit var speakButton: Button
    private lateinit var sendButton: Button
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var mutedVoice = false
    private var waitingForQuestion = false
    private var biometricUnlocked = false
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        tts = TextToSpeech(this, this)
        buildUi()
        requestAudioPermission()
        addLine("SYSTEM", "FRIDAY gotowa. Wpisz pytanie albo włącz nasłuchiwanie i powiedz „FRIDAY”.")
        addLine("SYSTEM", "Ustaw adres IP komputera w pliku MainActivity.kt przed uruchomieniem.")
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(22, 24, 22, 18)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "F R I D A Y"
            textSize = 25f
            setTextColor(cyan)
            typeface = Typeface.DEFAULT_BOLD
        }
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        status = TextView(this).apply {
            text = "● GOTOWA"
            textSize = 11f
            setTextColor(muted)
        }
        header.addView(status)
        root.addView(header)

        val sub = TextView(this).apply {
            text = "PERSONAL AI  /  JARVIS LINK"
            textSize = 10f
            setTextColor(muted)
            setPadding(0, 3, 0, 18)
        }
        root.addView(sub)

        val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val chatTab = makeButton("FRIDAY") { showChatInfo() }
        val accessTab = makeButton("DOSTĘP / ODCISK") { authenticateFingerprint() }
        tabRow.addView(chatTab, LinearLayout.LayoutParams(0, 48, 1f).apply { rightMargin = 8 })
        tabRow.addView(accessTab, LinearLayout.LayoutParams(0, 48, 1f))
        root.addView(tabRow)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 14, 14, 14)
            setBackgroundColor(panel)
        }
        val scroll = ScrollView(this)
        transcript = TextView(this).apply {
            textSize = 14f
            setTextColor(pale)
            setLineSpacing(5f, 1f)
        }
        scroll.addView(transcript)
        card.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(card, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 14; bottomMargin = 12 })

        input = EditText(this).apply {
            hint = "Napisz do FRIDAY..."
            setHintTextColor(muted)
            setTextColor(pale)
            textSize = 15f
            setSingleLine(false)
            minLines = 1
            maxLines = 3
            setPadding(14, 12, 14, 12)
            setBackgroundColor(panel)
        }
        root.addView(input, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        sendButton = makeButton("WYŚLIJ") { sendTypedMessage() }
        listenButton = makeButton("WŁĄCZ NASŁUCH") { toggleListening() }
        row.addView(sendButton, LinearLayout.LayoutParams(0, 50, 1f).apply { rightMargin = 6 })
        row.addView(listenButton, LinearLayout.LayoutParams(0, 50, 1f).apply { leftMargin = 6 })
        root.addView(row)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 10, 0, 0)
        }
        speakButton = makeButton("GŁOS: WŁĄCZONY") { toggleVoice() }
        bottom.addView(speakButton, LinearLayout.LayoutParams(0, 46, 1f).apply { rightMargin = 6 })
        val testVoice = makeButton("TEST GŁOSU") { speak("Cześć. Jestem FRIDAY. W czym mogę pomóc?") }
        bottom.addView(testVoice, LinearLayout.LayoutParams(0, 46, 1f).apply { leftMargin = 6 })
        root.addView(bottom)
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 11f
            setTextColor(Color.rgb(4, 17, 28))
            setBackgroundColor(cyan)
            typeface = Typeface.DEFAULT_BOLD
            setOnClickListener { action() }
        }
    }

    private fun showChatInfo() {
        addLine("FRIDAY", "Jestem tutaj. Możesz do mnie pisać albo mówić po włączeniu nasłuchu.")
    }

    private fun addLine(who: String, text: String) {
        runOnUiThread {
            transcript.append("$who\n$text\n\n")
        }
    }

    private fun sendTypedMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        input.setText("")
        sendToJarvis(message)
    }

    private fun sendToJarvis(message: String) {
        addLine("TY", message)
        status.text = "● JARVIS ANALIZUJE"
        executor.execute {
            try {
                val url = URL("http://$pcIp:$bridgePort/ask")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 125000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                val escaped = message.replace("\\", "\\\\").replace("\"", "\\\"")
                    .replace("\n", "\\n").replace("\r", "")
                conn.outputStream.use { it.write("{\"text\":\"$escaped\"}".toByteArray(Charsets.UTF_8)) }
                val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                val response = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val reply = Regex("\"reply\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")
                    .find(response)?.groupValues?.get(1)
                    ?.replace("\\n", "\n")?.replace("\\\"", "\"")?.replace("\\\\", "\\")
                    ?: response
                runOnUiThread {
                    status.text = "● POŁĄCZONO"
                    addLine("JARVIS", reply)
                    speak(reply)
                }
                conn.disconnect()
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "● BRAK POŁĄCZENIA"
                    addLine("BŁĄD", "Nie mogę połączyć się z komputerem. Sprawdź IP, Wi-Fi i zaporę Windows.")
                }
            }
        }
    }

    private fun requestAudioPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 40)
        }
    }

    private fun toggleListening() {
        if (listening) {
            listening = false
            waitingForQuestion = false
            recognizer?.cancel()
            listenButton.text = "WŁĄCZ NASŁUCH"
            status.text = "● NASŁUCH WYŁĄCZONY"
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestAudioPermission()
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            addLine("SYSTEM", "Brak usługi rozpoznawania mowy. Włącz usługę rozpoznawania mowy Google w Androidzie.")
            return
        }
        listening = true
        waitingForQuestion = false
        listenButton.text = "WYŁĄCZ NASŁUCH"
        status.text = "● NASŁUCHUJĘ: FRIDAY"
        startRecognition()
    }

    private fun startRecognition() {
        if (!listening || isFinishing) return
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { }
            override fun onBeginningOfSpeech() { }
            override fun onRmsChanged(rmsdB: Float) { }
            override fun onBufferReceived(buffer: ByteArray?) { }
            override fun onEndOfSpeech() { }
            override fun onError(error: Int) { restartRecognition() }
            override fun onResults(results: Bundle?) {
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                processRecognized(heard)
            }
            override fun onPartialResults(partialResults: Bundle?) { }
            override fun onEvent(eventType: Int, params: Bundle?) { }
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
        val text = raw.lowercase(Locale("pl", "PL"))
        if (!waitingForQuestion) {
            val wake = Regex("\\b(friday|frejdi|frejday)\\b")
            val match = wake.find(text)
            if (match != null) {
                val after = raw.substring(match.range.last + 1).trim(' ', ',', '.', '?', '!')
                if (after.isNotBlank()) {
                    waitingForQuestion = false
                    sendToJarvis(after)
                    status.text = "● WYSŁANO PYTANIE"
                } else {
                    waitingForQuestion = true
                    status.text = "● SŁUCHAM PYTANIA"
                    addLine("FRIDAY", "Słucham.")
                }
            }
        } else {
            waitingForQuestion = false
            sendToJarvis(raw)
        }
        restartRecognition()
    }

    private fun restartRecognition() {
        if (listening) {
            window.decorView.postDelayed({ startRecognition() }, 350)
        }
    }

    private fun toggleVoice() {
        mutedVoice = !mutedVoice
        speakButton.text = if (mutedVoice) "GŁOS: WYCISZONY" else "GŁOS: WŁĄCZONY"
        if (mutedVoice) tts.stop()
    }

    private fun speak(text: String) {
        if (!mutedVoice && ::tts.isInitialized) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "friday_reply")
        }
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale("pl", "PL"))
            tts.setSpeechRate(0.94f)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                addLine("SYSTEM", "Brak polskiego głosu TTS. Zainstaluj polski głos w ustawieniach zamiany tekstu na mowę Androida.")
            } else {
                // Android selects the installed Polish voice. A female voice depends on installed TTS voices.
                addLine("SYSTEM", "Polski syntezator mowy gotowy. Dostępny głos zależy od głosów zainstalowanych w telefonie.")
            }
        }
    }

    private fun authenticateFingerprint() {
        val prompt = BiometricPrompt.Builder(this)
            .setTitle("FRIDAY")
            .setSubtitle("Potwierdź tożsamość odciskiem palca")
            .setDescription("Dostęp do panelu JARVIS")
            .setNegativeButton("Anuluj", java.util.concurrent.Executor { command -> runOnUiThread(command) }) { _, _ ->
                addLine("SYSTEM", "Autoryzacja anulowana.")
            }
            .build()
        prompt.authenticate(
            android.os.CancellationSignal(),
            java.util.concurrent.Executor { command -> runOnUiThread(command) },
            object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult?) {
                    biometricUnlocked = true
                    addLine("SYSTEM", "Odcisk zaakceptowany. Dostęp przyznany.")
                    status.text = "● UŻYTKOWNIK POTWIERDZONY"
                }
                override fun onAuthenticationFailed() {
                    addLine("SYSTEM", "Odcisk nie został rozpoznany. Spróbuj ponownie.")
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    addLine("SYSTEM", "Autoryzacja: $errString")
                }
            }
        )
    }

    override fun onDestroy() {
        listening = false
        recognizer?.destroy()
        if (::tts.isInitialized) tts.shutdown()
        executor.shutdownNow()
        super.onDestroy()
    }
}
