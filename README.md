# Navi Noti

Navi Noti giúp người dùng nhận biết bước điều hướng tiếp theo trên đồng hồ mà không cần liên tục nhìn vào điện thoại. Khi đang đi theo bản đồ, ứng dụng hiển thị hướng rẽ và khoảng cách còn lại bằng một thông báo ngắn gọn.

## Trải nghiệm chính

Ví dụ thông báo:

> **Rẽ trái** — Còn 100 m · Rẽ trái vào Đường Nguyễn Huệ

Tiêu đề cho biết thao tác; dòng dưới ghép khoảng cách với đường sắp đi vào để người dùng biết rõ cần rẽ vào đâu. Ví dụ vòng xoay: **Đi theo lối ra thứ 2** · *Còn 30 m · Đi theo lối ra thứ 2 vào Đường Cách Mạng Tháng Tám*. Nội dung cần đọc nhanh trong một lần nhìn.

## Luồng sử dụng

1. Người dùng mở Navi Noti và bắt đầu sử dụng bản đồ để đi đến điểm cần đến.
2. Khi có hướng dẫn điều hướng, Navi Noti hiển thị bước tiếp theo trên điện thoại và đồng hồ.
3. Khi còn 100 m và 30 m đến chỗ rẽ, ứng dụng phát cảnh báo để người dùng kịp chuẩn bị.
4. Sau khi hoàn thành một bước, thông báo chuyển sang hướng dẫn kế tiếp.
5. Khi người dùng dừng hoặc kết thúc hành trình, thông báo điều hướng được gỡ bỏ.

## Nội dung thông báo

### Tiêu đề và nội dung

Tiêu đề ưu tiên thao tác kế tiếp:

- Rẽ trái
- Rẽ phải
- Đi theo lối ra thứ 2
- Đã đến nơi

Nội dung ghép khoảng cách, thao tác và đường sắp đi vào khi Maps cung cấp đủ dữ liệu:

- Còn 100 m · Rẽ trái vào Đường Nguyễn Huệ
- Còn 30 m · Đi theo lối ra thứ 2 vào Đường Cách Mạng Tháng Tám
- Còn 150 m · Đi thẳng trên Đường Lê Lợi

Nếu Google Maps không cung cấp tên đường hoặc thao tác đủ rõ trong notification, chỉ hiển thị phần xác định được, không tự suy đoán tên đường/hướng đi.

Khi hành động đã xảy ra hoặc hành trình đã kết thúc, không tiếp tục hiển thị khoảng cách cũ. Nếu chưa có hướng dẫn kế tiếp, cần thể hiện trạng thái chờ thay vì để người dùng hiểu nhầm rằng thông tin cũ vẫn còn hiệu lực.

### Kiểu thông báo

Chọn trong phần Cài đặt, có xem trước trực tiếp như trên đồng hồ:

| Kiểu | Tiêu đề | Nội dung |
|---|---|---|
| Chi tiết (mặc định) | Rẽ trái | Còn 200 m · Rẽ trái vào Nguyễn Huệ |
| Mũi tên | ← Rẽ trái | 200 m · Nguyễn Huệ |
| Gọn (band màn nhỏ) | ← 200 m | Rẽ trái · Nguyễn Huệ |
| Tuỳ chỉnh | tự đặt | tự đặt |

Mẫu tuỳ chỉnh dùng các biến `{arrow}` `{action}` `{distance}` `{street}`; biến nào trống sẽ tự bỏ cùng dấu phân cách thừa.

### Hướng rẽ khi Maps không ghi bằng chữ

Google Maps (nhất là Live Update trên Android 16) thường chỉ gửi khoảng cách + tên đường, còn hướng rẽ nằm ở icon mũi tên. Navi Noti đọc icon đó (ghi nhớ icon đã từng đi kèm hướng rõ ràng, nếu chưa có thì phân tích hình dạng mũi tên) để luôn biết rẽ trái/phải/chếch/quay đầu/vòng xoay.

## Cách thông báo thay đổi

- Mức rung chọn trong app (mục **Rung trên đồng hồ**):
  - **Ít:** chỉ rung khi còn 30 m tới chỗ rẽ và khi đến nơi, nghỉ tối thiểu 15 giây giữa 2 lần rung.
  - **Cân bằng** (mặc định): rung ở 100 m và 30 m trước chỗ rẽ và khi đến nơi; đoạn đi thẳng im lặng; nghỉ tối thiểu 8 giây.
  - **Đầy đủ:** rung ở mọi mốc, kể cả khi tới chỗ rẽ và đoạn đi thẳng.
  - **Tuỳ chỉnh:** bật/tắt từng mốc, chỉ rung khi rẽ, chọn khoảng nghỉ (tắt, 5, 8, 15, 30 giây).
- Mốc rung được dự đoán theo tốc độ: nếu lần cập nhật kế tiếp của Maps sẽ vượt qua mốc (đi nhanh, Maps nhảy từ 60 m xuống 0 m) thì rung ngay. Khoảng nghỉ chỉ chặn mốc báo trước, không chặn mốc 30 m và lúc đến nơi.
- Nút **Im lặng chuyến này** trên notification: vẫn cập nhật nội dung nhưng không rung tới hết chuyến; bấm lại để bật rung.
- Dòng giờ đến (ETA) của Maps hiển thị phụ trên notification, có thể tắt trong Cài đặt.
- Không phát cảnh báo định kỳ hoặc theo mỗi lần khoảng cách thay đổi.
- Khi tên đường thay đổi, cập nhật notification hiện tại bằng cùng notification ID một cách im lặng; không để tên đường cũ hiển thị và không phát âm thanh/rung chỉ vì đổi tên đường.
- Chỉ giữ một notification điều hướng hiện tại. Các lần cập nhật dùng cùng ID để thay nội dung, không tạo notification riêng mới.
- Notification được đánh dấu ongoing để hạn chế vuốt xóa. Nếu người dùng xóa khi điều hướng còn hoạt động, ứng dụng khôi phục notification im lặng.
- Không để lại thông báo cũ sau khi dừng hoặc hoàn thành hành trình.
- Nội dung trên đồng hồ cần ngắn gọn, không phụ thuộc vào việc người dùng mở điện thoại.

