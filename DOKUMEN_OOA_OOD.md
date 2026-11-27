# Dokumen OOA & OOD — D07. Smart Traffic Light Simulator

> **Mata Kuliah:** Pemrograman Berorientasi Objek (Java)  
> **Tema Proyek:** D07. Smart Traffic Light Simulator  
> **Deskripsi Singkat:** Sistem simulasi lampu lalu lintas adaptif pada persimpangan empat arah yang mengatur durasi lampu hijau secara otomatis berdasarkan kepadatan kendaraan dan panjang antrean, serta mendukung mekanisme interupsi prioritas (*preemption*) untuk kendaraan darurat.

---

## 1. OOA — Analisis Kebutuhan

### 1.1 Identifikasi Aktor

| No | Aktor | Tipe Aktor | Deskripsi & Peran |
| :--- | :--- | :--- | :--- |
| 1 | **Operator Simulasi** (*Traffic Engineer*) | Primary Actor (Manusia) | Mengonfigurasi parameter simulasi (durasi minimum/maksimum lampu hijau, kapasitas jalur), menambahkan kendaraan reguler maupun darurat, menjalankan/menjeda simulasi, serta melihat laporan hasil simulasi. |
| 2 | **Sensor Lalu Lintas** (*Traffic Density Sensor*) | Secondary Actor (Sistem/Perangkat Simulasi) | Mendeteksi panjang antrean, jenis/bobot kendaraan pada setiap jalur, serta keberadaan kendaraan darurat (sirene aktif) di persimpangan. |
| 3 | **Sistem Pelaporan & Log** (*Simulation Logger*) | Secondary Actor (Sistem) | Mencatat setiap perubahan status lampu, perhitungan durasi adaptif, kejadian interupsi darurat, error/exception, dan statistik performa lalu lintas. |

---

### 1.2 Aturan Bisnis Simulasi

#### A. Struktur Persimpangan & Siklus Lampu
1. Persimpangan terdiri dari **4 jalur utama** (`NORTH`, `SOUTH`, `EAST`, `WEST`).
2. Setiap jalur memiliki **1 lampu lalu lintas** (`TrafficLight`) dengan 3 status (`RED`, `YELLOW`, `GREEN`) dan 1 antrean kendaraan berbasis **FIFO** (*First-In, First-Out*).
3. **Aturan Keselamatan Persimpangan (*Mutual Exclusion*):** Pada satu waktu (*tick*), maksimal hanya **1 jalur** yang boleh berstatus `GREEN` atau `YELLOW`; ketiga jalur lainnya wajib berstatus `RED`.
4. Urutan transisi lampu yang sah pada satu jalur adalah:
   - `RED` → `GREEN` (saat jalur mendapat giliran)
   - `GREEN` → `YELLOW` (ketika durasi hijau habis atau terjadi interupsi darurat)
   - `YELLOW` → `RED` (durasi lampu kuning selalu tetap, default **3 detik**, untuk memberi waktu kendaraan yang sudah masuk persimpangan melintas dengan aman).

#### B. Rumus Durasi Lampu Hijau Adaptif
Setiap kendaraan memiliki bobot kepadatan berbasis **PCU (*Passenger Car Unit*)** untuk merepresentasikan ruang jalan dan waktu melintas yang dibutuhkan:
- Motor (`Motorcycle`): `0.5` PCU
- Mobil (`Car`): `1.0` PCU
- Truk/Bus (`Truck`): `2.0` PCU
- Kendaraan Darurat (`Ambulance`, `FireTruck`, `Police`): `1.5` PCU

Ketika suatu jalur akan berubah menjadi `GREEN`, durasi lampu hijau ($T_{\text{hijau}}$) dihitung menggunakan rumus adaptif:

$$T_{\text{raw}} = T_{\text{min}} + \left\lceil \left(\sum_{i=1}^{n} w_i\right) \times k \right\rceil$$

$$T_{\text{hijau}} = \min\left(\max\left(T_{\text{raw}},\; T_{\text{min}}\right),\; T_{\text{max}}\right)$$

**Keterangan Parameter:**
- $n$ = jumlah kendaraan yang sedang mengantre pada jalur tersebut (`queueLength`).
- $w_i$ = bobot PCU kendaraan ke-$i$ dalam antrean.
- $k$ = faktor waktu tambahan per 1 PCU (default: **2.0 detik/PCU**).
- $T_{\text{min}}$ = durasi lampu hijau minimum (default: **10 detik**).
- $T_{\text{max}}$ = durasi lampu hijau maksimum (default: **60 detik**).

**Contoh Perhitungan:**
- Jalur `NORTH` memiliki antrean: 4 Mobil (`4 × 1.0`), 2 Motor (`2 × 0.5`), dan 1 Truk (`1 × 2.0`).
- Total bobot kepadatan = `4.0 + 1.0 + 2.0 = 7.0` PCU.
- $T_{\text{raw}} = 10 + \lceil 7.0 \times 2.0 \rceil = 10 + 14 = 24$ detik.
- Karena `24` berada dalam rentang `[10, 60]`, maka $T_{\text{hijau}} = 24$ detik.
- Jika jalur kosong ($n = 0$), jalur tetap diberi durasi minimum $T_{\text{min}} = 10$ detik (atau dapat dilewati jika semua jalur lain memiliki antrean dan opsi *skip empty lane* diaktifkan).

#### C. Aturan Interupsi Kendaraan Darurat (*Emergency Preemption*)
1. **Deteksi:** Pada setiap *tick* simulasi, `Intersection` memeriksa apakah terdapat `EmergencyVehicle` dengan `sirenActive == true` di salah satu jalur.
2. **Kondisi Jalur Darurat Sedang `GREEN`:**
   - Sistem mempertahankan lampu `GREEN` (memperpanjang `remainingTime` minimal sebesar waktu melintas kendaraan darurat jika sisa waktu kurang) hingga kendaraan darurat keluar dari antrean.
3. **Kondisi Jalur Lain Sedang `GREEN` (Preemption):**
   - Sistem **tidak boleh** langsung mengubah jalur aktif dari `GREEN` ke `RED` secara instan demi mencegah tabrakan.
   - Jalur yang sedang `GREEN` segera dipaksa masuk ke fase `YELLOW` selama **3 detik**.
   - Setelah fase `YELLOW` selesai (`RED`), jalur yang memiliki kendaraan darurat langsung menjadi `GREEN` tanpa menunggu giliran normal.
