# Kiến trúc hệ thống Navi Noti

Tài liệu này mô tả chi tiết kiến trúc, luồng xử lý và các quyết định kỹ thuật của ứng dụng **Navi Noti**, giải quyết bài toán hiển thị thông báo điều hướng Google Maps tối ưu cho đồng hồ thông minh.

---

## 1. Mục tiêu & Vấn đề giải quyết

### Vấn đề
- Thông báo điều hướng mặc định của Google Maps trên Android có độ dài văn bản lớn, thông tin phụ nhiều (ước tính thời gian ETA, cự ly tổng, chế độ giao thông).
- Smartwatch (Wear OS, Zepp OS / Amazfit, Garmin, Mi Fitness / Xiaomi Smart Band) có kích thước màn hình nhỏ và giới hạn ký tự hiển thị trên danh sách thông báo.
- Google Maps gửi cập nhật liên tục mỗi khi thay đổi khoảng cách nhỏ, làm đồng hồ rung liên tục gây hao pin và làm người dùng mất tập trung khi đang điều khiển phương tiện.

### Giải pháp của Navi Noti
1. **Làm rõ hành động và đường sắp đi vào**:
   - **Tiêu đề**: Hiển thị hành động kế tiếp ngắn gọn (*Rẽ trái*, *Rẽ phải*, *Đi theo lối ra thứ 2*, *Đã đến nơi*).
   - **Nội dung**: Ghép khoảng cách, hành động và tên đường đích nếu notification cung cấp (*Còn 30 m · Rẽ trái vào Đường Nguyễn Huệ*). Không để tên đường cũ tồn đọng.
2. **Cơ chế rung / thông báo thông minh**:
   - Mọi cập nhật đều đăng lại cùng một notification; chỉ các mốc do `NavigationAlertPolicy` chọn mới rung (mặc định ~100 m, ~30 m và khi đến nơi; rung ở điểm rẽ là tuỳ chọn).
   - Cập nhật giữa các mốc dùng `setSilent(true)` để số liệu trên đồng hồ vẫn đổi mà không rung. Không dùng `setOnlyAlertOnce(true)`: notification luôn đang hiển thị với cùng ID nên cờ này sẽ chặn cả các lần rung ở mốc.
   - Nút "Im lặng chuyến này" trên notification tắt rung tới hết chuyến nhưng vẫn cập nhật nội dung.
3. **Quản lý vòng đời chặt chẽ**:
   - Google Maps gỡ notification dẫn đường thì Navi Noti gỡ luôn notification của mình; tin cảnh báo (tắc đường, ngập…) của Maps không làm kết thúc chuyến.
   - Người dùng vuốt xoá notification khi chuyến vẫn đang chạy thì app đăng lại ở chế độ im lặng.
   - Sau khi nhận "đã đến nơi", các bước Maps gửi muộn bị bỏ qua cho tới khi chuyến kết thúc.

### Cách notification tới đồng hồ
Navi Noti không giao tiếp trực tiếp với đồng hồ. App đăng một notification thường trên điện thoại; ứng dụng đồng hành của đồng hồ (Wear OS, Galaxy Wearable, Zepp, Mi Fitness…) chuyển tiếp nó như mọi notification khác. Vì vậy mọi tuỳ chỉnh (nội dung ngắn, icon mũi tên, thời điểm rung) đều nằm ở notification trên điện thoại.

---

## 2. Sơ đồ kiến trúc

```
[ Google Maps App ]
        │ (Hệ thống Notification Android)
        ▼
[ GoogleMapsNotificationListenerService ] ── resync khi kết nối lại · requestRebind khi bị ngắt
        │
        ├──► [ GoogleMapsNotificationParser ] ◄── [ MapsPhrasebook ] (cụm từ theo ngôn ngữ: VI, EN)
        ├──► [ ManeuverIconReader ] (hướng rẽ từ icon khi text không ghi rõ)
        ├──► [ DiagnosticsLog ] (chỉ khi người dùng bật Chẩn đoán)
        ▼
[ NavigationNotificationManager ] ── NavigationAlertPolicy (quyết định rung)
        │                         ◄── MuteTripReceiver (nút "Im lặng chuyến này")
        ▼
[ Smartwatch (Notification Bridge) ]

[ NaviNotiApp ] ── giữ ──► [ AppContainer ]  (một instance cho mỗi thành phần dưới đây)
                              ├─ PreferencesManager      (cài đặt, StateFlow trong bộ nhớ)
                              ├─ NavigationRepository    (trạng thái chuyến đi, StateFlow)
                              ├─ NavigationNotificationManager
                              ├─ ManeuverIconReader
                              ├─ SampleJourneySimulator
                              └─ DiagnosticsLog

[ MainActivity ] ─► [ MainViewModel ] ─► AppContainer ─► [ HomeScreen (Compose) ]
```

