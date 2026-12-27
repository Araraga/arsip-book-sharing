# Arsip Application System Diagrams

This file contains **Mermaid** source code for all **Arsip** application diagrams, ready to be imported into **app.diagrams.net (Draw.io)** via:
`Arrange` > `Insert` > `Advanced` > `Mermaid...`

> **Direct Draw.io files:** Open the individual `.drawio` files inside [`diagrams/`](./diagrams/) directly in [app.diagrams.net](https://app.diagrams.net) (`File > Open from > Device`).

---

## 1. Application Flow (User & Navigation Flow)

```mermaid
flowchart TD
    Start(["Launch App (MainActivity)"]) --> Auth["AuthScreen<br/>Login / Register / Guest"]
    Auth -. "Register Mode" .-> Reg["Indonesian City Autocomplete<br/>(Region API + Geocode)"]
    Auth -- "Login Success" --> Main{"Main Bottom Navigation"}

    Main --> Home["HomeScreen<br/>Search, Nearest/Newest/All Filter,<br/>Featured Carousel & Nearby Books"]
    Main --> MyBooks["MyBooksScreen<br/>User Owned Books & Status Filter"]
    Main --> Discover["DiscoverScreen<br/>List View & ArcGIS Map View<br/>Circular Cover Pins + City/GPS"]
    Main --> Profile["ProfileScreen<br/>Photo, Name, Location, WA No & Logout"]

    Home -- "FAB +" --> Add["AddBookScreen<br/>Details, Category, Cloudinary Photo, Location"]
    Home -- "Select Book" --> Detail["BookDetailScreen<br/>Details, Status, Location, Owner Info"]
    MyBooks -- "Select Book" --> Detail
    Discover -- "Select Book / Pin" --> Detail

    Detail -- "Owner: Edit" --> Edit["EditBookScreen"]
    Detail -- "Borrower: Contact WA" --> WA(["WhatsApp (wa.me)"])

    Add -- "Pick on Map" --> MapPick["MapPickerScreen<br/>Search Place / GPS / Account City"]
    Edit -- "Pick on Map" --> MapPick
    Profile -- "Pick on Map" --> MapPick
    Profile -- "Logout" --> Auth
```

---

## 2. DFD Level 0 (Context Diagram)

```mermaid
flowchart LR
    User["User<br/>(Book Owner & Borrower)"]
    Sys(("0.0<br/>Arsip Book Sharing<br/>System"))
    FB["Firebase<br/>(Auth & Cloud Firestore)"]
    CLD["Cloudinary<br/>(Image Storage)"]
    GEO["Indonesian Region API,<br/>Photon/Nominatim & ArcGIS"]
    WA["WhatsApp Application"]

    User -- "Login, Register, Book Data, Location" --> Sys
    Sys -- "Book List, Map, Status, Owner Info" --> User

    Sys -- "Credentials, User & Book Data" --> FB
    FB -- "Auth Token, Users & Books Snapshots" --> Sys

    Sys -- "Cover / Profile Photo File" --> CLD
    CLD -- "Secure Image URL" --> Sys

    Sys -- "City Query, Geocode & Map Tiles" --> GEO
    GEO -- "City List, Coordinates & Map Tiles" --> Sys

    Sys -- "wa.me Deep Link + Borrow Message" --> WA
```

---

## 3. DFD Level 1 (Core Processes)

```mermaid
flowchart LR
    User["User"]

    P1(("1.0<br/>Authentication &<br/>City Selection"))
    P2(("2.0<br/>Manage Profile<br/>& Account Location"))
    P3(("3.0<br/>Manage Books<br/>Add/Edit/Delete"))
    P4(("4.0<br/>Search, Filter &<br/>Map Discovery"))
    P5(("5.0<br/>Contact Owner<br/>via WhatsApp"))

    D1[("D1: Firestore users")]
    D2[("D2: Firestore books")]

    ExtCity["Indonesian Region API &<br/>Photon/Nominatim"]
    ExtCld["Cloudinary API"]
    ExtMap["ArcGIS Tiles & GPS"]
    ExtWA["WhatsApp App"]

    User --> P1
    User --> P2
    User --> P3
    User --> P4
    User --> P5

    P1 -- "Save Account & City" --> D1
    P1 <--> ExtCity

    P2 -- "Update Name/Photo/Location" --> D1
    P2 --> ExtCld

    P3 -- "Read Owner Info" --> D1
    P3 -- "Book CRUD" --> D2
    P3 --> ExtCld

    P4 -- "Query & Filter Books" --> D2
    P4 <--> ExtMap

    P5 -- "Fetch Owner WA No" --> D1
    P5 -- "Fetch Book Data" --> D2
    P5 -- "wa.me Intent" --> ExtWA
```

---

## 4. System Architecture (MVVM + Repository + Hilt DI)

```mermaid
flowchart TB
    subgraph UI["UI Layer (Jetpack Compose + Material 3 + Poppins)"]
        Screens["AuthScreen | HomeScreen | DiscoverScreen | MyBooksScreen | BookDetailScreen | AddBookScreen | EditBookScreen | ProfileScreen | MapPickerScreen"]
    end

    subgraph VM["Presentation Layer (@HiltViewModel + StateFlow / Compose State)"]
        VMs["AuthViewModel | HomeViewModel | DiscoverViewModel | MyBooksViewModel | BookDetailViewModel | AddBookViewModel | EditBookViewModel | ProfileViewModel | MapPickerViewModel"]
    end

    subgraph Data["Data Layer (Repositories & Services)"]
        Repos["AuthRepository | BooksRepositoryImpl | ProfileRepository | IndonesiaCityRepository | CloudinaryUploader"]
    end

    subgraph Cloud["External Services & Storage"]
        Ext["Firebase Auth | Cloud Firestore (Persistent Cache) | Cloudinary | Emsifa Region API | Photon/Nominatim | ArcGIS Map Tiles | Fused Location"]
    end

    UI --> VM --> Data --> Cloud
```

---

## 5. Firestore Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    USERS ||--o{ BOOKS : "owns (ownerId)"

    USERS {
        string uid PK
        string displayName
        string email
        string phoneNumber
        string photoUrl
        string addressText
        double lat
        double lng
        timestamp createdAt
    }

    BOOKS {
        string id PK
        string ownerId FK
        string ownerName
        string ownerPhone
        string ownerPhotoUrl
        string title
        string author
        string desc
        string category
        string[] imageUrls
        string addressText
        double lat
        double lng
        boolean isAvailable
        timestamp createdAt
    }
```