4. **Konflik Multi-Darurat:**
   - Jika terdapat kendaraan darurat di lebih dari satu jalur secara bersamaan, sistem memilih jalur dengan `urgencyLevel` tertinggi (contoh: Level 3 = Pemadam Kebakaran/Ambulans Kritis, Level 2 = Ambulans Standar, Level 1 = Pengawalan Polisi). Jika level sama, dipilih berdasarkan `arrivalTime` paling awal (FIFO).
5. **Pemulihan (*Recovery*):**
   - Setelah semua kendaraan darurat pada jalur prioritas selesai melintas, sistem kembali ke mode siklus adaptif normal dengan melanjutkan giliran jalur berikutnya (atau jalur yang sempat terinterupsi).

#### D. Aturan Validasi & Batas Sistem
1. Setiap jalur memiliki batas kapasitas antrean maksimum (`maxCapacity`, default misal `20` kendaraan). Penambahan kendaraan melebihi kapasitas akan ditolak dan memicu `LaneCapacityExceededException`.
2. Parameter konfigurasi tidak boleh bernilai negatif/nol atau tidak konsisten (`minGreenTime <= 0`, `maxGreenTime < minGreenTime`, `yellowDuration <= 0`, `maxCapacity <= 0`); pelanggaran akan memicu `InvalidSimulationConfigException`.

---

### 1.3 Kebutuhan Fungsional (Functional Requirements)

| ID | Nama Kebutuhan | Deskripsi |
| :--- | :--- | :--- |
| **FR-01** | Konfigurasi Parameter Simulasi | Sistem harus memungkinkan operator mengatur parameter simulasi (`minGreenTime`, `maxGreenTime`, `yellowDuration`, `secondsPerPcu`, dan `maxCapacity` tiap jalur) sebelum simulasi dijalankan. |
| **FR-02** | Validasi Konfigurasi Awal | Sistem harus memvalidasi seluruh parameter konfigurasi dan menolak nilai tidak valid melalui mekanisme exception handling. |
| **FR-03** | Penambahan Kendaraan Reguler | Sistem harus dapat menambahkan kendaraan reguler (`Car`, `Motorcycle`, `Truck`) ke antrean jalur tertentu (`NORTH`, `SOUTH`, `EAST`, `WEST`). |
| **FR-04** | Penambahan Kendaraan Darurat | Sistem harus dapat menambahkan kendaraan darurat (`Ambulance`, `FireTruck`, `Police`) beserta tingkat urgensi (`urgencyLevel`) dan status sirene ke jalur tertentu. |
| **FR-05** | Pemantauan Kepadatan & Panjang Antrean | Sistem harus dapat menghitung panjang antrean dan total bobot kepadatan (PCU) pada setiap jalur secara real-time di setiap *tick* simulasi. |
| **FR-06** | Perhitungan Durasi Lampu Hijau Adaptif | Sistem harus menghitung durasi lampu hijau secara otomatis berdasarkan kepadatan kendaraan pada jalur yang akan aktif menggunakan rumus adaptif. |
| **FR-07** | Eksekusi Siklus Lampu & Pergerakan Kendaraan | Sistem harus menjalankan transisi lampu (`GREEN` → `YELLOW` → `RED`) per *tick* dan mengeluarkan kendaraan dari antrean (`dequeue`) saat jalur berstatus `GREEN`. |
| **FR-08** | Interupsi Prioritas Kendaraan Darurat | Sistem harus mendeteksi kendaraan darurat pada jalur yang sedang `RED`, melakukan transisi aman `YELLOW` pada jalur aktif, lalu mengalihkan lampu `GREEN` ke jalur darurat. |
| **FR-09** | Pemulihan Mode Normal Pasca-Darurat | Sistem harus mengembalikan persimpangan ke siklus adaptif normal secara otomatis setelah kendaraan darurat melewati persimpangan. |
| **FR-10** | Pencatatan Log & Laporan Statistik | Sistem harus mencatat log setiap peristiwa penting (perubahan lampu, durasi hijau, interupsi darurat, error) dan menampilkan ringkasan statistik (total kendaraan melintas dan rata-rata waktu tunggu). |

---

### 1.4 Kebutuhan Nonfungsional (Non-Functional Requirements)

| ID | Kategori | Deskripsi |
| :--- | :--- | :--- |
| **NFR-01** | **Maintainability & Modularity (OOP)** | Desain kode harus modular menggunakan prinsip OOP (Encapsulation, Inheritance, Polymorphism, Abstraction) sehingga penambahan jenis kendaraan baru atau algoritma durasi adaptif baru tidak memerlukan perubahan besar pada kelas `Intersection`. |
| **NFR-02** | **Reliability & Fault Tolerance** | Sistem tidak boleh mengalami *crash* (berhenti tidak normal) saat antrean jalur penuh atau menerima konfigurasi yang salah; semua kondisi error harus ditangani dengan *custom exception* dan pesan yang informatif. |
| **NFR-03** | **Performance** | Pemrosesan satu *tick* simulasi (evaluasi 4 jalur, pengecekan darurat, dan pembaruan status lampu) harus berjalan dengan kompleksitas rendah dan respons instan (< 50 ms per *tick*). |
| **NFR-04** | **Usability & Observability** | Status persimpangan (warna lampu tiap jalur, sisa waktu, panjang antrean, dan indikator mode darurat) harus ditampilkan secara jelas dan terstruktur agar mudah diamati oleh pengguna. |
| **NFR-05** | **Configurability** | Parameter utama seperti durasi minimum/maksimum hijau, faktor PCU, dan kapasitas jalur tidak boleh di-*hardcode* kaku, melainkan dapat dikonfigurasi saat inisialisasi simulasi. |

---

## 2. OOA — Use Case

### 2.1 Daftar Use Case