## Các trạng thái cần thể hiện

| Trạng thái | Trải nghiệm mong muốn |
|---|---|
| Chưa bắt đầu | Sẵn sàng để người dùng bắt đầu hành trình |
| Đang điều hướng | Hiển thị hướng dẫn kế tiếp và khoảng cách còn lại |
| Đang đến gần chỗ rẽ | Hiển thị tên đường cùng khoảng cách và hướng rẽ đã nhận diện |
| Đang chờ hướng dẫn | Không hiển thị nhầm hướng dẫn đã cũ |
| Tạm dừng | Cho biết hành trình đang tạm dừng và không gây hiểu nhầm rằng chỉ đường vẫn tiếp tục |
| Đã kết thúc | Gỡ thông báo điều hướng hiện tại |

## Nguyên tắc giao diện

- Xây dựng ứng dụng Android bằng Kotlin và Jetpack Compose, sử dụng các thành phần Material.
- Không tạo theme hoặc bảng màu riêng; ưu tiên màu hệ thống Android để giao diện hòa hợp với giao diện thiết bị.
- Tôn trọng chế độ sáng/tối của hệ thống và dùng màu động theo hệ thống trên các thiết bị hỗ trợ.
- Ưu tiên bố cục đơn giản, chữ rõ ràng và thao tác dễ hiểu.
- Bố cục thích ứng theo chiều rộng và chiều cao cửa sổ: điện thoại nhỏ dùng một cột, màn hình ngang rộng và tablet chuyển sang hai cột, đồng thời giới hạn chiều rộng nội dung để dễ đọc.
- Trên màn hình ngang thấp, tiêu đề và khoảng cách được thu gọn để dành chỗ cho trạng thái hành trình và thao tác chạy thử.
- Trên điện thoại gập có bản lề dọc, nội dung hai cột được tách theo vùng bản lề để tránh che khuất nội dung.
- Hỗ trợ thay đổi kích thước cửa sổ trên điện thoại gập và tablet.
- Màn hình chính tập trung vào trạng thái hành trình và thao tác bắt đầu/dừng.
- Không yêu cầu người dùng thao tác nhiều khi đang di chuyển.
- Thông báo trên đồng hồ là phần mở rộng của trải nghiệm điều hướng trên điện thoại; thông tin phải súc tích và nhất quán giữa hai thiết bị.

## Mục tiêu phiên bản đầu tiên

- Người dùng hiểu được hành trình đang hoạt động hay đã dừng.
- Thông báo cho biết đúng hướng đi kế tiếp và khoảng cách còn lại.
- Thông báo tự chuyển sang bước mới khi hướng dẫn thay đổi.
- Thông báo cũ được loại bỏ khi hành trình tạm dừng hoặc kết thúc.
- Người dùng có thể xem thử trải nghiệm với một hành trình mẫu trước khi sử dụng điều hướng thực tế.
- Notification Listener chỉ đọc nội dung Google Maps gửi trong notification; Android không cung cấp API chính thức để lấy toàn bộ tuyến đường đang chạy bên trong ứng dụng Maps. Routes API có thể tính một tuyến độc lập nhưng không đồng bộ được tuyến/điểm đến đang mở trong Maps. Muốn nhận hướng dẫn đầy đủ và ổn định, cần chuyển sang tích hợp Navigation SDK trong trải nghiệm điều hướng của chính ứng dụng; đây là thay đổi kiến trúc, cần API key, cấu hình thanh toán và tuân thủ điều khoản Google.

## Trạng thái dự án

Đã hoạt động trên máy thật: đọc notification Google Maps (kể cả Live Update trên Android 16, lấy hướng rẽ từ icon), rút gọn hướng dẫn, rung theo mốc và đồng bộ một notification ongoing sang đồng hồ.

Đang chuẩn bị phát hành:

- Thông tin ký app chỉ đọc từ biến môi trường hoặc `keystore.properties`; cần tạo keystore mới trước khi phát hành (xem [docs/ci-cd-setup.md](docs/ci-cd-setup.md)).
- Có màn hình công bố quyền đọc thông báo, [chính sách quyền riêng tư](docs/privacy-policy.md), hướng dẫn tắt tối ưu pin theo hãng và log chẩn đoán do người dùng tự bật.
- CI chạy unit test, lint và build cho mỗi pull request; workflow Release build APK + AAB đã ký và có thể đẩy lên Google Play.

## Phát triển

- Kiến trúc và luồng xử lý: [docs/architecture.md](docs/architecture.md).
- Chạy test: `./gradlew testDebugUnitTest`.
- Thêm mẫu notification Maps (từ log chẩn đoán) vào `app/src/test/resources/fixtures/maps_notifications.txt` để thành test hồi quy.
- Thêm ngôn ngữ cho parser: khai báo một `MapsLanguage` trong `data/locale/MapsPhrasebook.kt`.
