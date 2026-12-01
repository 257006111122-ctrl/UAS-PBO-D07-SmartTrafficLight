# D07. Smart Traffic Light Simulator

Proyek Ujian Akhir Semester (UAS) Mata Kuliah **Pemrograman Berorientasi Objek (Java)** — Program Studi Informatika, Fakultas Teknik, Universitas Siliwangi.

Aplikasi simulasi lampu lalu lintas adaptif pada persimpangan empat arah (`NORTH`, `SOUTH`, `EAST`, `WEST`) yang menghitung durasi lampu hijau secara otomatis berdasarkan kepadatan kendaraan (*Passenger Car Unit* / PCU), melewati jalur kosong (*skip empty lane*), serta menerapkan interupsi prioritas kendaraan darurat (*emergency preemption*) dengan tetap menjaga keselamatan persimpangan.

---

## Fitur Utama

- **Durasi Lampu Hijau Adaptif (PCU):** Menghitung durasi hijau secara dinamis berdasarkan bobot kendaraan (`Motor = 0.5`, `Mobil = 1.0`, `Truk = 2.0`, `Darurat = 1.5`) dalam rentang aman `[minGreenTime, maxGreenTime]`.
- **Skip Empty Lane:** Otomatis melewati jalur kosong saat pergantian fase normal (mencatat log `[SKIP]`) dan tetap aman menjalankan durasi minimum tanpa *infinite loop* ketika keempat jalur kosong.
- **Emergency Preemption Aman:** Mendeteksi kendaraan darurat (Ambulans / Pemadam Kebakaran / Polisi) dengan sirene aktif, memaksa jalur aktif melalui transisi aman `YELLOW` (3 detik) → `RED`, lalu segera mengaktifkan `GREEN` pada jalur darurat.
- **Penanganan Exception:** Menggunakan *custom exception* (`LaneCapacityExceededException` dan `InvalidSimulationConfigException`) agar aplikasi tidak *crash* saat antrean penuh atau konfigurasi tidak valid.
- **Dual Mode:** Mendukung antarmuka grafis interaktif berbasis **Java Swing (`Graphics2D`)** serta mode pengujian otomatis berbasis **Konsol (`--console`)**.

---

## Struktur Proyek

```text
UAS-PBO-D07/
├── DOKUMEN_OOA_OOD.md          # Dokumentasi Analisis & Perancangan (OOA/OOD)
├── README.md                   # Panduan proyek & pengujian
└── src/
    ├── Main.java               # Entry point (default GUI, opsi --console)
    ├── exception/              # Custom exceptions
    │   ├── InvalidSimulationConfigException.java
    │   └── LaneCapacityExceededException.java
    ├── model/                  # Entitas domain (Vehicle, Lane, TrafficLight, Enum)
    │   ├── Direction.java
    │   ├── EmergencyVehicle.java
    │   ├── Lane.java
    │   ├── LightState.java
    │   ├── RegularVehicle.java
    │   ├── TrafficLight.java
    │   └── Vehicle.java
    ├── strategy/               # Strategy Pattern untuk durasi adaptif
    │   ├── AdaptiveTimingStrategy.java
    │   └── DensityBasedStrategy.java
    ├── engine/                 # Mesin simulasi, persimpangan, & logger
    │   ├── Intersection.java
    │   ├── SimulationLogger.java
    │   └── TrafficSimulator.java
    └── ui/                     # Antarmuka Grafis Java Swing
        ├── IntersectionPanel.java
        └── SimulatorFrame.java
```

---

## Panduan Menjalankan Aplikasi

### 1. Prasyarat
Pastikan **Java Development Kit (JDK)** (disarankan JDK 17 atau lebih baru) sudah terpasang. Cek melalui PowerShell/Terminal:

```powershell
javac -version
```

### 2. Mengambil Kode dari GitHub
- **Menggunakan Git:**
  ```powershell
  git clone https://github.com/daffadinullah8-beep/UAS-PBO-D07-SmartTrafficLight.git
  cd UAS-PBO-D07-SmartTrafficLight
  ```
- **Tanpa Git (Download ZIP):**
  1. Buka halaman repository GitHub.
  2. Klik tombol hijau **Code** → **Download ZIP**.
  3. Ekstrak file ZIP, lalu buka PowerShell di dalam folder hasil ekstrak (yang berisi folder `src/`).

### 3. Kompilasi & Eksekusi

1. **Kompilasi seluruh kode Java ke folder `out/`:**
   ```powershell
   javac -d out -sourcepath src src\Main.java
   ```

2. **Menjalankan Mode GUI (Java Swing):**
   ```powershell
   java -cp out Main
   ```

3. **Menjalankan Mode Uji Konsol (Otomatis 40 Tick):**
   ```powershell
   java -cp out Main --console
   ```

---

## Panduan Skenario Pengujian (QA & Demo)

Gunakan langkah berikut untuk menguji seluruh fitur utama pada GUI maupun konsol:

1. **Uji Validasi Konfigurasi (`InvalidSimulationConfigException`):**
   - Pada form **Reset Simulasi**, isi `Min Green = 30` dan `Max Green = 10`, lalu klik **Reset Simulasi** → muncul dialog peringatan `JOptionPane`.
   - Uji juga `Max Capacity = 0` → klik **Reset Simulasi** → muncul dialog peringatan.
   - Kembalikan ke nilai bawaan (`10`, `60`, `6`) lalu klik **Reset Simulasi**.

2. **Uji Kapasitas Antrean Penuh (`LaneCapacityExceededException`):**
   - Pilih jalur `NORTH`, klik tombol **+ Mobil** sebanyak **7 kali** (kapasitas default `6`).
   - Penambahan ke-7 akan ditolak dengan dialog peringatan `JOptionPane` dan dicatat pada panel log (`[WARN]`).

3. **Uji Durasi Adaptif PCU & *Skip Empty Lane*:**
   - Klik **Reset Simulasi**.
   - Isi jalur `NORTH` dengan kombinasi Motor, Mobil, dan Truk; **kosongkan jalur `SOUTH`**; isi jalur `EAST` dengan 2 Mobil.
   - Klik **Start Auto-Tick** (1 detik/tick) atau **Step (+1 Tick)**.
   - Amati durasi lampu `GREEN` adaptif pada `NORTH`, lalu saat selesai jalur `SOUTH` otomatis dilewati (`[SKIP]`) langsung menuju `EAST`.

4. **Uji Interupsi Kendaraan Darurat (*Emergency Preemption*):**
   - Saat salah satu jalur sedang berstatus `GREEN`, pilih jalur lain yang sedang `RED`.
   - Klik tombol merah **+ Ambulans (DARURAT)** atau **+ Damkar (DARURAT)**.
   - Klik **Step** / **Start** → amati spanduk merah **EMERGENCY PREEMPTION AKTIF**, jalur aktif dipaksa masuk fase aman `YELLOW` (3 detik) → `RED`, lalu jalur darurat langsung menjadi `GREEN` hingga kendaraan darurat melintas.

5. **Uji Mode Konsol:**
   - Jalankan `java -cp out Main --console` untuk memverifikasi seluruh skenario uji secara otomatis beserta ringkasan statistik akhir (total kendaraan melintas, rata-rata waktu tunggu, dan total entri log).