| ID | Nama Use Case | Aktor Utama | Relasi | Deskripsi Singkat |
| :--- | :--- | :--- | :--- | :--- |
| **UC-01** | Mengonfigurasi Parameter Simulasi | Operator Simulasi | — | Operator menentukan durasi hijau min/max, durasi kuning, faktor PCU, dan kapasitas jalur. |
| **UC-02** | Menambahkan Kendaraan ke Jalur | Operator Simulasi | `<<extend>>` UC-05 (jika kendaraan darurat) | Operator memasukkan kendaraan reguler atau darurat ke jalur tertentu. |
| **UC-03** | Menjalankan Siklus Lampu Lalu Lintas Adaptif | Operator Simulasi, Sensor Lalu Lintas | `<<include>>` UC-04 | Sistem menjalankan simulasi per *tick*, mengeluarkan kendaraan pada jalur `GREEN`, dan memutar fase lampu. |
| **UC-04** | Menghitung Durasi Lampu Hijau Adaptif | Sensor Lalu Lintas | di-`<<include>>` oleh UC-03 | Sistem membaca antrean dan total bobot PCU jalur untuk menentukan durasi lampu `GREEN`. |
| **UC-05** | Menangani Interupsi Prioritas Kendaraan Darurat | Sensor Lalu Lintas, Sistem Pelaporan & Log | `<<extend>>` UC-03 | Sistem menginterupsi fase normal secara aman (`YELLOW` → `RED`) dan memprioritaskan jalur kendaraan darurat. |
| **UC-06** | Melihat Status & Log Simulasi | Operator Simulasi, Sistem Pelaporan & Log | — | Operator melihat kondisi lampu tiap jalur, jumlah antrean, log kejadian, dan statistik performa. |

---

### 2.2 Tiga Use Case Scenario Lengkap

#### Scenario 1 — UC-03: Menjalankan Siklus Lampu Lalu Lintas Adaptif
- **Nama Use Case:** Menjalankan Siklus Lampu Lalu Lintas Adaptif
- **Aktor:** Operator Simulasi (Primary), Sensor Lalu Lintas (Secondary), Sistem Pelaporan & Log (Secondary)
- **Pre-condition:**
  1. Konfigurasi simulasi telah valid dan objek `Intersection` beserta 4 `Lane` telah terinisialisasi.
  2. Minimal satu jalur memiliki kendaraan di dalam antrean.
- **Main Flow:**
  1. Operator menjalankan perintah untuk memproses *tick* simulasi (`step()` atau `start()`).
  2. Sistem (`TrafficSimulator`) meneruskan perintah ke `Intersection` untuk mengeksekusi satu *tick*.
  3. `Intersection` memeriksa apakah terdapat kendaraan darurat aktif (hasil: tidak ada).
  4. `Intersection` memproses jalur yang sedang aktif (`GREEN`): mengurangi sisa waktu lampu (`remainingTime`) sebanyak 1 detik dan mengeluarkan kendaraan terdepan dari antrean (`dequeue`) jika waktu melintasnya terpenuhi.
  5. Ketika `remainingTime` lampu `GREEN` mencapai 0, `Intersection` mengubah lampu jalur aktif menjadi `YELLOW` selama 3 detik dan mencatatnya ke `SimulationLogger`.
  6. Ketika fase `YELLOW` mencapai 0, `Intersection` mengubah lampu jalur tersebut menjadi `RED` dan berpindah ke jalur giliran berikutnya.
  7. Sistem membaca panjang antrean dan bobot PCU jalur baru, lalu memanggil `AdaptiveTimingStrategy` (**UC-04**) untuk menghitung durasi lampu `GREEN` adaptif.
  8. `Intersection` mengubah lampu jalur baru menjadi `GREEN` dengan durasi hasil perhitungan, lalu mencatat log perubahan fase.
- **Alternative / Exception Flow:**
  - **Alt-1 (Pada langkah 3 — Kendaraan Darurat Terdeteksi):** Jika terdapat `EmergencyVehicle` aktif di jalur lain, alur dialihkan ke **UC-05: Menangani Interupsi Prioritas Kendaraan Darurat**.
  - **Alt-2 (Pada langkah 7 — Jalur Berikutnya Kosong):** Jika jalur giliran berikutnya tidak memiliki antrean (`queueLength == 0`), sistem memberikan durasi minimum (`minGreenTime`) atau melompati ke jalur berikutnya yang memiliki antrean.
- **Post-condition:**
  1. Waktu simulasi (`currentTick`) bertambah 1 detik.
  2. Status lampu, sisa waktu, dan isi antrean pada jalur terkait telah diperbarui.
  3. Setiap perubahan fase dan pelepasan kendaraan tercatat di `SimulationLogger`.

---

#### Scenario 2 — UC-05: Menangani Interupsi Prioritas Kendaraan Darurat
- **Nama Use Case:** Menangani Interupsi Prioritas Kendaraan Darurat
- **Aktor:** Sensor Lalu Lintas (Primary), Sistem Pelaporan & Log (Secondary)
- **Pre-condition:**
  1. Simulasi sedang berjalan pada mode normal.
  2. Sebuah jalur (misal `NORTH`) sedang dalam status `GREEN`.
  3. Sebuah `EmergencyVehicle` (misal Ambulans, `sirenActive == true`) baru masuk ke jalur lain yang sedang `RED` (misal `EAST`).
- **Main Flow:**
  1. Pada awal *tick*, `Intersection` memindai seluruh `Lane` untuk mencari keberadaan `EmergencyVehicle` dengan sirene aktif.
  2. Sistem mendeteksi `EmergencyVehicle` di jalur `EAST` yang berstatus `RED`.
  3. Sistem mengaktifkan flag `emergencyMode = true` dan mencatat kejadian interupsi ke `SimulationLogger`.
  4. Karena jalur `NORTH` sedang `GREEN`, sistem memaksa `TrafficLight` pada `NORTH` segera beralih ke `YELLOW` (3 detik) demi keamanan persimpangan.
  5. Sistem melanjutkan *tick* hingga fase `YELLOW` pada `NORTH` selesai dan berubah menjadi `RED`.
  6. Sistem segera mengubah lampu `EAST` menjadi `GREEN` dengan durasi prioritas hingga kendaraan darurat (dan kendaraan di depannya dalam antrean) selesai melintas keluar dari persimpangan.
  7. Setelah `EAST.hasEmergencyVehicle()` bernilai `false`, sistem menonaktifkan `emergencyMode`, mengembalikan transisi `YELLOW` → `RED`, lalu melanjutkan siklus adaptif normal.