### Quản lý phụ thuộc và vòng đời
- **DI thủ công qua `AppContainer`** (khởi tạo lười trong `NaviNotiApp`). Activity, ViewModel, Service và BroadcastReceiver đều lấy instance qua `context.appContainer`, nên không còn singleton tĩnh hay instance trùng lặp (trước đây simulator và service mỗi bên tạo một notification manager riêng, `PreferencesManager` bị tạo lại mỗi lần post notification). App nhỏ (một màn hình, một service) nên chưa cần Hilt.
- **Luồng xử lý**: mọi thao tác lên notification manager chạy trên main thread (callback của listener, receiver, simulator dùng `Dispatchers.Main`), nên không cần khoá.
- **Tiến trình bị kill giữa chuyến**: notification của app vẫn còn trên đồng hồ nhưng trạng thái trong RAM mất. Khi listener kết nối lại, service đọc `activeNotifications` để khôi phục bước hiện tại, hoặc gỡ notification cũ nếu Maps đã kết thúc chuyến. Cờ "Im lặng chuyến này" được lưu và tự hết hạn sau 12 giờ.
- **Listener bị ngắt** (OEM tắt app nền, người dùng thu hồi quyền): gỡ notification để không giữ chỉ dẫn cũ, rồi `requestRebind`. App cũng gọi `requestRebind` khi mở lên mà thấy đã cấp quyền nhưng listener chưa chạy, và hiển thị cảnh báo nếu tình trạng kéo dài.

## 3. Các thành phần cốt lõi

### A. `GoogleMapsNotificationParser` và `MapsPhrasebook`
- Bóc tách văn bản từ `Notification.EXTRA_TITLE` và `Notification.EXTRA_TEXT`.
- Cụm từ của từng ngôn ngữ (tiền tố hướng dẫn, mẫu lối ra vòng xoay, cụm "đã đến nơi", từ khoá loại thao tác) nằm trong `data/locale/MapsPhrasebook.kt`; parser chỉ chứa logic. Thêm ngôn ngữ = thêm một `MapsLanguage`.
- Hỗ trợ phân tích cả tiếng Việt (*"Rẽ trái vào...", "Đi tiếp trên...", "Đi theo lối ra..."*) và tiếng Anh (*"Turn left onto...", "Continue on...", "Take exit...", "In 500 ft"*).
- Quy đổi mọi đơn vị (m, km, ft, mi) sang mét phục vụ thuật toán cảnh báo rung mốc ~100m, ~30m và điểm rẽ.

### Nhận diện hướng rẽ từ icon (`service/icon`)
- Google Maps (đặc biệt bản Live Update / ProgressStyle trên Android 16) thường chỉ ghi khoảng cách và tên đường bằng chữ; hướng rẽ nằm ở icon mũi tên (progress tracker icon, large icon, small icon trên chip status bar) và `android.shortCriticalText`.
- `ManeuverIconReader` đọc các icon này thành `IconMask`, rồi:
  1. Tra `ManeuverIconMemory`: icon từng xuất hiện cùng hướng rẽ ghi rõ bằng chữ sẽ được ghi nhớ (vân tay 16x16, lưu SharedPreferences). Icon bị gắn với nhiều hướng mâu thuẫn (ví dụ logo Maps) bị bỏ qua.
  2. Nếu chưa nhớ, `ManeuverIconAnalyzer` phân tích hình học: thân mũi tên chạm đáy icon, phần lệch khỏi thân cho biết trái/phải, góc nghiêng phân biệt rẽ thường/chếch/gắt/quay đầu, lỗ tròn khép kín là vòng xoay.
- Thứ tự ưu tiên: hướng rẽ ghi rõ bằng chữ > icon > chữ "đi thẳng"/không rõ.
- Icon mũi tên gốc được chuyển tiếp làm large icon của notification Navi Noti.
- Debug trên máy thật: `adb shell setprop log.tag.NaviNoti DEBUG` để log toàn bộ extras của notification Maps.

