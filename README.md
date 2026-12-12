# iqmalr-hris

REST API HRIS multi-tenant untuk tim sales lapangan (Java 21, Spring Boot 3.5, PostgreSQL, Redis). Klien mobile menyusul setelah API stabil.

Saat ini tersedia: auth JWT (login, logout, rate limit), tenant, dan manajemen user per tenant.

## Roadmap

Fase 1 (berurutan): karyawan dan tim, lokasi (kantor dan titik klien), absensi geofence dengan PostGIS, kunjungan sales, laporan minimal. Fase 2: cuti dan izin, foto bukti kunjungan, target vs realisasi, tracker lokasi, deteksi anomali. Klien mobile terbuka untuk kolaborasi.

## Menjalankan dengan Docker

```bash
cp .env.example .env        # isi nilainya (JWT_SECRET min. 32 karakter)
docker compose up -d --build
curl localhost:8080/actuator/health   # {"status":"UP",...}
```

- Super admin pertama dibuat dari `SUPER_ADMIN_USERNAME` / `SUPER_ADMIN_PASSWORD` saat tabel user masih kosong. Tidak ada endpoint register publik.
- Login: `POST /api/v1/auth/login` mengembalikan access token (1 hari) dan refresh token (7 hari). Perpanjang lewat `POST /api/v1/auth/refresh`; saat logout kirim `refreshToken` di body supaya ikut dicabut. Super admin membuat tenant beserta admin pertamanya lewat `POST /api/v1/tenants`; admin tenant membuat user lain lewat `POST /api/v1/users`.
- Swagger UI di `/swagger-ui.html` hanya aktif bila `SWAGGER_ENABLED=true`.
- Port Postgres dan Redis hanya di-bind ke `127.0.0.1`. Data tersimpan di volume `pgdata`. Hentikan: `docker compose stop`.

## Pengembangan

```bash
docker compose up -d postgres redis
./mvnw spring-boot:run     # membaca .env
./mvnw verify              # butuh Docker (Testcontainers)
```

## Kontribusi

Issue dan PR dipersilakan. Baca [`CLAUDE.md`](CLAUDE.md) untuk arsitektur dan aturan multi-tenant sebelum mengubah kode.

## Lisensi

[MIT](LICENSE)
