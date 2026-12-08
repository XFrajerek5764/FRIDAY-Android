FRIDAY Android 0.2

CO ZMIENIONO
- Czytelniejszy układ z trzema zakładkami: FRIDAY AI, BIOMETRIA, JARVIS.
- Usunięto wymaganie biometrii: FRIDAY AI i panel JARVIS otwierają się bez odcisku palca, twarzy, PIN-u ani hasła.
- Zakładka BIOMETRIA została zachowana jako informacja o sposobie dostępu; nie uruchamia weryfikacji.
- Oddzielny panel LOCK / UNLOCK JARVIS wysyła komendy od razu, bez dodatkowego potwierdzenia.
- Rozpoznawanie poleceń głosowych: „FRIDAY, zablokuj JARVIS” i „FRIDAY, odblokuj JARVIS”.
- Przycisk mikrofonu i wysyłania są wyraźniej opisane.
- Zachowano dotychczasowy polski TTS telefonu.

WAŻNE O BLOKADZIE JARVIS NA PC
Aplikacja wysyła do istniejącego bridge'a komendy tekstowe LOCK JARVIS i UNLOCK JARVIS przez /ask. To samo w sobie nie gwarantuje zablokowania okna JARVIS ani animacji na komputerze. Do tego trzeba dodać obsługę tych poleceń i animację maski w kodzie głównej aplikacji JARVIS na PC. Tego kodu nie było w przekazanym projekcie Android.

DOSTĘP
Weryfikacja biometryczna została usunięta. Aplikacja nie pyta o odcisk palca, twarz, PIN ani hasło.

KONFIGURACJA
Przed budowaniem otwórz app/src/main/java/pl/friday/assistant/MainActivity.kt i ustaw pcIp na aktualny IPv4 komputera. Zachowaj ten sam adres, którego używałeś w poprzednim APK.

BUDOWANIE
Wgraj zawartość folderu FRIDAY_Android do repozytorium GitHub, zastępując poprzednie pliki. Zachowaj .github/workflows/build-apk.yml. Uruchom Actions i pobierz artefakt FRIDAY-APK.