### Ranh giới nguồn dữ liệu
- Navi Noti hiện chỉ nhận được nội dung mà Google Maps đưa vào notification thông qua Android `NotificationListenerService`; trường/tên đường có thể thiếu tùy phiên bản Maps, ngôn ngữ và trạng thái điều hướng.
- Google Maps không cung cấp API Android công khai để ứng dụng bên thứ ba đọc tuyến đang điều hướng, điểm đến hoặc danh sách maneuver của phiên Maps hiện tại. Google Maps URLs chủ yếu mở Maps chứ không trả về trạng thái dẫn đường.
- Google Maps Platform Routes API có thể tính một tuyến riêng khi ứng dụng đã có origin/destination, nhưng không thể truy xuất tuyến đang chạy trong Maps. Tích hợp này cần API key, billing, quyền vị trí/đồng ý phù hợp và sẽ là một luồng sản phẩm riêng, không phải cách bổ sung dữ liệu thụ động cho demo hiện tại.
- Nếu cần dữ liệu maneuver đầy đủ và ổn định, hướng thay thế là dùng Navigation SDK để xây dựng trải nghiệm điều hướng trong Navi Noti. SDK này không đọc được phiên điều hướng đang chạy trong ứng dụng Google Maps và đòi hỏi thay đổi kiến trúc, API key/billing cùng việc tuân thủ điều khoản Google.

### B. `NavigationNotificationManager`
- Channel `navi_noti_watch_channel` với `IMPORTANCE_HIGH`, bật rung, `VISIBILITY_PUBLIC`.
- ID cố định (`NOTIFICATION_ID = 1001`) để chỉ duy trì một notification; notification là `ongoing`, category `navigation`, có nút "Im lặng chuyến này" (`MuteTripReceiver`).
- Nội dung do `NotificationFormatter` tạo theo kiểu hiển thị người dùng chọn (`DETAILED`, `ARROW`, `COMPACT`, hoặc `CUSTOM` với mẫu dùng các biến `{arrow} {action} {distance} {street}`) và theo ngôn ngữ app; ETA đặt vào sub text nếu bật "Hiện giờ đến (ETA)".
- Mũi tên gốc của Google Maps được dùng làm large icon. Một cập nhật không cần rung, cùng bước và cùng mũi tên với lần trước thì không đăng lại.
- `restoreNotification` đăng lại im lặng khi người dùng vuốt xoá; `dismissNotification` gỡ notification và reset alert policy khi chuyến kết thúc.

### B2. `NavigationAlertPolicy` và mức rung
- Mỗi chỗ rẽ có các mốc: **FAR** (~100 m), **NEAR** (~30 m), **TURN_POINT** (Maps chuyển sang bước kế tiếp) và **ARRIVAL**. Mỗi mốc chỉ rung một lần; mốc bị tắt hoặc rơi vào khoảng nghỉ vẫn được đánh dấu để không rung bù.
- Dự đoán theo tốc độ: nếu lần cập nhật kế tiếp sẽ vượt qua mốc (xe chạy nhanh, Maps nhảy từ 60 m xuống 0 m) thì rung ngay; quãng dự đoán tối đa 60 m. Maps 26.49 bỏ số mét khi còn ~50 m, nên mất khoảng cách sau khi đã dưới 100 m được coi là mốc NEAR.
- Một cập nhật chạm nhiều mốc chỉ rung một lần. Khoảng nghỉ (`cooldownSeconds`) chỉ chặn FAR và TURN_POINT; NEAR và ARRIVAL luôn rung.
- `turnsOnly`: chỉ rung cho bước có rẽ hoặc đến nơi; bước đi thẳng cập nhật im lặng.
- Mức soạn sẵn (`AlertPreset`): **Ít** (~30 m và đến nơi, nghỉ 15 s), **Cân bằng** (mặc định: ~100 m, ~30 m, đến nơi, nghỉ 8 s), **Đầy đủ** (thêm điểm rẽ, rung cả bước đi thẳng, không nghỉ) và **Tuỳ chỉnh**.
- Policy vẫn chạy khi chuyến đang im lặng để các mốc đã qua không rung bù lúc bật lại.

### C. `SampleJourneySimulator`
- Cung cấp kịch bản 9 bước mẫu từ điểm xuất phát, qua các khúc rẽ, lối ra thứ 2 có tên đường đích, cập nhật cự ly, trạng thái chờ và hoàn thành hành trình.
- Dùng chung notification manager với service (cùng ID, cùng alert policy); chỉ gỡ notification khi chính nó đang chạy để không đụng tới chuyến Maps thật.

