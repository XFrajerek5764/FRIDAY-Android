FRIDAY Android 0.1 — Samsung Galaxy A16

BUDOWANIE APK PRZEZ GITHUB (BEZ ANDROID STUDIO)
1. Na GitHub utwórz repozytorium o nazwie FRIDAY-Android.
2. Wgraj CAŁĄ zawartość tego folderu FRIDAY_Android do głównego katalogu repozytorium.
   Ważne: wgraj też ukryty folder .github wraz z workflows/build-apk.yml.
3. Otwórz zakładkę Actions w repozytorium. Jeśli GitHub zapyta, zaakceptuj włączenie Actions.
4. Workflow "Build FRIDAY APK" uruchomi się po pushu. Możesz też wybrać go w Actions i kliknąć Run workflow.
5. Po zakończeniu otwórz zakończony przebieg workflow i pobierz artefakt FRIDAY-APK.
6. Rozpakuj pobrany ZIP. W środku będzie app-debug.apk. Przenieś go na telefon i zainstaluj.

CO JEST W PROJEKCIE
- Czat tekstowy z odpowiedziami z istniejącego JARVISa.
- Rozpoznawanie polskiej mowy w otwartej aplikacji.
- Słowo wybudzające: FRIDAY (rozpoznawanie przez usługę mowy Androida).
- Odpowiedź czytana na głos przez polski TTS telefonu.
- Przycisk wyciszenia / włączenia głosu.
- Weryfikacja odciskiem przez Android BiometricPrompt.

WAŻNE O GŁOSIE
Aplikacja wybiera polski głos dostępny w telefonie. Nie każdy telefon ma zainstalowany kobiecy głos polski. W ustawieniach Androida > Zarządzanie ogólne > Zamiana tekstu na mowę możesz sprawdzić dostępne głosy.

WAŻNE O NASŁUCHIWANIU
To prototyp nasłuchujący, kiedy aplikacja jest otwarta na ekranie. Nie jest to jeszcze system stale działający w tle ani sprzętowy wake-word. Ciągłe rozpoznawanie przez usługę mowy może zużywać baterię i wymaga połączenia z usługą rozpoznawania mowy.

KONFIGURACJA ADRESU KOMPUTERA
Przed wgraniem projektu otwórz app/src/main/java/pl/friday/assistant/MainActivity.kt i zmień wartość pcIp z 192.168.1.100 na lokalny adres IPv4 komputera. Na Windowsie sprawdzisz go poleceniem ipconfig. Telefon i PC muszą być w tej samej sieci.

BRIDGE NA PC
Użyj dołączonego pliku friday_bridge.py zamiast starej wersji. JARVIS importuje go tak jak wcześniej. Bridge nasłuchuje na 0.0.0.0:8765. Jeśli Windows zapyta o zaporę, zezwól tylko na sieci prywatne/domowe. Nie przekierowuj portu 8765 na routerze i nie wystawiaj Bridge do internetu.

UWAGA
W tym szkielecie autoryzacja biometryczna jest przykładowym ekranem weryfikacji. Nie blokuje jeszcze całej aplikacji ani nie tworzy trwałej sesji logowania.
