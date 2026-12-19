# YoHe-OHa Animated Splash Layer Pack

Thư mục này là gói tài nguyên tách lớp độc lập (chưa chép vào `app/src/main/res/`), đặt tên sẵn chuẩn Android (`snake_case`, không viết hoa/dấu) để bạn copy thẳng vào `app/src/main/res/drawable-nodpi/` và ghép hiệu ứng động trong Jetpack Compose.

## 1. Danh sách lớp theo thứ tự Z-index (từ dưới lên trên)

| Thứ tự | File | Kích thước | Điểm neo (`TransformOrigin`) | Gợi ý chuyển động |
|---|---|---|---|---|
| 1 | `splash_sky_halo.png` | `1080x1920` | `(0.5f, 0.35f)` | Nền trời `#F6F8F6` + vầng hào quang bình minh phóng nhẹ `0.88f -> 1.0f` và thở nhẹ khi đang loading |
| 2 | `splash_waves_bottom_cropped.png` *(hoặc `splash_waves_bottom.png`)* | `1080x625` *(`1080x1920`)* | `(0.5f, 1.0f)` | Trồi nhẹ từ dưới lên (`translationY` `+48.dp -> 0.dp`) + `alpha` |
| 3 | `splash_logo_leaf_left.png` | `1024x1024` | `(0.3784f, 0.5400f)` | Trượt từ trái vào (`-24.dp -> 0`) + xoay nhẹ `-8f -> 0f` + `scale` |
| 4 | `splash_logo_leaf_right.png` | `1024x1024` | `(0.6167f, 0.5405f)` | Trượt từ phải vào (`+24.dp -> 0`) + xoay nhẹ `+8f -> 0f` + `scale` |
| 5 | `splash_logo_smile.png` | `1024x1024` | `(0.4995f, 0.5454f)` | Nở từ giữa (`scale` `0.4f -> 1.0f`) + `alpha` ngay sau khi 2 lá khép vào nhau |
| 6 | `splash_logo_droplet.png` | `1024x1024` | `(0.4995f, 0.3271f)` | Rơi nhẹ từ trên xuống (`-20.dp -> 0`) với spring nảy êm |
| 7 | `splash_logo_sun.png` | `1024x1024` | `(0.5498f, 0.2974f)` | Ló sáng sau cùng (`scale` `0.2f -> 1.0f`, spring nảy) |

> **Lưu ý:** Cả 5 file `splash_logo_*.png` đều cùng khung chuẩn `1024x1024`, nên chỉ cần chồng trong cùng một `Box(Modifier.size(210.dp))` là tự khớp vị trí chuẩn xác từng pixel — không cần căn chỉnh tọa độ thủ công. Khi animate `scale`/`rotation` cho từng mảnh, dùng đúng `TransformOrigin(pivotX, pivotY)` trong bảng trên để mảnh nở ngay tại tâm của chính nó.

## 2. Cách nhúng vào Android App

1. Copy các file `.png` trong thư mục này (trừ file Markdown này, và chỉ chọn 1 trong 2 bản `splash_waves_bottom_cropped.png` hoặc `splash_waves_bottom.png`) vào:
   `app/src/main/res/drawable-nodpi/`
2. Đặt màn hình `AnimatedSplashScreen` dùng các lớp trên:

```kotlin
// Khung dựng nhanh trong Compose:
// Box(Modifier.fillMaxSize().background(ScreenBackground)) {
//   Image(painterResource(R.drawable.splash_sky_halo), ..., contentScale = ContentScale.Crop)
//   Image(painterResource(R.drawable.splash_waves_bottom_cropped), ..., modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth())
//   Box(Modifier.size(210.dp).align(Alignment.Center).offset(y = (-64).dp)) {
//     // Chồng 5 mảnh splash_logo_leaf_left, leaf_right, smile, droplet, sun với Animatable + TransformOrigin
//   }
//   // Bên dưới logo: Text("YoHe - OHa") + Text("Lối sống khỏe mỗi ngày") + thanh/chấm loading động
// }
```