- **Alternative / Exception Flow:**
  - **Alt-1 (Pada langkah 2 — Kendaraan Darurat Berada di Jalur yang Sudah `GREEN`):** Sistem tidak perlu memotong jalur lain; sistem cukup memastikan `remainingTime` pada jalur `GREEN` cukup agar kendaraan darurat dapat melintas tanpa terpotong lampu `YELLOW`.
  - **Alt-2 (Pada langkah 2 — Lebih dari Satu Jalur Memiliki Kendaraan Darurat):** Sistem membandingkan `urgencyLevel` tertinggi dari kendaraan darurat di tiap jalur; jika sama, dipilih jalur dengan kendaraan darurat yang datang lebih awal (`arrivalTime` terkecil). Jalur darurat kedua akan diproses segera setelah jalur darurat pertama selesai.
- **Post-condition:**
  1. Kendaraan darurat berhasil melintasi persimpangan dengan aman tanpa melanggar aturan *mutual exclusion* lampu.
  2. Sistem kembali beroperasi pada mode adaptif normal dan seluruh kronologi interupsi tersimpan di log.

---

#### Scenario 3 — UC-02: Menambahkan Kendaraan ke Jalur & Validasi Kapasitas
- **Nama Use Case:** Menambahkan Kendaraan ke Jalur
- **Aktor:** Operator Simulasi (Primary), Sistem Pelaporan & Log (Secondary)
- **Pre-condition:**
  1. Simulasi sudah diinisialisasi dan jalur tujuan (`Direction`) tersedia di `Intersection`.
- **Main Flow:**
  1. Operator memilih jalur tujuan (`NORTH`, `SOUTH`, `EAST`, atau `WEST`) serta jenis kendaraan (Reguler atau Darurat) beserta atributnya.
  2. `TrafficSimulator` membuat objek `RegularVehicle` atau `EmergencyVehicle` dengan mencatat `arrivalTime = currentTick`.
  3. `TrafficSimulator` meneruskan objek `Vehicle` ke `Intersection.addVehicle(direction, vehicle)`.
  4. `Intersection` menemukan objek `Lane` sesuai `direction` dan memanggil `lane.enqueueVehicle(vehicle)`.
  5. `Lane` memeriksa kapasitas: jumlah kendaraan saat ini < `maxCapacity`.
  6. `Lane` memasukkan kendaraan ke `Queue<Vehicle>` dan mencatat peristiwa penambahan kendaraan ke `SimulationLogger`.
- **Alternative / Exception Flow:**
  - **Exc-1 (Pada langkah 5 — Antrean Jalur Penuh):** Jika `vehicleQueue.size() >= maxCapacity`, `Lane` menolak penambahan kendaraan dan melempar **`LaneCapacityExceededException`** berisi informasi nama jalur dan batas kapasitasnya. `TrafficSimulator` menangkap exception tersebut, mencatat peringatan ke `SimulationLogger`, dan menampilkan pesan kesalahan ke operator tanpa menghentikan simulasi.
  - **Exc-2 (Pada langkah 1/4 — Jalur atau Data Kendaraan Tidak Valid):** Jika `direction == null` atau `vehicle == null`, sistem melempar `IllegalArgumentException` dan mencatatnya ke log.
- **Post-condition:**
  - **Sukses:** Jumlah kendaraan pada jalur bertambah 1 dan kendaraan berada di posisi belakang antrean (`Queue`).
  - **Gagal (Exception):** Isi antrean tidak berubah, simulasi tetap berjalan stabil, dan log mencatat kegagalan penambahan kendaraan.

---

## 3. OOD — Rancangan Kelas

Sistem dirancang menggunakan **10 kelas inti**, **1 interface**, **2 enum**, dan **2 custom exception** (total 15 tipe Java) yang saling terhubung secara modular.

> **Keterangan Simbol Visibility UML:**  
> `-` = `private` | `#` = `protected` | `+` = `public`

---

### 3.1 Enum & Interface

#### 1. Enum `LightState`
Merepresentasikan status warna lampu lalu lintas.
- **Nilai Enum:** `RED`, `YELLOW`, `GREEN`

#### 2. Enum `Direction`
Merepresentasikan empat arah jalur pada persimpangan.
- **Nilai Enum:** `NORTH`, `SOUTH`, `EAST`, `WEST`

#### 3. Interface `AdaptiveTimingStrategy` *(Abstraction)*
Kontrak strategi perhitungan durasi lampu hijau adaptif sehingga algoritma mudah diganti atau diperluas tanpa mengubah `Intersection`.
- **Method:**
  - `+ calculateGreenDuration(lane: Lane): int`

---

### 3.2 Kelas-Kelas Inti (Minimal 7 Kelas — Didesain 10 Kelas)

#### 4. Abstract Class `Vehicle` *(Abstraction & Parent Class)*
Representasi abstrak dari seluruh jenis kendaraan yang melintas di persimpangan.
- **Atribut:**
  - `# vehicleId: String`
  - `# vehicleType: String`
  - `# arrivalTime: int`
  - `# pcuWeight: double`
- **Constructor:**
  - `+ Vehicle(vehicleId: String, vehicleType: String, arrivalTime: int, pcuWeight: double)`
- **Method:**
  - `+ getVehicleId(): String`
  - `+ getVehicleType(): String`
  - `+ getArrivalTime(): int`
  - `+ getPcuWeight(): double`
  - `+ {abstract} isEmergency(): boolean`
  - `+ {abstract} getPriorityLevel(): int`
  - `+ {abstract} getPassTime(): int`
  - `+ toString(): String`

#### 5. Class `RegularVehicle extends Vehicle` *(Inheritance & Polymorphism)*
Representasi kendaraan umum (Mobil, Motor, Truk) tanpa hak interupsi darurat.
- **Atribut:**
  - `- category: String` *(contoh: `"CAR"`, `"MOTORCYCLE"`, `"TRUCK"`)*
- **Constructor:**
  - `+ RegularVehicle(vehicleId: String, category: String, arrivalTime: int)` *(otomatis menentukan `pcuWeight`: Motor=0.5, Mobil=1.0, Truk=2.0)*
