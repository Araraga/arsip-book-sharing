# Arsip — Aplikasi Berbagi & Pinjam Buku Berbasis Lokasi

**Arsip** adalah aplikasi mobile Android berbasis **Jetpack Compose** yang menghubungkan pembaca di sekitar untuk saling berbagi, menemukan, dan meminjam buku fisik secara langsung berdasarkan lokasi kota maupun GPS, lengkap dengan peta interaktif dan integrasi kontak langsung melalui WhatsApp.

---

## Daftar Isi

- [Fitur Utama](#fitur-utama)
- [Tech Stack](#tech-stack)
- [Arsitektur Aplikasi](#arsitektur-aplikasi)
- [Struktur Direktori](#struktur-direktori)
- [Model Data & Skema Firestore](#model-data--skema-firestore)
- [API & Layanan Eksternal](#api--layanan-eksternal)
- [Sistem Desain & Tipografi](#sistem-desain--tipografi)
- [Konfigurasi & Setup](#konfigurasi--setup)
- [Build & Menjalankan Proyek](#build--menjalankan-proyek)

---

## Fitur Utama

1. **Autentikasi & Registrasi Kota Indonesia**
   - Login, Register, dan Guest Sign-In menggunakan **Firebase Authentication**.
   - Saat registrasi, pengguna memilih alamat berupa **Kota/Kabupaten di Indonesia** melalui autocomplete yang diambil dari API wilayah Indonesia (hanya dapat memilih kota valid dari daftar) dan otomatis di-geocode menjadi koordinat (`lat`, `lng`).

2. **Beranda (`HomeScreen`)**
   - Menyapa pengguna beserta badge kota akun dan foto profil.
   - Pencarian real-time berdasarkan judul, penulis, kategori, deskripsi, atau lokasi.
   - Filter **Terdekat** (radius 25 km dari lokasi akun), **Terbaru**, dan **Semua**.
   - Carousel **Pilihan Terbaik** dan daftar **Buku di Sekitar** dengan estimasi jarak (`m` / `km`).

3. **Jelajah & Peta Interaktif (`DiscoverScreen`)**
   - Mode **Daftar** dan mode **Peta** dengan filter kategori, pengurutan (*Terbaru* / *Terdekat*), dan pencarian.
   - Peta menggunakan **ArcGIS World Street Map** (tanpa API key) di dalam card membulat yang bersih.
   - Pusat peta otomatis mengarah ke **Kota Akun** pengguna atau dapat dialihkan ke **Lokasi Saat Ini (GPS)** melalui Fused Location Provider.
   - Pin marker kustom berbentuk lingkaran dengan **foto sampul buku** dan preview kartu buku saat pin ditekan.

4. **Manajemen Koleksi Buku (`MyBooksScreen`, `AddBookScreen`, `EditBookScreen`, `BookDetailScreen`)**
   - Daftar buku milik pengguna dengan filter status (**Semua**, **Tersedia**, **Dipinjam**).
   - Tambah buku dengan upload multi-foto sampul ke **Cloudinary**, pemilihan 21 kategori buku, dan opsi memakai alamat profil atau memilih titik lokasi baru lewat `MapPickerScreen`.
   - Halaman detail buku menampilkan status ketersediaan (dengan toggle switch untuk pemilik), sinopsis, lokasi buku, kartu pemilik, tombol edit/hapus untuk pemilik, serta tombol **Hubungi Pemilik via WhatsApp** (`wa.me`) untuk peminjam.

5. **Profil Pengguna (`ProfileScreen`)**
   - Ubah foto profil (upload ke Cloudinary), ubah nama tampilan, perbarui kota/lokasi melalui peta, serta lihat nomor WhatsApp terdaftar dan logout.

---

## Tech Stack

| Kategori | Teknologi / Library | Versi / Detail |
| :--- | :--- | :--- |
| **Bahasa** | Kotlin | `2.0.21` (JVM Target 17) |
| **Build System** | Android Gradle Plugin (AGP) & Gradle | AGP `8.13.0`, Gradle `8.13` |
| **SDK** | Android SDK | `minSdk 24`, `compileSdk 36`, `targetSdk 36` |
| **UI Framework** | Jetpack Compose + Material 3 | Compose BOM `2024.09.03` |
| **Navigasi** | Navigation Compose | `2.8.1` |
| **Dependency Injection** | Dagger Hilt + Hilt Navigation Compose | Hilt `2.57.1`, `hilt-nav 1.2.0` |
| **Asinkron & Reaktif** | Kotlin Coroutines & StateFlow / Flow | `1.9.0` |
| **Backend & Auth** | Firebase Authentication & Cloud Firestore | Firebase BOM `34.3.0` (dengan offline persistent cache) |
| **Image Upload** | Cloudinary REST API (Unsigned Upload) | OkHttp `4.12.0` |
| **Image Loading** | Coil Compose | `2.7.0` |
| **Peta & Lokasi** | osmdroid + Google Play Services Location | `osmdroid-android 6.1.18`, `play-services-location 21.3.0` |
| **HTTP & JSON** | OkHttp & org.json | OkHttp `4.12.0`, `org.json 20240303` |
| **Tipografi** | Google Font **Poppins** (local `.ttf`) | Regular, Medium, SemiBold, Bold, ExtraBold |

---

## Arsitektur Aplikasi

Proyek ini menerapkan pola **MVVM (Model–View–ViewModel)** dengan **Repository Pattern** dan **Dependency Injection (Hilt)**:

```
┌─────────────────────────────────────────────────────────────┐
│                        UI Layer (Compose)                   │
│  Screens (Home, Discover, MyBooks, Detail, Add, Edit,       │
│  Profile, Auth, MapPicker) + Theme & Reusable Components    │
└───────────────────────────┬─────────────────────────────────┘
                            │ StateFlow / Compose State
┌───────────────────────────▼─────────────────────────────────┐
│                    Presentation Layer                       │
│  ViewModels (@HiltViewModel): HomeViewModel,                │
│  DiscoverViewModel, AuthViewModel, BookDetailViewModel,     │
│  AddBookViewModel, EditBookViewModel, MyBooksViewModel,     │
│  ProfileViewModel, MapPickerViewModel                       │
└───────────────────────────┬─────────────────────────────────┘
                            │ Suspend Functions & Kotlin Flow
┌───────────────────────────▼─────────────────────────────────┐
│                        Data Layer                           │
│  AuthRepository, BooksRepository / BooksRepositoryImpl,     │
│  ProfileRepository, IndonesiaCityRepository,                │
│  CloudinaryUploader (ImageUploader)                         │
└───────────────────────────┬─────────────────────────────────┘
                            │
        ┌───────────────────┼───────────────────┐
        ▼                   ▼                   ▼
  Firebase Auth      Cloud Firestore     REST APIs (OkHttp)
                                       (Cloudinary, Wilayah ID,
                                        Photon/Nominatim, ArcGIS)
```

### Prinsip Teknis Penting
- **Null-safe Firestore Mapping**: `ProfileRepository` dan `BooksRepositoryImpl` menggunakan mapper manual (`toUserProfileSafe()` dan `toBookSafe()`) untuk mencegah crash akibat tipe data campuran (`Number`, `Timestamp`, `Date`, `Long`) saat deserialisasi snapshot Firestore.
- **Persistent Cache Firestore**: Diaktifkan di `FirebaseModule` dengan `PersistentCacheSettings` dan penanganan `IllegalStateException` bila instance sudah terinisialisasi.
- **Denormalisasi Info Pemilik di Buku**: Saat menambah buku (`addBook`), data `ownerName`, `ownerPhone`, dan `ownerPhotoUrl` ikut disimpan pada dokumen `books` sebagai fallback bila akses ke koleksi `users/{ownerId}` dibatasi.

---

## Struktur Direktori

```text
d:\Mobile\arsip
├── build.gradle.kts
├── settings.gradle.kts
├── gradle/
│   └── libs.versions.toml                  # Version catalog dependensi
└── app/
    ├── build.gradle.kts                    # Konfigurasi Android & BuildConfig Cloudinary
    └── src/main/
        ├── AndroidManifest.xml             # Permission INTERNET, FINE/COARSE_LOCATION
        ├── res/
        │   ├── drawable/
        │   │   ├── logo.png                # Logo aplikasi
        │   │   ├── ic_whatsapp.png         # Aset PNG WhatsApp
        │   │   └── ic_whatsapp_vector.xml  # Vector WhatsApp transparan untuk tombol CTA
        │   ├── font/
        │   │   ├── poppins_regular.ttf
        │   │   ├── poppins_medium.ttf
        │   │   ├── poppins_semibold.ttf
        │   │   ├── poppins_bold.ttf
        │   │   └── poppins_extrabold.ttf
        │   └── values/
        └── java/com/example/arsip/
            ├── App.kt                      # @HiltAndroidApp entry point
            ├── MainActivity.kt             # Edge-to-edge & light status/nav bars
            ├── AppNav.kt                   # NavHost & bottom navigation bar
            ├── di/
            │   ├── FirebaseModule.kt       # Provider FirebaseAuth & FirebaseFirestore
            │   ├── RepositoryModule.kt     # Provider AuthRepository
            │   ├── RepositoryBindsModule.kt# Binding BooksRepository -> BooksRepositoryImpl
            │   └── UploadModule.kt         # Provider OkHttpClient & CloudinaryUploader
            ├── data/
            │   ├── AuthRepository.kt       # Login, Register, Guest, Logout
            │   ├── Book.kt                 # Model data buku
            │   ├── BookCategories.kt       # 21 kategori buku standar
            │   ├── BooksRepository.kt      # Interface repository buku
            │   ├── BooksRepositoryImpl.kt  # Implementasi Firestore buku
            │   ├── IndonesiaCityRepository.kt # API kota Indonesia & geocoding
            │   ├── ProfileRepository.kt    # Profil pengguna & update data
            │   └── UserProfile.kt          # Model data profil pengguna
            ├── upload/
            │   ├── ImageUploader.kt        # Interface upload gambar
            │   └── CloudinaryUploader.kt   # Upload multipart ke Cloudinary
            └── ui/
                ├── theme/
                │   ├── Color.kt            # Palet warna modern (#5B4FE9, #F8F9FC, dll.)
                │   ├── Type.kt             # Skala tipografi Poppins
                │   └── Theme.kt            # ArsipTheme & ProvideTextStyle
                ├── components/
                │   └── ArsipComponents.kt  # SearchBar, BookListCard, FeaturedBookCard, Pills, EmptyState
                ├── auth/
                │   ├── AuthScreen.kt       # Login/Register UI + autocomplete kota
                │   └── AuthViewModel.kt
                ├── home/
                │   ├── HomeScreen.kt       # Beranda, carousel pilihan terbaik, list terdekat
                │   └── HomeViewModel.kt
                ├── discover/
                │   ├── DiscoverScreen.kt   # Jelajah daftar & peta dengan pin sampul lingkaran
                │   └── DiscoverViewModel.kt
                ├── books/
                │   ├── MyBooksScreen.kt    # Koleksi buku milik pengguna
                │   ├── MyBooksViewModel.kt
                │   ├── AddBookScreen.kt    # Form tambah buku
                │   ├── AddBookViewModel.kt
                │   ├── EditBookScreen.kt   # Form edit buku
                │   ├── EditBookViewModel.kt
                │   ├── BookDetailScreen.kt # Detail buku & tombol WhatsApp pemilik
                │   └── BookDetailViewModel.kt
                ├── profile/
                │   ├── ProfileScreen.kt    # Profil pengguna & ubah lokasi/nama/foto
                │   └── ProfileViewModel.kt
                └── map/
                    ├── MapUtils.kt         # ArcGIS tile source, GPS, Photon/Nominatim, custom pin bitmap
                    ├── MapPickerScreen.kt  # Pemilih titik lokasi di peta
                    └── MapPickerViewModel.kt
```

---

## Model Data & Skema Firestore

### Koleksi `users/{uid}`
| Field | Tipe | Keterangan |
| :--- | :--- | :--- |
| `uid` | `String` | ID pengguna Firebase Auth |
| `displayName` | `String` | Nama lengkap pengguna |
| `email` | `String` | Alamat email |
| `phoneNumber` | `String` | Nomor WhatsApp (`08xxxxxxxxx`) |
| `photoUrl` | `String` | URL foto profil (Cloudinary) |
| `addressText` | `String` | Nama kota/kabupaten & provinsi atau alamat |
| `lat` | `Double?` | Koordinat latitude |
| `lng` | `Double?` | Koordinat longitude |
| `createdAt` | `Timestamp` | Waktu pembuatan akun |

### Koleksi `books/{bookId}`
| Field | Tipe | Keterangan |
| :--- | :--- | :--- |
| `title` | `String` | Judul buku |
| `author` | `String` | Nama penulis |
| `desc` | `String` | Deskripsi / sinopsis buku |
| `category` | `String` | Kategori (lihat `BookCategories.ALL_CATEGORIES`) |
| `imageUrls` | `List<String>` | Daftar URL foto sampul buku (Cloudinary) |
| `ownerId` | `String` | UID pemilik buku |
| `ownerName` | `String` | Nama pemilik buku (denormalisasi) |
| `ownerPhone` | `String` | Nomor WhatsApp pemilik (denormalisasi) |
| `ownerPhotoUrl` | `String` | Foto profil pemilik (denormalisasi) |
| `addressText` | `String` | Lokasi buku |
| `lat` | `Double?` | Latitude lokasi buku |
| `lng` | `Double?` | Longitude lokasi buku |
| `isAvailable` | `Boolean` | Status ketersediaan (`true` = Tersedia, `false` = Dipinjam) |
| `createdAt` | `Timestamp` | Waktu buku ditambahkan |

---

## API & Layanan Eksternal

1. **API Wilayah Indonesia (`IndonesiaCityRepository`)**
   - Mengambil daftar provinsi dan seluruh kabupaten/kota Indonesia dari `https://emsifa.github.io/api-wilayah-indonesia/api` (dengan fallback `https://www.emsifa.com/api-wilayah-indonesia/api`), lalu di-cache di memori.
2. **Geocoding & Reverse Geocoding (`MapUtils` & `IndonesiaCityRepository`)**
   - **Photon (Komoot)** (`https://photon.komoot.io/api/`) sebagai pencarian utama dengan bias wilayah Indonesia.
   - **OpenStreetMap Nominatim** (`https://nominatim.openstreetmap.org/`) sebagai fallback search dan reverse geocoding (`accept-language=id`).
3. **Map Tiles (`CleanMapTileSource`)**
   - Menggunakan **ArcGIS World Street Map** (`https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}`) melalui `osmdroid` tanpa membutuhkan API key.
4. **Cloudinary Upload (`CloudinaryUploader`)**
   - Unsigned upload ke `https://api.cloudinary.com/v1_1/{cloudName}/upload` pada folder `books`.
5. **WhatsApp Deep Link**
   - Mengonversi awalan `08...` menjadi `628...` dan membuka `https://wa.me/{phone}?text={encodedMessage}` melalui `Intent.ACTION_VIEW`.

---

## Sistem Desain & Tipografi

- **Tipografi**: Seluruh komponen teks menggunakan keluarga font **Poppins** (`ArsipTypography` + `ProvideTextStyle` di `Theme.kt`).
- **Palet Warna (`Color.kt`)**:
  - `BrandPrimary`: `#5B4FE9` (Indigo/Violet modern)
  - `BrandPrimarySoft`: `#F0EEFF`
  - `BrandAccent`: `#FF7A59`
  - `BgCanvas`: `#F8F9FC`
  - `SurfaceWhite`: `#FFFFFF`
  - `BorderLight`: `#E8EBF2`
  - `WhatsAppGreen`: `#25D366`
- **Komponen UI (`ArsipComponents.kt`)**: `ArsipSearchBar`, `SectionHeader`, `StatusPill`, `CategoryPill`, `FeaturedBookCard`, `BookListCard`, `EmptyStateCard`, dan `arsipTextFieldColors()`.

---

## Konfigurasi & Setup

1. **Firebase (`google-services.json`)**
   - Pastikan file `app/google-services.json` sudah terpasang sesuai project Firebase Anda dengan **Firebase Authentication** (Email/Password & Anonymous) dan **Cloud Firestore** aktif.
2. **Firestore Security Rules**
   - Agar profil pemilik (nama, foto, nomor WhatsApp) pada buku-buku yang sudah ada dapat dibaca oleh pengguna lain yang login, gunakan rules berikut di Firebase Console:
     ```javascript
     rules_version = '2';
     service cloud.firestore {
       match /databases/{database}/documents {
         match /users/{userId} {
           allow read: if request.auth != null;
           allow write: if request.auth != null && request.auth.uid == userId;
         }
         match /books/{bookId} {
           allow read: if request.auth != null;
           allow create: if request.auth != null;
           allow update, delete: if request.auth != null && resource.data.ownerId == request.auth.uid;
         }
       }
     }
     ```
3. **Cloudinary (`app/build.gradle.kts`)**
   - Konfigurasi default berada di `defaultConfig` via `buildConfigField`:
     - `CLOUDINARY_CLOUD_NAME`
     - `CLOUDINARY_PRESET`
4. **Local SDK (`local.properties`)**
   - Pastikan `sdk.dir` mengarah ke lokasi Android SDK lokal Anda (file ini tidak perlu di-commit ke Git).

---

## Build & Menjalankan Proyek

### Melalui Android Studio
1. Buka folder proyek `d:\Mobile\arsip` di Android Studio.
2. Pastikan Gradle Sync selesai tanpa error.
3. Pilih device/emulator (Android API 24+) lalu klik **Run (`app`)**.

### Melalui Command Line (Windows PowerShell)
```powershell
.\gradlew.bat assembleDebug
```
Output APK debug akan dihasilkan di `app/build/outputs/apk/debug/app-debug.apk`.
