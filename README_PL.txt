FRIDAY Android 0.2

CO ZMIENIONO
- Czytelniejszy układ z trzema zakładkami: FRIDAY AI, BIOMETRIA, JARVIS.
- FRIDAY AI i panel JARVIS proszą o silną autoryzację biometryczną.
- BiometricPrompt używa BIOMETRIC_STRONG i nie dopuszcza PIN-u/wzoru jako zamiennika.
- Oddzielny panel LOCK / UNLOCK JARVIS.
- Rozpoznawanie poleceń głosowych: „FRIDAY, zablokuj JARVIS” i „FRIDAY, odblokuj JARVIS”.
- Przycisk mikrofonu i wysyłania są wyraźniej opisane.
- Zachowano dotychczasowy polski TTS telefonu.

WAŻNE O BLOKADZIE JARVIS NA PC
Aplikacja wysyła do istniejącego bridge'a komendy tekstowe LOCK JARVIS i UNLOCK JARVIS przez /ask. To samo w sobie nie gwarantuje zablokowania okna JARVIS ani animacji na komputerze. Do tego trzeba dodać obsługę tych poleceń i animację maski w kodzie głównej aplikacji JARVIS na PC. Tego kodu nie było w przekazanym projekcie Android.

WAŻNE O ODCISKU
Używany jest Android BiometricPrompt z BIOMETRIC_STRONG. Android nie udostępnia zwykłym aplikacjom API, które niezawodnie wymusza konkretnie czujnik palca zamiast każdej innej silnej biometrii. Na Galaxy A16 słabsze rozpoznawanie twarzy powinno być wykluczone przez BIOMETRIC_STRONG. Nie dodano odblokowania PIN-em ani wzorem.

KONFIGURACJA
Przed budowaniem otwórz app/src/main/java/pl/friday/assistant/MainActivity.kt i ustaw pcIp na aktualny IPv4 komputera. Zachowaj ten sam adres, którego używałeś w poprzednim APK.

BUDOWANIE
Wgraj zawartość folderu FRIDAY_Android do repozytorium GitHub, zastępując poprzednie pliki. Zachowaj .github/workflows/build-apk.yml. Uruchom Actions i pobierz artefakt FRIDAY-APK.
