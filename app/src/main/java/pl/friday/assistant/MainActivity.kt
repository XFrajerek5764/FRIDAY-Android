package pl.friday.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val bg = Color.rgb(5, 9, 18)
    private val surface = Color.rgb(13, 22, 36)
    private val surface2 = Color.rgb(19, 32, 50)
    private val cyan = Color.rgb(65, 220, 255)
    private val pale = Color.rgb(232, 244, 255)
    private val muted = Color.rgb(133, 157, 184)
    private val green = Color.rgb(80, 230, 170)
    private val orange = Color.rgb(255, 181, 92)

    // Zostaw aktualny adres komputera, na którym działa JARVIS Bridge.
    private val pcIp = "192.168.88.17"
    private val bridgePort = 8765

    private lateinit var tts: TextToSpeech
    private lateinit var status: TextView
    private lateinit var transcript: LinearLayout
    private lateinit var chatScroll: ScrollView
    private lateinit var input: EditText
    private lateinit var listenButton: TextView
    private lateinit var voiceButton: TextView
    private lateinit var content: LinearLayout
    private lateinit var chatTab: TextView
    private lateinit var bioTab: TextView
    private lateinit var jarvisTab: TextView

    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var mutedVoice = false
    private var waitingForQuestion = false
    private var recognitionPending = false
    private var currentTab = "FRIDAY"
    private var ttsReady = false
    private var speaking = false
    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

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

    private fun rounded(color: Int, radius: Float = 18f, stroke: Int = Color.TRANSPARENT): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun text(value: String, size: Float, color: Int = pale, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun actionButton(title: String, primary: Boolean = false, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = title
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(if (primary) bg else pale)
            typeface = Typeface.DEFAULT_BOLD
            background = rounded(if (primary) cyan else surface2, 15f, if (primary) cyan else Color.rgb(42, 65, 88))
            setPadding(dp(12), dp(14), dp(12), dp(14))
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(12))
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("F R I D A Y", 23f, cyan, true))
        brand.addView(text("PERSONAL AI  ·  JARVIS LINK", 9f, muted, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        status = text("● GOTOWA", 10f, green, true)
        header.addView(status)
        root.addView(header)

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = rounded(surface, 17f)
        }
        chatTab = tab("ROZMOWA") { openTab("FRIDAY") }
        bioTab = tab("DOSTĘP") { openTab("BIOMETRIA") }
        jarvisTab = tab("JARVIS") { openTab("JARVIS") }
        tabs.addView(chatTab, LinearLayout.LayoutParams(0, dp(44), 1f))
        tabs.addView(bioTab, LinearLayout.LayoutParams(0, dp(44), 1f))
        tabs.addView(jarvisTab, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(tabs, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(surface, 22f)
        }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f).apply {
            topMargin = dp(12)
            bottomMargin = dp(10)
        })
        setContentView(root)
        renderTab("FRIDAY")
    }

    private fun tab(title: String, click: () -> Unit): TextView =
        TextView(this).apply {
            text = title
            gravity = Gravity.CENTER
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(pale)
            setOnClickListener { click() }
        }

    private fun openTab(tab: String) {
        if (currentTab == "FRIDAY" && tab != "FRIDAY" && listening) stopListening()
        renderTab(tab)
    }

    private fun renderTab(tab: String) {
        currentTab = tab
        content.removeAllViews()
        listOf(chatTab to "FRIDAY", bioTab to "BIOMETRIA", jarvisTab to "JARVIS").forEach { (view, key) ->
            view.setTextColor(if (tab == key) cyan else muted)
            view.background = if (tab == key) rounded(surface2, 13f) else rounded(Color.TRANSPARENT, 13f)
        }
        when (tab) {
            "BIOMETRIA" -> renderAccess()
            "JARVIS" -> renderJarvis()
            else -> renderChat()
        }
    }

    private fun renderChat() {
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleColumn.addView(text("FRIDAY AI", 20f, pale, true))
        titleColumn.addView(text("Rozmowa z asystentem JARVIS", 11f, muted))
        heading.addView(titleColumn, LinearLayout.LayoutParams(0, -2, 1f))
        val online = text("● LINK", 10f, green, true)
        heading.addView(online)
        content.addView(heading)

        val reactor = TextView(this).apply {
            text = if (listening) "●\\nNASŁUCH" else "F"
            gravity = Gravity.CENTER
            textSize = if (listening) 13f else 31f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(cyan)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(17, 58, 78), Color.rgb(10, 25, 43))).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), Color.rgb(48, 170, 210))
            }
            elevation = dp(5).toFloat()
        }
        content.addView(reactor, LinearLayout.LayoutParams(dp(82), dp(82)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(14)
            bottomMargin = dp(8)
        })
        content.addView(text(
            if (listening) "FRIDAY nasłuchuje. Powiedz: „Friday, pytanie…”"
            else "Naciśnij mikrofon i powiedz „Friday”, a potem swoje pytanie.",
            11f, muted
        ).apply { gravity = Gravity.CENTER })

        chatScroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        transcript = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(12), dp(2), dp(12))
        }
        chatScroll.addView(transcript)
        content.addView(chatScroll, LinearLayout.LayoutParams(-1, 0, 1f).apply {
            topMargin = dp(8)
            bottomMargin = dp(8)
        })

        input = EditText(this).apply {
            hint = "Napisz do FRIDAY…"
            setHintTextColor(muted)
            setTextColor(pale)
            textSize = 14f
            setSingleLine(false)
            maxLines = 3
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(surface2, 15f, Color.rgb(42, 65, 88))
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) { sendTypedMessage(); true } else false
            }
        }
        content.addView(input, LinearLayout.LayoutParams(-1, -2))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        controls.addView(actionButton("WYŚLIJ  ➤", true) { sendTypedMessage() },
            LinearLayout.LayoutParams(0, dp(50), 1f).apply { rightMargin = dp(6); topMargin = dp(8) })
        listenButton = actionButton(if (listening) "■  STOP" else "🎙  MÓW DO FRIDAY") { toggleListening() }
        controls.addView(listenButton, LinearLayout.LayoutParams(0, dp(50), 1f).apply {
            leftMargin = dp(6); topMargin = dp(8)
        })
        content.addView(controls)
        voiceButton = actionButton(if (mutedVoice) "GŁOS: WYŁĄCZONY" else "GŁOS: WŁĄCZONY") { toggleVoice() }
        content.addView(voiceButton, LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(7) })
        if (transcript.childCount == 0) {
            addMessage("SYSTEM", "Hej! Jestem FRIDAY. Możesz napisać wiadomość albo powiedzieć „Friday, pytanie” i zadać pytanie.", false)
        }
    }

    private fun renderAccess() {
        content.addView(text("USTAWIENIA DOSTĘPU", 19f, cyan, true))
        content.addView(text("Sposób dostępu do FRIDAY", 12f, muted).apply {
            setPadding(0, dp(5), 0, dp(18))
        })
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = rounded(surface2, 17f)
        }
        card.addView(text("●  DOSTĘP BEZ BLOKADY", 14f, green, true))
        card.addView(text("FRIDAY AI i panel JARVIS są dostępne bez odcisku palca, twarzy, PIN-u ani hasła.", 13f).apply {
            setPadding(0, dp(10), 0, 0)
        })
        content.addView(card)
        content.addView(text("Sterowanie blokadą JARVIS na komputerze znajdziesz w zakładce JARVIS. Polecenia są wysyłane do JARVIS Bridge.", 12f, muted).apply {
            setPadding(dp(2), dp(16), dp(2), 0)
        })
    }

    private fun renderJarvis() {
        content.addView(text("JARVIS CONTROL", 20f, cyan, true))
        content.addView(text("Zdalne sterowanie panelem JARVIS na komputerze", 12f, muted).apply {
            setPadding(0, dp(5), 0, dp(18))
        })
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(14), dp(15), dp(14))
            background = rounded(surface2, 16f)
        }
        info.addView(text("POŁĄCZENIE Z PC", 10f, muted, true))
        info.addView(text("$pcIp:$bridgePort", 15f, pale, true).apply { setPadding(0, dp(5), 0, 0) })
        content.addView(info)
        content.addView(actionButton("🔒   ZABLOKUJ JARVIS", false) {
            sendJarvisControl("LOCK JARVIS")
        }, LinearLayout.LayoutParams(-1, dp(58)).apply { topMargin = dp(20) })
        content.addView(actionButton("ODBLOKUJ JARVIS", true) {
            sendJarvisControl("UNLOCK JARVIS")
        }, LinearLayout.LayoutParams(-1, dp(58)).apply { topMargin = dp(10) })
        content.addView(text("Możesz też powiedzieć: „Friday, zablokuj JARVIS” lub „Friday, odblokuj JARVIS”.", 12f, muted).apply {
            setPadding(dp(2), dp(18), dp(2), 0)
        })
        content.addView(text("Na komputerze musi działać JARVIS Bridge obsługujący komendy LOCK JARVIS i UNLOCK JARVIS.", 11f, muted).apply {
            setPadding(dp(2), dp(10), dp(2), 0)
        })
    }

    private fun addMessage(who: String, message: String, fromUser: Boolean) {
        runOnUiThread {
            if (currentTab != "FRIDAY" || !::transcript.isInitialized) return@runOnUiThread
            val bubble = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(9), dp(12), dp(9))
                background = rounded(if (fromUser) Color.rgb(16, 62, 82) else surface2, 15f)
            }
            bubble.addView(text(who, 9f, if (fromUser) cyan else green, true))
            bubble.addView(text(message, 14f, pale).apply {
                setPadding(0, dp(4), 0, 0)
                setTextIsSelectable(true)
            })
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = if (fromUser) Gravity.END else Gravity.START
                addView(bubble, LinearLayout.LayoutParams((resources.displayMetrics.widthPixels * 4 / 5).coerceAtLeast(dp(180)), -2))
            }
            transcript.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(9)
            })
            chatScroll.post { chatScroll.fullScroll(View.FOCUS_DOWN) }
        }
    }

    private fun sendTypedMessage() {
        if (!::input.isInitialized) return
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        input.setText("")
        val command = classifyJarvisControl(message)
        if (command != null) sendJarvisControl(command) else sendToJarvis(message)
    }

    // Rozpoznaje komendy sterujące niezależnie od wielkości liter i polskich znaków.
    // UNLOCK musi być sprawdzany przed LOCK, ponieważ zawiera ciąg "lock".
    private fun classifyJarvisControl(value: String): String? {
        val normalized = value.lowercase(Locale("pl", "PL"))
            .replace("ą", "a").replace("ć", "c").replace("ę", "e")
            .replace("ł", "l").replace("ń", "n").replace("ó", "o")
            .replace("ś", "s").replace("ż", "z").replace("ź", "z")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
        val words = normalized.split(Regex("\\s+")).filter { it.isNotBlank() }
        val hasJarvis = "jarvis" in words
        if (!hasJarvis) return null
        if (words.any { it == "unlock" || it == "odblokuj" || it == "odblokujcie" }) {
            return "UNLOCK JARVIS"
        }
        if (words.any { it == "lock" || it == "zablokuj" || it == "zablokowac" }) {
            return "LOCK JARVIS"
        }
        return null
    }

    private fun sendJarvisControl(command: String) {
        status.text = "● WYSYŁANIE"
        sendRequest(command)
    }

    private fun sendToJarvis(message: String) {
        addMessage("TY", message, true)
        status.text = "● JARVIS ANALIZUJE"
        sendRequest(message)
    }

    private fun sendRequest(message: String) {
        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                val payload = JSONObject().put("text", message).toString()
                connection = (URL("http://$pcIp:$bridgePort/ask").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 125000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val reply = try {
                    JSONObject(body).optString("reply").takeIf { it.isNotBlank() }
                        ?: if (code in 200..299) "JARVIS odebrał polecenie." else "Błąd HTTP $code: $body"
                } catch (_: Exception) {
                    if (code in 200..299) body.ifBlank { "JARVIS odebrał polecenie." } else "Błąd HTTP $code: $body"
                }
                runOnUiThread {
                    status.text = if (code in 200..299) "● POŁĄCZONO" else "● BŁĄD JARVIS"
                    addMessage(if (message == "LOCK JARVIS" || message == "UNLOCK JARVIS") "FRIDAY" else "JARVIS", reply, false)
                    speak(reply)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "● BRAK POŁĄCZENIA"
                    addMessage("BŁĄD", "Nie mogę połączyć się z JARVIS Bridge. Sprawdź IP komputera, czy bridge działa i czy zapora Windows zezwala na port $bridgePort.", false)
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun requestAudioPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 40)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 40 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            if (::status.isInitialized) status.text = "● MIKROFON GOTOWY"
        } else if (requestCode == 40) {
            addMessage("SYSTEM", "Aby używać aktywacji głosem, zezwól FRIDAY na dostęp do mikrofonu.", false)
        }
    }

    private fun toggleListening() {
        if (listening) {
            stopListening()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestAudioPermission()
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            addMessage("SYSTEM", "Android nie udostępnia usługi rozpoznawania mowy. Sprawdź usługę Google i język polski.", false)
            return
        }
        listening = true
        waitingForQuestion = false
        recognitionPending = false
        if (::listenButton.isInitialized) listenButton.text = "■  ZATRZYMAJ NASŁUCH"
        status.text = "● NASŁUCH: FRIDAY"
        addMessage("SYSTEM", "Nasłuch aktywny. Powiedz „Friday” albo „Friday, pytanie” i od razu zadaj pytanie.", false)
        startRecognition(250)
    }

    private fun stopListening() {
        listening = false
        waitingForQuestion = false
        recognitionPending = false
        handler.removeCallbacksAndMessages(null)
        try { recognizer?.cancel() } catch (_: Exception) {}
        try { recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
        if (::listenButton.isInitialized) listenButton.text = "🎙  MÓW DO FRIDAY"
        if (::status.isInitialized) status.text = "● NASŁUCH WYŁĄCZONY"
    }

    private fun startRecognition(delay: Long = 350) {
        if (!listening || isFinishing || recognitionPending) return
        recognitionPending = true
        handler.postDelayed({
            recognitionPending = false
            if (!listening || isFinishing) return@postDelayed
            try {
                if (recognizer == null) recognizer = SpeechRecognizer.createSpeechRecognizer(this)
                recognizer?.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        status.text = if (waitingForQuestion) "● CZEKA NA PYTANIE" else "● NASŁUCH: FRIDAY"
                    }
                    override fun onBeginningOfSpeech() { status.text = "● ROZPOZNAWANIE" }
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { status.text = "● ANALIZUJĘ MOWĘ" }
                    override fun onError(error: Int) {
                        if (!listening || speaking) return
                        // Błędy chwilowe (cisza, timeout, przerwanie) nie wyłączają trybu wake word.
                        startRecognition(if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 900 else 550)
                    }
                    override fun onResults(results: Bundle?) {
                        val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                        processRecognized(heard)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pl-PL")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pl-PL")
                    putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                }
                recognizer?.startListening(intent)
            } catch (_: Exception) {
                try { recognizer?.destroy() } catch (_: Exception) {}
                recognizer = null
                startRecognition(1000)
            }
        }, delay)
    }

    private fun processRecognized(raw: String) {
        if (!listening) return
        if (raw.isBlank()) {
            startRecognition(450)
            return
        }
        val normalized = raw.lowercase(Locale("pl", "PL"))
            .replace("ą", "a").replace("ć", "c").replace("ę", "e")
            .replace("ł", "l").replace("ń", "n").replace("ó", "o")
            .replace("ś", "s").replace("ż", "z").replace("ź", "z")
            .replace(Regex("[,.:;!?]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (waitingForQuestion) {
            waitingForQuestion = false
            sendToJarvis(raw)
            startRecognition(500)
            return
        }

        val wake = Regex("\\b(friday|frejdi|frejday)\\b")
        val match = wake.find(normalized)
        if (match == null) {
            startRecognition(450)
            return
        }

        val afterWake = normalized.substring(match.range.last + 1).trim()
        when {
            classifyJarvisControl(afterWake) == "UNLOCK JARVIS" -> {
                sendJarvisControl("UNLOCK JARVIS")
                startRecognition(700)
            }
            classifyJarvisControl(afterWake) == "LOCK JARVIS" -> {
                sendJarvisControl("LOCK JARVIS")
                startRecognition(700)
            }
            afterWake.isBlank() || afterWake == "pytanie" || afterWake == "pytanko" -> {
                waitingForQuestion = true
                addMessage("FRIDAY", "Słucham. Jakie masz pytanie?", false)
                speak("Słucham. Jakie masz pytanie?")
            }
            else -> {
                val question = afterWake
                    .replace(Regex("^(pytanie|pytanko)\\s*"), "")
                    .trim()
                if (question.isNotBlank()) {
                    sendToJarvis(question)
                    startRecognition(700)
                } else {
                    waitingForQuestion = true
                    speak("Słucham. Jakie masz pytanie?")
                }
            }
        }
    }

    private fun speak(message: String) {
        if (!listening) {
            if (!mutedVoice && ttsReady) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "friday_${System.currentTimeMillis()}")
            return
        }
        handler.removeCallbacksAndMessages(null)
        recognitionPending = false
        try { recognizer?.cancel() } catch (_: Exception) {}
        if (mutedVoice || !ttsReady) {
            speaking = false
            startRecognition(500)
            return
        }
        speaking = true
        tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "friday_${System.currentTimeMillis()}")
    }

    private fun toggleVoice() {
        mutedVoice = !mutedVoice
        voiceButton.text = if (mutedVoice) "GŁOS: WYŁĄCZONY" else "GŁOS: WŁĄCZONY"
        if (mutedVoice) {
            tts.stop()
            if (listening) startRecognition(300)
        }
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            ttsReady = true
            val language = tts.setLanguage(Locale("pl", "PL"))
            tts.setSpeechRate(0.94f)
            if (language == TextToSpeech.LANG_MISSING_DATA || language == TextToSpeech.LANG_NOT_SUPPORTED) {
                runOnUiThread { status.text = "● BRAK POLSKIEGO TTS" }
            }
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    runOnUiThread { if (listening) status.text = "● FRIDAY MÓWI" }
                }
                override fun onDone(utteranceId: String?) {
                    runOnUiThread { speaking = false; if (listening) startRecognition(350) }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    runOnUiThread { speaking = false; if (listening) startRecognition(350) }
                }
            })
        }
    }

    override fun onDestroy() {
        listening = false
        handler.removeCallbacksAndMessages(null)
        try { recognizer?.cancel(); recognizer?.destroy() } catch (_: Exception) {}
        if (::tts.isInitialized) tts.shutdown()
        executor.shutdownNow()
        super.onDestroy()
    }
}
