# LightTunnel

Aplikasi Android VPN ringan: SSH + payload/proxy, dan Xray.

## Arsitektur

```
aplikasi lain -> TUN (VpnService)
                    |
             hev-socks5-tunnel (C, ringan)
                    |
             SOCKS5 lokal 127.0.0.1
                /            \
        SSH tunnel        Xray core
      (JSch + payload)   (VLESS/Trojan/VMess)
```

## Build APK (GitHub Actions)

Workflow `.github/workflows/android.yml` membuat APK debug arm64 setiap ada push ke `main`.
Bahan yang diunduh otomatis oleh CI:

- `hev-socks5-tunnel` 2.21.0 (submodule ikut di-clone) lewat `scripts/fetch-hev.sh`
- Xray core arm64 lewat `scripts/fetch-xray.sh`, disimpan sebagai `jniLibs/arm64-v8a/libxray.so`

Hasil build ada di halaman Actions, bagian Artifacts (`lighttunnel-arm64-debug`).

## Build lokal

```bash
bash scripts/fetch-hev.sh
bash scripts/fetch-xray.sh
gradle assembleDebug     # atau buka di Android Studio
```

Butuh JDK 17, Android SDK 34, dan NDK 27.0.12077973.

## Cara pakai

**Mode SSH**

- Host, port, username, password server SSH.
- Proxy HTTP (opsional): payload dikirim dulu ke proxy
  (`CONNECT [host]:[port] HTTP/1.1[crlf]Host: [host][crlf][crlf]`).
- Token payload: `[host]`, `[port]`, `[host_port]`, `[crlf]`, `[lf]`.

**Mode Xray**

- Tempel link `vless://`, `trojan://` atau `vmess://`.

## Batasan

- Mode SSH hanya TCP. DNS dipetakan ke TCP lewat `mapdns` hev.
- Aplikasi ini sendiri dikecualikan dari tunnel agar socket SSH/Xray tidak masuk ke TUN.
- Payload hanya untuk proxy HTTP, bukan proxy SOCKS5.
- Password SSH disimpan di SharedPreferences biasa, bukan keystore.
- APK hanya arm64-v8a.
