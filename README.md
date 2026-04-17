# GarageFinder

Aplikasi Android untuk mencari dan memesan tempat parkir (garage) terdekat.

- **Android app**: Java + Volley + RecyclerView + SharedPreferences
- **Backend**: PHP (REST API) + MySQL (XAMPP)
- **Komunikasi**: JSON via Volley

Repo ini berisi dua bagian:

```
GarageFinder/
├── android/      # Android Studio project (Java, package edu.unai.garagefinder)
└── backend/
    ├── api/      # PHP REST API endpoints
    ├── sql/      # Database schema
    └── uploads/  # Folder tujuan image upload (dibuat otomatis)
```

## Sistem Peran

- Semua registrasi dari aplikasi otomatis menjadi `customer`.
- Role `admin` hanya bisa dibuat manual via database (lihat bawah).
- Setelah login, role disimpan di `SharedPreferences` dan menu aplikasi menyesuaikan otomatis.

## Setup Backend (XAMPP)

1. Install XAMPP lalu start **Apache** & **MySQL**.
2. Copy folder `backend/` ke `C:\xampp\htdocs\garagefinder\backend` (atau simlink).
3. Buka phpMyAdmin → Import file `backend/sql/schema.sql` (atau jalankan via MySQL CLI):
   ```bash
   mysql -u root < backend/sql/schema.sql
   ```
4. (Opsional) Ubah kredensial DB di `backend/api/db.php` jika MySQL Anda pakai password/port berbeda.
5. Test endpoint dari browser:
   - `http://localhost/garagefinder/backend/api/locations.php` → harus balas JSON
     `{"success":true,"message":"OK","locations":[]}`
6. Pastikan folder `backend/uploads/` writeable (otomatis dibuat saat upload pertama).

### Membuat Admin Manual

Register dulu akun biasa via aplikasi (misal `admin@example.com`), lalu jalankan di MySQL:
```sql
UPDATE users SET role = 'admin' WHERE email = 'admin@example.com';
```

## Setup Android

1. Buka folder `android/` di **Android Studio** (Giraffe / Hedgehog+). Gradle akan sync otomatis.
2. Edit `android/app/src/main/java/edu/unai/garagefinder/util/Constants.java`:
   ```java
   public static final String BASE_URL = "http://10.0.2.2/garagefinder/";
   ```
   - `10.0.2.2` hanya bekerja dari **emulator** (alias ke `localhost` host).
   - Untuk **device fisik**, ganti dengan IP LAN komputer Anda (misal `http://192.168.1.10/garagefinder/`).
3. Run app di emulator atau device (min SDK 24, target SDK 34).
4. Register → Login → aplikasi akan redirect ke Customer atau Admin home sesuai role.

> Catatan: `usesCleartextTraffic="true"` sudah diset di `AndroidManifest.xml` sehingga HTTP polos ke XAMPP lokal diizinkan.

## Endpoints API

Semua respons dalam format JSON: `{"success": bool, "message": string, ...}`.

| Method | URL                      | Body/Query                                                                 | Keterangan |
|--------|--------------------------|----------------------------------------------------------------------------|------------|
| POST   | `register.php`           | `{email, password, full_name, phone}`                                      | Registrasi customer (role dipaksa `customer`). Password di-hash server. |
| POST   | `login.php`              | `{email, password}`                                                        | Login; return user + role. |
| GET    | `locations.php`          | `?search=<name>&min_price=<n>&max_price=<n>` atau `?id=<id>`               | List semua atau detail satu. |
| POST   | `locations.php`          | `{name, address, total_slots, price_per_day, description, image_uri}`      | Admin: buat tempat parkir. |
| PUT    | `locations.php`          | `{id, name, address, total_slots, price_per_day, description, image_uri}` | Admin: update. |
| DELETE | `locations.php?id=<id>`  | —                                                                          | Admin: hapus. |
| GET    | `bookings.php`           | `?user_id=<id>` (customer) atau `?all=1` (admin)                           | List booking. |
| POST   | `bookings.php`           | `{user_id, location_id, start_date, end_date, vehicle_plate, vehicle_type}` | Customer: buat booking. `start_date`/`end_date` dalam epoch millis. Slot otomatis berkurang. |
| PUT    | `bookings.php`           | `{id, status}` (`pending`/`confirmed`/`completed`/`cancelled`)             | Admin: update status. |
| DELETE | `bookings.php?id=<id>&user_id=<uid>` | —                                                                | Customer: cancel booking miliknya sendiri (hanya jika masih `pending`). |
| POST   | `upload_image.php`       | `multipart/form-data` field `image`                                        | Upload gambar lokasi. Return `image_uri` relatif yang bisa disimpan. |

## Struktur Database

- `users (id, email UNIQUE, password, full_name, phone, role='customer')`
- `storage_locations (id, name, address, total_slots, available_slots, price_per_day, description, image_uri)`
- `bookings (id, user_id, location_id, start_date, end_date, vehicle_plate, vehicle_type, total_price, status='pending')`

## Fitur Utama

### Customer
- Registrasi & login.
- Lihat daftar tempat parkir (RecyclerView + search + filter harga).
- Lihat detail + booking (pilih tanggal mulai/selesai, jenis kendaraan, plat). Total harga dihitung otomatis.
- Dashboard "My Bookings" dengan status berwarna. Batalkan booking saat masih `pending`.

### Admin
- Kelola tempat parkir: tambah/edit/hapus + foto dari kamera atau galeri.
- Kelola semua booking: confirm atau cancel (hanya booking `pending`).

## Keamanan

- Password di-hash server via `password_hash(PASSWORD_BCRYPT)`.
- Role admin **tidak** bisa dibuat via aplikasi — hanya manual di DB.
- Semua input divalidasi baik di client (Android) maupun server (PHP).
- CORS diizinkan agar bisa ditest lintas origin saat development.

## Troubleshooting

- **Login sukses tapi tidak pernah masuk Admin mode** → pastikan kolom `role` user = `admin` di DB.
- **Android error `CLEARTEXT … not permitted`** → pastikan `android:usesCleartextTraffic="true"` ada di manifest (sudah ada) dan BASE_URL pakai `http://` yang sesuai.
- **Emulator tidak bisa reach XAMPP** → gunakan `http://10.0.2.2/...`, bukan `http://localhost/...`.
- **Device fisik tidak bisa connect** → pastikan HP dan laptop di Wi-Fi yang sama, firewall Windows mengizinkan Apache port 80, dan gunakan IP LAN komputer di BASE_URL.
