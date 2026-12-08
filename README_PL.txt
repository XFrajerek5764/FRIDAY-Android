FRIDAY Android 0.3

ZMIANY
- Przebudowany interfejs: ciemny panel, czytelne zakładki, większe przyciski, osobne dymki rozmowy i widoczny status.
- Poprawiona obsługa hasła wybudzającego: „Friday”, „Frejdi”, „Frejday”.
- Można powiedzieć „Friday, pytanie” i po sygnale „Słucham” wypowiedzieć pytanie.
- Można też powiedzieć całość w jednym ciągu, np. „Friday, pytanie, co tam?”.
- Komendy „Friday, zablokuj JARVIS” i „Friday, odblokuj JARVIS” są obsługiwane bez przechodzenia do osobnej zakładki.
- Nasłuch jest wznawiany po wypowiedzi FRIDAY, żeby telefon nie rozpoznawał własnego głosu jako pytania.
- Dodano obsługę błędów i ponawianie nasłuchu.
- Zachowano polski TTS telefonu i dotychczasowe API JARVIS Bridge.

WAŻNE
Android SpeechRecognizer nie jest sprzętowym, stale aktywnym hotword engine. Nasłuch działa, gdy aplikacja jest otwarta, a Android i dostawca rozpoznawania mowy pozwalają na nagrywanie. Nie gwarantuje działania przy zgaszonym ekranie ani w tle. Działanie zależy od usługi rozpoznawania mowy w telefonie.

KONFIGURACJA
W app/src/main/java/pl/friday/assistant/MainActivity.kt sprawdź pcIp i ustaw IPv4 komputera z JARVIS Bridge. Domyślna wartość z projektu: 192.168.88.17. Port: 8765.

BUDOWANIE APK
Otwórz folder główny projektu w Android Studio i zbuduj: Build > Build Bundle(s) / APK(s) > Build APK(s).
Można też wypchnąć projekt do GitHuba i uruchomić workflow GitHub Actions.
