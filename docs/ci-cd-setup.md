# CI/CD & phát hành

Hai workflow GitHub Actions:

| Workflow | Khi nào chạy | Làm gì |
|---|---|---|
| [`ci.yml`](../.github/workflows/ci.yml) | Mỗi pull request và push lên `main` | Unit test, Android lint, build debug |
| [`release.yml`](../.github/workflows/release.yml) | Chạy tay (Actions → Release → Run workflow) | Test, build APK + AAB đã ký, tạo tag + GitHub Release, tuỳ chọn đẩy AAB lên Google Play |

> ⚠️ Không bao giờ ghi mật khẩu keystore vào code, tài liệu hay commit. Build chỉ đọc thông tin ký từ biến môi trường (CI) hoặc `keystore.properties` (máy dev, đã gitignore). Thiếu thông tin ký thì bản release vẫn build được nhưng **không ký**, và workflow Release sẽ dừng.

---

## 1. Tạo keystore mới (bắt buộc làm một lần)

Mật khẩu keystore cũ từng nằm công khai trong repo, nên cần tạo keystore mới trước khi phát hành thật:

```powershell
& "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -v -keystore navi-noti-upload.jks -alias navi_noti_upload -keyalg RSA -keysize 4096 -validity 10000
```

- Dùng mật khẩu mạnh, lưu trong trình quản lý mật khẩu. Sao lưu file `.jks` ở nơi an toàn ngoài máy (mất file là không cập nhật được app đã cài từ APK).
- Bản APK đã phát hành bằng key cũ **không** cập nhật đè được bằng key mới: người dùng cần gỡ bản cũ rồi cài lại (cài đặt sẽ mất).
- Khi lên Google Play, bật **Play App Signing**: key này trở thành *upload key*, Google giữ key ký app thật. Mất upload key vẫn xin Google đặt lại được.

## 2. Build release trên máy dev

Copy [`keystore.properties.example`](../keystore.properties.example) thành `keystore.properties` ở thư mục gốc rồi điền:

```properties
storeFile=navi-noti-upload.jks
storePassword=...
keyAlias=navi_noti_upload
keyPassword=...
```

```powershell
.\gradlew.bat bundleRelease assembleRelease
```

## 3. Secrets cho GitHub Actions

**Settings → Secrets and variables → Actions → New repository secret**:

| Secret | Giá trị |
|---|---|
| `KEYSTORE_BASE64` | Nội dung file `.jks` mã hoá Base64 (lệnh bên dưới) |
| `KEYSTORE_PASSWORD` | Mật khẩu keystore |
| `KEY_ALIAS` | Alias của key |
| `KEY_PASSWORD` | Mật khẩu key |
| `PLAY_SERVICE_ACCOUNT_JSON` | *(tuỳ chọn)* JSON của service account Google Play, chỉ cần khi đẩy lên Play |

Lấy Base64 và copy thẳng vào clipboard (không tạo file trung gian):

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("navi-noti-upload.jks")) | Set-Clipboard
```

Workflow Release cần quyền ghi để tạo tag: **Settings → Actions → General → Workflow permissions → Read and write permissions**.

## 4. Chạy workflow Release

1. **Actions → Release → Run workflow**.
2. Nhập `version_name` (dạng `X.Y.Z`) và `version_code` (số nguyên, luôn tăng).
3. Tuỳ chọn tick `publish_to_play` và chọn track (`internal` mặc định).

Kết quả:
- GitHub Release `vX.Y.Z` kèm `navi-noti-vX.Y.Z.apk` và file `.sha256`.
- Artifact `mapping-vX.Y.Z` (R8 mapping, giữ 90 ngày) để đọc stack trace bị làm rối.
- Nếu bật `publish_to_play`: AAB được đẩy lên track đã chọn.

## 5. Lên Google Play lần đầu

Các bước cần làm trên Play Console (không tự động hoá được):

1. Tạo app với package `com.dyno.navi_noti`. **Package name không đổi được sau lần upload đầu**, hãy chốt trước.
2. Upload AAB đầu tiên **bằng tay** (Play Developer API chỉ nhận bản cập nhật sau khi app đã tồn tại).
3. Điền **Data safety**: app không thu thập hay chia sẻ dữ liệu ra khỏi thiết bị; log chẩn đoán chỉ được người dùng tự chia sẻ.
4. Dán link **Privacy policy**: `https://github.com/dyno-nexsoft/navi_noti/blob/main/docs/privacy-policy.md` (hoặc bản host riêng).
5. Tài khoản developer cá nhân tạo sau 13/11/2023: chạy **closed testing với ít nhất 12 tester liên tục 14 ngày** trước khi xin quyền production. Nên mời dư tester.
6. Tạo service account (Google Cloud → IAM), cấp quyền *Release manager* cho app trong Play Console, lưu JSON vào secret `PLAY_SERVICE_ACCOUNT_JSON`.

## Quy ước phiên bản

| Loại thay đổi | Ví dụ | versionCode |
|---|---|---|
| Sửa lỗi | 1.0.0 → 1.0.1 | +1 |
| Tính năng nhỏ | 1.0.1 → 1.1.0 | +1 |
| Thay đổi lớn | 1.1.0 → 2.0.0 | +1 |