- **Method:**
  - `+ getCategory(): String`
  - `+ isEmergency(): boolean` *(override → mengembalikan `false`)*
  - `+ getPriorityLevel(): int` *(override → mengembalikan `0`)*
  - `+ getPassTime(): int` *(override → mengembalikan waktu melintas: Motor=1, Mobil=2, Truk=3 detik)*

#### 6. Class `EmergencyVehicle extends Vehicle` *(Inheritance & Polymorphism)*
Representasi kendaraan darurat (Ambulans, Pemadam Kebakaran, Polisi) yang dapat memicu *preemption*.
- **Atribut:**
  - `- emergencyType: String` *(contoh: `"AMBULANCE"`, `"FIRE_TRUCK"`, `"POLICE"`)*
  - `- urgencyLevel: int` *(skala 1–3; 3 = paling kritis)*
  - `- sirenActive: boolean`
- **Constructor:**
  - `+ EmergencyVehicle(vehicleId: String, emergencyType: String, arrivalTime: int, urgencyLevel: int, sirenActive: boolean)`
- **Method:**
  - `+ getEmergencyType(): String`
  - `+ isSirenActive(): boolean`
  - `+ setSirenActive(active: boolean): void`
  - `+ isEmergency(): boolean` *(override → mengembalikan `sirenActive`)*
  - `+ getPriorityLevel(): int` *(override → mengembalikan `urgencyLevel` jika sirene aktif, selain itu `0`)*
  - `+ getPassTime(): int` *(override → mengembalikan `1` detik karena diprioritaskan melintas cepat)*

#### 7. Class `TrafficLight` *(Encapsulation)*
Mengelola status warna lampu dan hitung mundur waktu pada satu jalur.
- **Atribut:**
  - `- state: LightState`
  - `- remainingTime: int`
  - `- yellowDuration: int`
- **Constructor:**
  - `+ TrafficLight(yellowDuration: int)` *(default status awal `LightState.RED`, `remainingTime = 0`)*
- **Method:**
  - `+ getState(): LightState`
  - `+ getRemainingTime(): int`
  - `+ getYellowDuration(): int`
  - `+ setGreen(duration: int): void`
  - `+ setYellow(): void`
  - `+ setRed(): void`
  - `+ extendGreen(extraSeconds: int): void`
  - `+ tick(): void` *(mengurangi `remainingTime` sebesar 1 jika > 0)*
  - `+ isExpired(): boolean` *(mengembalikan `remainingTime <= 0`)*

#### 8. Class `Lane` *(Collection `Queue`, Composition, Aggregation)*
Merepresentasikan satu jalur pada persimpangan beserta lampu lalu lintas dan antrean kendaraannya.
- **Atribut:**
  - `- direction: Direction`
  - `- maxCapacity: int`
  - `- trafficLight: TrafficLight` *(Composition)*
  - `- vehicleQueue: Queue<Vehicle>` *(Aggregation; implementasi `LinkedList<Vehicle>`)*
  - `- currentPassProgress: int` *(pelacak waktu kendaraan terdepan sedang melintas)*
  - `- totalPassedVehicles: int`
- **Constructor:**
  - `+ Lane(direction: Direction, maxCapacity: int, yellowDuration: int)`
- **Method:**
  - `+ getDirection(): Direction`
  - `+ getTrafficLight(): TrafficLight`
  - `+ getMaxCapacity(): int`
  - `+ getQueueLength(): int`
  - `+ getTotalPassedVehicles(): int`
  - `+ enqueueVehicle(vehicle: Vehicle): void throws LaneCapacityExceededException`
  - `+ dequeueVehicle(): Vehicle`
  - `+ peekFrontVehicle(): Vehicle`
  - `+ calculateDensityWeight(): double` *(menjumlahkan `pcuWeight` seluruh kendaraan di `vehicleQueue`)*
  - `+ hasEmergencyVehicle(): boolean`
  - `+ getHighestPriorityEmergency(): EmergencyVehicle`
  - `+ processGreenTick(currentTick: int): Vehicle` *(memproses pergerakan kendaraan terdepan; mengembalikan `Vehicle` jika selesai melintas)*

#### 9. Class `DensityBasedStrategy implements AdaptiveTimingStrategy` *(Polymorphism)*
Implementasi konkret rumus durasi lampu hijau adaptif berbasis total bobot PCU.
- **Atribut:**
  - `- minGreenTime: int`
  - `- maxGreenTime: int`
  - `- secondsPerPcu: double`
- **Constructor:**
  - `+ DensityBasedStrategy(minGreenTime: int, maxGreenTime: int, secondsPerPcu: double) throws InvalidSimulationConfigException`
- **Method:**
  - `+ calculateGreenDuration(lane: Lane): int` *(implementasi rumus $T_{\text{hijau}} = \text{clamp}(T_{\text{min}} + \lceil \sum w_i \cdot k \rceil, T_{\text{min}}, T_{\text{max}})$)*
  - `+ getMinGreenTime(): int`
  - `+ getMaxGreenTime(): int`
  - `+ getSecondsPerPcu(): double`

#### 10. Class `Intersection` *(Collection `List`, Composition, Association)*
Koordinator inti persimpangan yang mengatur 4 jalur, giliran fase lampu, aturan keselamatan, dan interupsi kendaraan darurat.
- **Atribut:**
  - `- lanes: List<Lane>` *(Composition; implementasi `ArrayList<Lane>` berisi 4 jalur)*
  - `- timingStrategy: AdaptiveTimingStrategy` *(Association)*
  - `- activeLaneIndex: int`
  - `- emergencyMode: boolean`
  - `- emergencyTargetIndex: int`
  - `- pendingPreemption: boolean`
  - `- totalWaitingTime: int`
  - `- totalVehiclesCleared: int`
- **Constructor:**
  - `+ Intersection(maxCapacityPerLane: int, yellowDuration: int, strategy: AdaptiveTimingStrategy) throws InvalidSimulationConfigException`
- **Method:**
  - `+ getLanes(): List<Lane>`
  - `+ getLaneByDirection(direction: Direction): Lane`
  - `+ getActiveLane(): Lane`
  - `+ isEmergencyMode(): boolean`
  - `+ addVehicle(direction: Direction, vehicle: Vehicle): void throws LaneCapacityExceededException`
  - `+ stepTick(currentTick: int, logger: SimulationLogger): void`
  - `- detectEmergencyLaneIndex(): int`
  - `- handleEmergencyPreemption(currentTick: int, logger: SimulationLogger): void`
  - `- switchToNextNormalLane(currentTick: int, logger: SimulationLogger): void`
  - `+ getAverageWaitingTime(): double`
  - `+ getTotalVehiclesCleared(): int`