### D. Chẩn đoán và fixture
- Khi người dùng bật **Chẩn đoán**, `DiagnosticsLog` giữ tối đa 60 notification Maps gần nhất trong bộ nhớ, kèm kết quả parser. Người dùng tự bấm **Chia sẻ log** để gửi khi báo lỗi.
- Log dùng cùng định dạng với `app/src/test/resources/fixtures/maps_notifications.txt` (`MapsNotificationSample`). Dán log thật vào file fixture, sửa các dòng `expect.*` cho đúng là có test hồi quy; `MapsNotificationFixtureTest` chạy parser qua toàn bộ fixture.

### E. Tuân thủ Google Play
- Trước khi mở cài đặt Truy cập thông báo, app hiện hộp thoại công bố (dữ liệu nào, dùng thế nào, không gửi đi đâu); chỉ nút Đồng ý mới mở cài đặt.
- Chính sách quyền riêng tư: `docs/privacy-policy.md`, có liên kết trong app.
- Hướng dẫn tắt tối ưu pin theo hãng (Xiaomi, Samsung, OPPO/realme/OnePlus, Huawei/Honor) và liên kết dontkillmyapp.com. Không dùng quyền `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` vì bị Play giới hạn.

### E2. Kiểm tra quyền và thiết lập (`MainViewModel.checkPermission`, `SetupCard`)
- Chạy khi tạo ViewModel và mỗi lần `onResume`, nên quyền cấp hoặc thu hồi trong Cài đặt được cập nhật ngay khi quay lại app. Quyền đã cấp thì không bao giờ hỏi lại.
- **Truy cập thông báo**: không tự hỏi; chỉ mở khi người dùng bấm, qua hộp thoại công bố. Android 11+ mở thẳng công tắc của app (`ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS`), rồi tới danh sách chung; máy không có màn hình này (vd Android Go) thì hiện Toast hướng dẫn. Đã cấp mà listener không kết nối sau 4 giây thì card báo "bị hệ thống tắt" và app gọi `requestRebind`.
- **POST_NOTIFICATIONS** (Android 13+): chỉ xin khi `savedInstanceState == null` (lần mở đầu tiên), không xin lại khi xoay, gập máy hay đổi theme/ngôn ngữ.
- **Kênh đồng hồ**: kênh bị tắt hoặc thấp hơn `IMPORTANCE_DEFAULT` (im lặng) thì card không còn "Sẵn sàng" và có nút mở thẳng cài đặt kênh.
- **Tối ưu pin**: chỉ là khuyến nghị, không tính vào "Sẵn sàng". Trên các hãng có cài đặt chạy nền riêng mà Android không đọc được (Autostart, ứng dụng ngủ…), dòng hướng dẫn theo hãng vẫn hiện sau khi đã tắt tối ưu pin.
- Ngôn ngữ app đồng bộ với "Ngôn ngữ ứng dụng" của hệ thống (Android 13+, `locales_config.xml`).
- Sao lưu chỉ gồm cài đặt và icon đã học, không gồm trạng thái chuyến đi.

### F. Giao diện người dùng (Jetpack Compose Material 3)
- Hỗ trợ 3 chế độ giao diện: **Hệ thống (System Default)**, **Sáng (Light)**, **Tối (Dark)**.
- Hỗ trợ 3 lựa chọn ngôn ngữ: **Hệ thống (System Default)**, **Tiếng Việt**, **English**.
- Tự động lưu cấu hình qua `PreferencesManager`.
- Bố cục theo độ rộng: 1 cột dưới 600 dp, 2 cột từ 600 dp, 3 cột từ 1040 dp. Card được chia cố định vào từng cột để các cột gần bằng nhau và không nhảy cột khi card đổi chiều cao. Máy gập có bản lề chia màn luôn dùng 2 cột, khoảng cách giữa hai cột nới đúng bằng bản lề.
- Card Hành trình chuyển sang dạng gọn khi cột hẹp hơn 320 dp hoặc màn hình thấp (nằm ngang).
- Hướng dẫn chung: giữ file giao diện khoảng 200–250 dòng và hàm 30–50 dòng (hiện `JourneyCard.kt`, `HomeScreen.kt` và `SettingsCard.kt` dài hơn mức này).
