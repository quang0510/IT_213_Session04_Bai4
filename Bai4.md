- Bài 4: Xây dựng API Stream WebFlux với Dynamic ChatOptions

- 1. Các tính năng kỹ thuật đã triển khai trong IncidentStreamController:
  - Cung cấp REST endpoint GET /api/v1/incident/stream trả về luồng SSE (Server-Sent Events) thông qua produces = MediaType.TEXT_EVENT_STREAM_VALUE.
  - Ghi đè tham số động cấp request (Dynamic ChatOptions): Nhận temp (mặc định 0.5) và maxTokens (mặc định 1000) từ Request Param và gắn vào Prompt thông qua OllamaOptions.
  - Vô hiệu hóa đệm Nginx (Disable Nginx Buffering): Thêm HTTP Header X-Accel-Buffering: no thông qua ServerHttpResponse để ngăn Nginx reverse proxy gom dữ liệu (buffer) làm đứt đoạn hiệu ứng stream.
  - Mã nguồn hoàn chỉnh đã được triển khai tại file IncidentStreamController.java trong package com.rikkei.ai.controller.

- 2. So sánh chuyên sâu về hiệu năng và Thread Pool giữa WebFlux vs Web MVC khi Stream LLM:
  - Mô hình luồng của Spring Web MVC (Thread-per-request / Blocking I/O):
    - Mỗi kết nối client chiếm dụng hoàn toàn 1 Thread trong Tomcat Thread Pool (mặc định 200 threads).
    - Khi stream token từ LLM (mất từ 15-30 giây/request), thread này rơi vào trạng thái blocked/waiting trong suốt 30 giây để chờ từng token.
    - Với 200 request đồng thời, toàn bộ Thread Pool bị tê liệt (Thread Starvation), server từ chối các kết nối mới (HTTP 503 hoặc Connection Timeout).
  - Mô hình luồng của Spring WebFlux (Event Loop / Non-blocking Reactive I/O):
    - Hoạt động trên nền tảng Netty với số lượng Thread cố định rất nhỏ (bằng số core CPU, ví dụ 8-16 threads).
    - Khi chờ LLM sinh token, Thread không bị block mà được giải phóng ngay lập tức để phục vụ hàng nghìn request khác thông qua cơ chế Event Loop và Callback.
    - Có khả năng xử lý đồng thời hàng chục nghìn kết nối stream SSE với mức tiêu thụ RAM và CPU cực kỳ thấp.
  - Kết luận: Spring WebFlux là sự lựa chọn vượt trội và chuẩn mực cho các hệ thống streaming AI thời gian thực.

- 3. Minh chứng log console chạy thử nghiệm SSE Stream:
  - Lệnh gọi thử nghiệm qua cURL:
    curl -N "http://localhost:8080/api/v1/incident/stream?rawMessage=Xe%20hong%20phanh&temp=0.7&maxTokens=500"
  - Kết quả log phản hồi SSE nhận được tức thì từng chunk:
    data:Phương
    data: án
    data: xử
    data: lý
    data:: Yêu
    data: cầu
    data: tài
    data: xế
    data: bật
    data: đèn
    data: khẩn
    data: cấp
    data:...