#### 11. Class `SimulationLogger` *(Collection `List`)*
Mencatat kronologi kejadian simulasi dan menghasilkan ringkasan laporan.
- **Atribut:**
  - `- logs: List<String>` *(implementasi `ArrayList<String>`)*
- **Constructor:**
  - `+ SimulationLogger()`
- **Method:**
  - `+ logEvent(tick: int, message: String): void`
  - `+ logWarning(tick: int, message: String): void`
  - `+ logEmergency(tick: int, message: String): void`
  - `+ getLogs(): List<String>`
  - `+ printSummary(intersection: Intersection): void`

#### 12. Class `TrafficSimulator` *(Facade / Controller)*
Titik masuk pengendalian simulasi yang menghubungkan operator dengan `Intersection` dan `SimulationLogger`.
- **Atribut:**
  - `- intersection: Intersection`
  - `- logger: SimulationLogger`
  - `- currentTick: int`
  - `- running: boolean`
- **Constructor:**
  - `+ TrafficSimulator(minGreen: int, maxGreen: int, yellowDuration: int, secondsPerPcu: double, maxCapacity: int) throws InvalidSimulationConfigException`
- **Method:**
  - `+ startSimulation(totalTicks: int): void`
  - `+ step(): void`
  - `+ stop(): void`
  - `+ addRegularVehicle(direction: Direction, id: String, category: String): void`
  - `+ addEmergencyVehicle(direction: Direction, id: String, emergencyType: String, urgencyLevel: int): void`
  - `+ printCurrentStatus(): void`
  - `+ printFinalReport(): void`

---

### 3.3 Custom Exceptions *(Exception Handling — 2 Custom Exception)*

#### 13. Class `LaneCapacityExceededException extends Exception`
- **Atribut:**
  - `- direction: Direction`
  - `- maxCapacity: int`
- **Constructor:**
  - `+ LaneCapacityExceededException(direction: Direction, maxCapacity: int)`
- **Kegunaan:** Dilempar oleh `Lane.enqueueVehicle(Vehicle)` saat antrean sudah penuh (`vehicleQueue.size() >= maxCapacity`).

#### 14. Class `InvalidSimulationConfigException extends Exception`
- **Atribut:**
  - `- invalidParameter: String`
- **Constructor:**
  - `+ InvalidSimulationConfigException(invalidParameter: String, message: String)`
- **Kegunaan:** Dilempar saat validasi konstruktor `DensityBasedStrategy` atau `Intersection` menemukan parameter konfigurasi yang melanggar aturan bisnis (misalnya `minGreenTime <= 0`, `maxGreenTime < minGreenTime`, `yellowDuration <= 0`, atau `maxCapacity <= 0`).

---

### 3.4 Ringkasan Penerapan Prinsip OOP, Relasi, Collection, & Exception

| Aspek OOD | Penerapan Eksplisit dalam Rancangan |
| :--- | :--- |
| **Encapsulation** | Seluruh atribut kelas menggunakan visibility `private` (`-`) atau `protected` (`#`). Perubahan status lampu hanya boleh dilakukan melalui method `TrafficLight` (`setGreen`, `setYellow`, `setRed`), dan penambahan antrean hanya melalui `Lane.enqueueVehicle()` yang melakukan validasi kapasitas. |
| **Inheritance** | `RegularVehicle` dan `EmergencyVehicle` mewarisi atribut dan perilaku umum dari `Vehicle`. `LaneCapacityExceededException` dan `InvalidSimulationConfigException` mewarisi `java.lang.Exception`. |
| **Polymorphism** | 1. **Subtype Polymorphism pada `Vehicle`:** `Lane` menyimpan `Queue<Vehicle>`, sehingga dapat menampung `RegularVehicle` dan `EmergencyVehicle` sekaligus. Pemanggilan `v.isEmergency()`, `v.getPriorityLevel()`, dan `v.getPassTime()` dieksekusi sesuai tipe objek sebenarnya saat runtime.<br>2. **Strategy Polymorphism pada `AdaptiveTimingStrategy`:** `Intersection` hanya bergantung pada interface `AdaptiveTimingStrategy`, sehingga strategi perhitungan durasi (misal `DensityBasedStrategy` atau strategi baru di masa depan) dapat diganti secara dinamis. |
| **Abstraction** | `abstract class Vehicle` menyembunyikan detail spesifik jenis kendaraan dengan mendefinisikan method abstrak (`isEmergency`, `getPriorityLevel`, `getPassTime`). `interface AdaptiveTimingStrategy` mengabstraksikan algoritma perhitungan durasi hijau. |
| **Composition (`◆──`)** | - `Intersection` ◆── `Lane` (1 ke 4): Jalur adalah bagian tak terpisahkan dari persimpangan.<br>- `Lane` ◆── `TrafficLight` (1 ke 1): Setiap jalur memiliki dan mengelola siklus hidup lampu lalu lintasnya sendiri. |
| **Aggregation (`◇──`)** | - `Lane` ◇── `Vehicle` (1 ke 0..*): Kendaraan hanya mengantre sementara di jalur; saat keluar (`dequeue`), objek `Vehicle` tetap dapat eksis (misal untuk pencatatan statistik) tanpa bergantung pada siklus hidup `Lane`. |
| **Association (`──>`)** | - `Intersection` ──> `AdaptiveTimingStrategy` (menggunakan strategi untuk menghitung durasi).<br>- `TrafficSimulator` ──> `Intersection` & `SimulationLogger` (mengoordinasikan jalannya simulasi dan pencatatan). |
| **Collection** | - `Queue<Vehicle>` (`LinkedList<Vehicle>`) di kelas `Lane` untuk menjamin antrean kendaraan bersifat FIFO.<br>- `List<Lane>` (`ArrayList<Lane>`) di kelas `Intersection` untuk mengelola keempat jalur secara terurut.<br>- `List<String>` (`ArrayList<String>`) di kelas `SimulationLogger` untuk menyimpan riwayat log. |
| **Exception Handling** | - `LaneCapacityExceededException` dilempar oleh `Lane.enqueueVehicle()`, diteruskan (`throws`) oleh `Intersection.addVehicle()`, dan ditangkap (`try-catch`) di `TrafficSimulator.addRegularVehicle()` / `addEmergencyVehicle()`.<br>- `InvalidSimulationConfigException` dilempar saat inisialisasi strategi/persimpangan yang tidak valid dan ditangkap di level pemanggil (`Main` / `TrafficSimulator`). |

