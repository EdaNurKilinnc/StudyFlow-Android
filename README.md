# StudyFlow

**Android için öğrenci planlama ve odaklanma uygulaması**

Ders programınızı düzenleyin, notlarınızı ve görevlerinizi takip edin, odaklanma oturumlarınızı kişiselleştirin. StudyFlow, hareketli gece manzaraları ve ortam sesleri ile çalışma sürecini tek bir uygulamada bir araya getirir.

`Kotlin` · `MVVM` · `Room` · `Firebase Auth` · `Coroutines` · `StateFlow`

[Türkçe](#özellikler) · [English](#english)

## Ekran görüntüleri

| Giriş | Kayıt | Odaklanma |
| :---: | :---: | :---: |
| <img src="docs/screenshots/login.png" width="230" alt="Giriş ekranı"> | <img src="docs/screenshots/register.png" width="230" alt="Kayıt ekranı"> | <img src="docs/screenshots/focus.png" width="230" alt="Odaklanma ekranı"> |

### Uygulama demosu

Odaklanma zamanlayıcısının başlatılması ve duraklatılması, karakter animasyonuyla eş zamanlı olarak gösteriliyor.

<img src="docs/focus-demo.gif" width="270" alt="StudyFlow zamanlayıcı ve karakter animasyonu demosu">

## Özellikler

- **Ders planlama:** Ders adı, gün, saat aralığı ve sınıf bilgisi ekleme, düzenleme ve silme.
- **Görev ve not yönetimi:** Ayrı not ve görev listeleri, arama, düzenleme, silme ve görev durumu filtreleme.
- **Odaklanma:** 25 dakikalık geri sayım veya ileri sayan kronometre, duraklatma ve devam etme; zamanlayıcıyla eş zamanlı yürüyen/duran arka plan karakteri.
- **Ortam sesleri:** Ayarlanabilir ses seviyesinde yağmur, kuş sesi, deniz dalgası, kamp ateşi, dere, orman ve Brown Noise.
- **Kullanıcı hesabı:** Firebase üzerinden e-posta ve şifre ile kayıt, giriş, profil güncelleme ve çıkış.
- **Yerel kayıt:** Derslerin, görevlerin ve notların kullanıcı hesabına göre cihazda saklanması.

## Kullanılan teknolojiler

| Teknoloji | Kullanım alanı |
| --- | --- |
| Kotlin | Uygulama mantığı |
| Android XML, Material Components | Kullanıcı arayüzü |
| RecyclerView, View Binding | Listeler ve ekran bileşenleri |
| MVVM, Repository Pattern | Katmanlı uygulama mimarisi |
| Kotlin Coroutines, StateFlow | Asenkron işlemler ve durum yönetimi |
| Firebase Authentication | Kullanıcı kimlik doğrulama |
| Room, SQLite | Kullanıcıya bağlı kalıcı veri saklama |
| Android MediaPlayer ve VideoView | Ortam sesleri ve video arka planları |
| Gradle | Derleme ve bağımlılık yönetimi |

## Mimari

StudyFlow, MVVM mimarisi kullanır. Activity ve XML arayüzleri ViewModel tarafından sunulan `StateFlow` durumunu gözlemler. ViewModel kullanıcı işlemlerini Kotlin Coroutines ile Repository katmanına aktarır. Room ve Firebase Authentication veri katmanında konumlanır. Önceki sürümdeki cihaz kayıtları kullanıcı başına tek bir veritabanı işlemiyle Room'a aktarılır.

```mermaid
flowchart TD
    UI[Activity / XML] --> VM[ViewModel / StateFlow]
    VM --> REPO[Repository]
    REPO --> DB[Room / SQLite]
    REPO --> AUTH[Firebase Auth]
    VM --> TIMER[Focus timer]
    UI --> MEDIA[Media and animation controller]
```

## Kurulum

Android Studio, Android SDK 36 ve JDK 17 veya uyumlu bir JDK gereklidir. Minimum Android sürümü 7.0 (API 24).

```bash
git clone https://github.com/EdaNurKilinnc/StudyFlow-Android.git
```

1. Depoyu Android Studio ile açın.
2. Firebase Console üzerinde bir proje oluşturun ve `com.example.uygulamaodev5` paket adına sahip Android uygulamasını ekleyin.
3. Firebase Authentication bölümünden e-posta/şifre ile giriş yöntemini etkinleştirin.
4. İndirilen `google-services.json` dosyasını `app/` klasörüne yerleştirin.
5. Gradle senkronizasyonunu tamamlayıp API 24 veya üzeri bir cihazda uygulamayı çalıştırın.

## Testler

- JUnit ile odaklanma zamanlayıcısının birim testleri.
- Android cihaz testi ile Room üzerinde ders, not ve görev işlemleri; kullanıcı bazlı veri izolasyonu.
- Firebase kayıt ve giriş işlemleri doğrulandı.
- Debug derlemesi ve Android Lint analizi başarıyla tamamlandı (0 Lint hatası).

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

**Geliştirici:** [Eda Nur Kılınç](https://github.com/EdaNurKilinnc)

---

## English

**Android student planner and focus app**

StudyFlow combines course planning, notes, tasks and focused study sessions with animated night scenery and customizable ambient sounds.

[View screenshots and demo](#ekran-görüntüleri)

### Features

- **Course planning:** Add, edit and delete courses with a name, day, time range and classroom.
- **Task and note management:** Separate lists with search, editing, deletion, and task status filters.
- **Focus mode:** A 25-minute countdown or count-up timer with pause and resume controls, plus a background character animated in sync with the timer.
- **Ambient sounds:** Rain, birdsong, ocean waves, campfire, stream, forest and brown noise with adjustable volume.
- **User accounts:** Email and password registration, sign-in, profile updates and sign-out through Firebase.
- **Local storage:** Courses, tasks and notes stored on the device per user account.

### Technology stack

| Technology | Purpose |
| --- | --- |
| Kotlin | Application logic |
| Android XML, Material Components | User interface |
| RecyclerView, View Binding | Lists and view access |
| MVVM, Repository Pattern | Layered application architecture |
| Kotlin Coroutines, StateFlow | Asynchronous operations and state management |
| Firebase Authentication | User authentication |
| Room, SQLite | Per-user local persistence |
| Android MediaPlayer and VideoView | Ambient audio and video backgrounds |
| Gradle | Build and dependency management |

### Architecture

StudyFlow uses MVVM with lifecycle-aware `StateFlow` observation and Kotlin Coroutines. Repositories encapsulate Room database operations and Firebase authentication. Existing local records are imported transactionally per user account, with an import marker preventing duplicates. The focus timer is exposed by its own ViewModel, while the Activity coordinates the Android media and animation controllers.

### Getting started

Requires Android Studio, Android SDK 36, and JDK 17 or a compatible JDK. Minimum Android version is 7.0 (API 24).

```bash
git clone https://github.com/EdaNurKilinnc/StudyFlow-Android.git
```

1. Open the repository in Android Studio.
2. Create a project in Firebase Console and register an Android app with the package name `com.example.uygulamaodev5`.
3. Enable Email/Password sign-in in Firebase Authentication.
4. Download `google-services.json` and place it in the `app/` directory.
5. Sync Gradle and run the app on an Android device or emulator with API 24 or later.

### Testing

- JUnit unit tests for the focus timer.
- Android instrumented Room tests for course, note and task operations, including per-user data isolation.
- Firebase registration and sign-in verified.
- Debug build and Android Lint completed successfully (0 Lint errors).

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

**Developer:** [Eda Nur Kılınç](https://github.com/EdaNurKilinnc)

---

### Sound credits / Ses kaynakları

| Sound | Creator | License |
| --- | --- | --- |
| [Ocean waves / Deniz dalgası](https://commons.wikimedia.org/wiki/File:Oceanwavescrushing.ogg) | Luftrum | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| [Campfire / Kamp ateşi](https://commons.wikimedia.org/wiki/File:Campfire_sound_ambience.ogg) | Glaneur de sons | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| [Stream / Dere sesi](https://commons.wikimedia.org/wiki/File:Welling_rivulet_in_the_woods.ogg) | stephan | Public domain |
| [Forest / Orman](https://commons.wikimedia.org/wiki/File:20090610_0_ambience.ogg) | nille | Public domain |
| [Brown Noise](https://commons.wikimedia.org/wiki/File:Brownnoise.ogg) | Kieff; softer version by LucasVB | Public domain |

The recordings above have been converted to MP3 and their volume levels balanced for consistent playback. / Yukarıdaki kayıtlar tutarlı oynatma için MP3 biçimine dönüştürülmüş ve ses düzeyleri dengelenmiştir.