---

## 4. OOD — Alur Interaksi

Bagian ini disusun sebagai panduan langkah-per-langkah agar sangat mudah digambar ulang menjadi diagram UML di **Draw.io** atau **StarUML**.

### 4.1 Tiga Sequence Diagram

#### Sequence Diagram 1: Siklus Pergantian Lampu & Perhitungan Durasi Hijau Adaptif
- **Aktor / Lifeline (kiri ke kanan):** `Operator` | `simulator: TrafficSimulator` | `intersection: Intersection` | `activeLane: Lane` | `nextLane: Lane` | `strategy: AdaptiveTimingStrategy` | `light: TrafficLight` | `logger: SimulationLogger`
- **Urutan Pesan:**
  1. `Operator` → `simulator`: `step()`
  2. `simulator` → `intersection`: `stepTick(currentTick, logger)`
  3. `intersection` → `intersection` *(self-call)*: `detectEmergencyLaneIndex()` → return `-1` *(tidak ada darurat)*
  4. `intersection` → `activeLane`: `getTrafficLight()` → return `light`
  5. `intersection` → `light`: `tick()`
  6. **[Fragment `alt`: `light.getState() == GREEN` dan `!light.isExpired()`]**
     - `intersection` → `activeLane`: `processGreenTick(currentTick)` → return `passedVehicle`
     - `intersection` → `logger`: `logEvent(currentTick, "Kendaraan melintas")`
  7. **[Fragment `else if`: `light.getState() == GREEN` dan `light.isExpired()`]**
     - `intersection` → `light`: `setYellow()`
     - `intersection` → `logger`: `logEvent(currentTick, "Transisi GREEN -> YELLOW")`
  8. **[Fragment `else if`: `light.getState() == YELLOW` dan `light.isExpired()`]**
     - `intersection` → `light`: `setRed()`
     - `intersection` → `intersection` *(self-call)*: `switchToNextNormalLane(currentTick, logger)`
     - `intersection` → `strategy`: `calculateGreenDuration(nextLane)`
     - `strategy` → `nextLane`: `calculateDensityWeight()` → return `totalPcu`
     - `strategy` --→ `intersection`: return `greenDuration`
     - `intersection` → `nextLane`: `getTrafficLight().setGreen(greenDuration)`
     - `intersection` → `logger`: `logEvent(currentTick, "Jalur baru GREEN selama " + greenDuration + "s")`

---

#### Sequence Diagram 2: Interupsi Prioritas Kendaraan Darurat (*Emergency Preemption*)
- **Aktor / Lifeline (kiri ke kanan):** `simulator: TrafficSimulator` | `intersection: Intersection` | `emergencyLane: Lane` | `activeLane: Lane` | `activeLight: TrafficLight` | `emergencyLight: TrafficLight` | `logger: SimulationLogger`
- **Urutan Pesan:**
  1. `simulator` → `intersection`: `stepTick(currentTick, logger)`
  2. `intersection` → `intersection` *(self-call)*: `detectEmergencyLaneIndex()`
  3. **[Fragment `loop`: untuk setiap `lane` di `lanes`]**
     - `intersection` → `emergencyLane`: `hasEmergencyVehicle()` → return `true`
     - `intersection` → `emergencyLane`: `getHighestPriorityEmergency()` → return `emergencyVehicle`
  4. `intersection` → `intersection` *(self-call)*: `handleEmergencyPreemption(currentTick, logger)`
  5. **[Fragment `alt`: `emergencyLane == activeLane` (jalur darurat sudah `GREEN`)]**
     - `intersection` → `emergencyLight`: `extendGreen(extraSeconds)` *(jika sisa waktu tidak cukup)*
     - `intersection` → `logger`: `logEmergency(currentTick, "Perpanjang GREEN untuk kendaraan darurat")`
  6. **[Fragment `else`: `emergencyLane != activeLane` (jalur lain sedang `GREEN`)]**
     - `intersection` → `activeLane`: `getTrafficLight()` → return `activeLight`
     - **[Fragment `alt`: `activeLight.getState() == GREEN`]**
       - `intersection` → `activeLight`: `setYellow()` *(transisi aman 3 detik)*
       - `intersection` → `logger`: `logEmergency(currentTick, "Preemption: jalur aktif dipaksa YELLOW")`
     - **[Fragment `else if`: `activeLight.getState() == YELLOW` dan `activeLight.isExpired()`]**
       - `intersection` → `activeLight`: `setRed()`
       - `intersection` → `emergencyLane`: `getTrafficLight()` → return `emergencyLight`
       - `intersection` → `emergencyLight`: `setGreen(priorityDuration)`
       - `intersection` → `logger`: `logEmergency(currentTick, "Jalur darurat diaktifkan GREEN")`

---

#### Sequence Diagram 3: Penambahan Kendaraan & Penanganan `LaneCapacityExceededException`
- **Aktor / Lifeline (kiri ke kanan):** `Operator` | `simulator: TrafficSimulator` | `intersection: Intersection` | `targetLane: Lane` | `logger: SimulationLogger`
- **Urutan Pesan:**
  1. `Operator` → `simulator`: `addRegularVehicle(direction, id, category)`
  2. `simulator` → `simulator` *(create)*: `new RegularVehicle(id, category, currentTick)` → return `vehicle`
  3. `simulator` → `intersection`: `addVehicle(direction, vehicle)`
  4. `intersection` → `intersection` *(self-call)*: `getLaneByDirection(direction)` → return `targetLane`
  5. `intersection` → `targetLane`: `enqueueVehicle(vehicle)`
  6. **[Fragment `alt`: `vehicleQueue.size() < maxCapacity` (Sukses)]**
     - `targetLane` → `targetLane`: `vehicleQueue.offer(vehicle)`
     - `targetLane` --→ `intersection`: return `void`
     - `intersection` --→ `simulator`: return `void`
     - `simulator` → `logger`: `logEvent(currentTick, "Kendaraan ditambahkan ke " + direction)`
  7. **[Fragment `else`: `vehicleQueue.size() >= maxCapacity` (Exception)]**
     - `targetLane` --→ `intersection`: `<<throw>> LaneCapacityExceededException`
     - `intersection` --→ `simulator`: `<<propagate>> LaneCapacityExceededException`
     - `simulator` → `logger`: `logWarning(currentTick, "Gagal: kapasitas jalur " + direction + " penuh")`
     - `simulator` --→ `Operator`: tampilkan pesan peringatan kapasitas penuh

---

### 4.2 Dua Activity Diagram

#### Activity Diagram 1: Alur Utama Satu Siklus (*Tick*) Simulasi Lalu Lintas Adaptif
- **Swimlane (Opsional):** `TrafficSimulator` | `Intersection & Lane` | `AdaptiveTimingStrategy`
- **Langkah Alur:**
  1. **(Start Node)** → Mulai satu *tick* simulasi (`currentTick++`).
  2. **[Action]** Pindai seluruh 4 jalur untuk mendeteksi kendaraan darurat (`sirenActive == true`).
  3. **[Decision]** *Apakah ada kendaraan darurat terdeteksi?*
     - **`[Ya]`** → Jalankan sub-proses **Penanganan Interupsi Darurat (Activity Diagram 2)** → lanjut ke langkah 11.
     - **`[Tidak]`** → Lanjut ke mode normal (langkah 4).
  4. **[Action]** Kurangi `remainingTime` lampu pada jalur aktif sebanyak 1 detik.
  5. **[Decision]** *Apa status lampu jalur aktif saat ini?*
     - **`[GREEN]`**:
       - **[Decision]** *Apakah masih ada kendaraan di antrean jalur aktif?*
         - **`[Ya]`** → Proses pergerakan kendaraan terdepan (`dequeue` jika `passTime` terpenuhi) & perbarui statistik waktu tunggu.
         - **`[Tidak]`** → Tidak ada kendaraan melintas.
       - **[Decision]** *Apakah `remainingTime == 0`?*
         - **`[Ya]`** → Ubah lampu jalur aktif ke `YELLOW` (3 detik) → lanjut ke langkah 11.
         - **`[Tidak]`** → Pertahankan `GREEN` → lanjut ke langkah 11.
     - **`[YELLOW]`**:
       - **[Decision]** *Apakah `remainingTime == 0`?*
         - **`[Tidak]`** → Pertahankan `YELLOW` → lanjut ke langkah 11.
         - **`[Ya]`** → Ubah lampu jalur aktif ke `RED` → lanjut ke langkah 6.
  6. **[Action]** Pilih jalur giliran berikutnya (`(activeLaneIndex + 1) % 4`).
  7. **[Action]** Hitung total bobot kepadatan PCU (`calculateDensityWeight()`) pada jalur berikutnya.
  8. **[Action]** Hitung durasi hijau adaptif melalui `AdaptiveTimingStrategy`: $T_{\text{hijau}} = \text{clamp}(T_{\text{min}} + \lceil \text{PCU} \times k \rceil, T_{\text{min}}, T_{\text{max}})$.
  9. **[Action]** Ubah lampu jalur berikutnya menjadi `GREEN` dengan durasi $T_{\text{hijau}}$.
  10. **[Action]** Perbarui `activeLaneIndex` ke jalur baru.
  11. **[Action]** Catat status dan peristiwa *tick* ke `SimulationLogger`.
  12. **(End Node)** → Selesai satu *tick* simulasi.

---

#### Activity Diagram 2: Alur Deteksi, Interupsi, & Pemulihan Prioritas Kendaraan Darurat
- **Swimlane (Opsional):** `Intersection` | `Active Lane (Normal)` | `Emergency Lane`
- **Langkah Alur:**
  1. **(Start Node)** → Kendaraan darurat terdeteksi di persimpangan.
  2. **[Action]** Bandingkan seluruh jalur yang memiliki `EmergencyVehicle` aktif; pilih jalur dengan `urgencyLevel` tertinggi (jika seri, pilih `arrivalTime` paling awal).
  3. **[Decision]** *Apakah jalur darurat adalah jalur yang sedang aktif (`GREEN`)?*
     - **`[Ya]`**:
       - **[Action]** Periksa sisa waktu `GREEN`; jika kurang dari waktu melintas antrean hingga kendaraan darurat, perpanjang `remainingTime`.
       - **[Action]** Proses kendaraan melintas di jalur darurat.
       - Lanjut ke langkah 7.
     - **`[Tidak]`**:
       - **[Decision]** *Apakah jalur aktif normal sedang `GREEN`?*
         - **`[Ya]`** → Paksa jalur aktif normal beralih ke `YELLOW` (3 detik) untuk keamanan persimpangan → catat log preemption → **(End Node sementara untuk tick ini)**.
         - **`[Tidak]`** *(berarti sedang `YELLOW`)*:
           - **[Decision]** *Apakah fase `YELLOW` sudah selesai (`remainingTime == 0`)?*
             - **`[Tidak]`** → Kurangi waktu `YELLOW` 1 detik → **(End Node sementara untuk tick ini)**.
             - **`[Ya]`** → Ubah jalur aktif normal menjadi `RED` → lanjut ke langkah 4.
  4. **[Action]** Alihkan `activeLaneIndex` ke jalur darurat.
  5. **[Action]** Ubah lampu jalur darurat menjadi `GREEN` dengan durasi prioritas dan catat log ke `SimulationLogger`.
  6. **[Action]** Proses kendaraan melintas hingga `EmergencyVehicle` keluar dari `Queue`.
  7. **[Decision]** *Apakah masih ada `EmergencyVehicle` aktif di jalur darurat?*
     - **`[Ya]`** → Pertahankan `emergencyMode = true` → **(End Node untuk tick ini)**.
     - **`[Tidak]`** → Nonaktifkan `emergencyMode = false`, transisikan jalur darurat ke `YELLOW` → `RED`, lalu kembalikan kendali ke siklus adaptif normal.
  8. **(End Node)** → Mode darurat selesai.
