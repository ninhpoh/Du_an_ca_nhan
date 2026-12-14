# AI Travel Planner

## Software Requirements Specification (SRS)

  -----------------------------------------------------------------------
  Thuộc tính                          Nội dung
  ----------------------------------- -----------------------------------
  Tên dự án                           AI Travel Planner

  Tên tiếng Việt                      Hệ thống lập kế hoạch và lịch trình
                                      du lịch thông minh

  Loại tài liệu                       Software Requirements Specification

  Phiên bản                           1.2

  Trạng thái                          Draft

  Ngày tạo                            10/12/2026

  Nền tảng                            Web Application

  Ngôn ngữ                            Tiếng Việt / Tiếng Anh
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# Mục lục

1.  [Giới thiệu](#1-giới-thiệu)
2.  [Mô tả tổng quan](#2-mô-tả-tổng-quan)
3.  [Yêu cầu chức năng](#3-yêu-cầu-chức-năng)
4.  [Đặc tả Use Case](#4-đặc-tả-use-case)
5.  [Yêu cầu phi chức năng](#5-yêu-cầu-phi-chức-năng)
6.  [Quy tắc nghiệp vụ](#6-quy-tắc-nghiệp-vụ)
7.  [Yêu cầu dữ liệu](#7-yêu-cầu-dữ-liệu)
8.  [Yêu cầu giao tiếp bên ngoài](#8-yêu-cầu-giao-tiếp-bên-ngoài)
9.  [Xử lý lỗi](#9-xử-lý-lỗi)
10. [Tiêu chí nghiệm thu](#10-tiêu-chí-nghiệm-thu)
11. [Yêu cầu kiểm thử](#11-yêu-cầu-kiểm-thử)
12. [Định hướng phát triển](#12-định-hướng-phát-triển)
13. [Phạm vi MVP](#13-phạm-vi-mvp)
14. [Đề xuất công nghệ](#14-đề-xuất-công-nghệ)
15. [Cấu trúc tài liệu dự án](#15-cấu-trúc-tài-liệu-dự-án)
16. [Các vấn đề cần xác nhận](#16-các-vấn-đề-cần-xác-nhận)
17. [Phụ lục](#17-phụ-lục)
18. [Yêu cầu UI/UX và Design System](#18-yêu-cầu-uiux-và-design-system)
19. [Thư viện Frontend và Animation](#19-thư-viện-frontend-và-animation)
20. [Quy trình phát triển với AI Coding Agent](#20-quy-trình-phát-triển-với-ai-coding-agent)

------------------------------------------------------------------------

# 1. Giới thiệu

## 1.1. Mục đích tài liệu

Tài liệu SRS mô tả các yêu cầu nghiệp vụ, chức năng, phi chức năng, dữ
liệu và giao tiếp của hệ thống AI Travel Planner. Tài liệu được sử dụng
làm cơ sở cho:

-   Phân tích và thống nhất yêu cầu với các bên liên quan.
-   Thiết kế UI/UX và kiến trúc hệ thống.
-   Phát triển Frontend, Backend và các thành phần AI.
-   Xây dựng cơ sở dữ liệu và API.
-   Lập kế hoạch kiểm thử và nghiệm thu sản phẩm.

## 1.2. Phạm vi sản phẩm

AI Travel Planner là nền tảng web hỗ trợ người dùng lập kế hoạch du lịch
dựa trên điểm đến, thời gian, ngân sách, số lượng người và sở thích cá
nhân.

Hệ thống sử dụng AI để tạo lịch trình theo ngày, đề xuất địa điểm, ước
tính chi phí và cho phép người dùng điều chỉnh kế hoạch bằng câu lệnh
ngôn ngữ tự nhiên.

### Trong phạm vi dự kiến

-   Quản lý tài khoản người dùng.
-   Khám phá và tìm kiếm điểm đến.
-   Tạo và quản lý chuyến đi.
-   Nhập ngân sách, thời gian và sở thích.
-   Tạo lịch trình du lịch bằng AI.
-   Chỉnh sửa lịch trình bằng hội thoại tự nhiên.
-   Quản lý chi phí dự kiến và chi phí thực tế.
-   Hiển thị lịch trình theo ngày và trên bản đồ.
-   Lưu và xem lại các chuyến đi.

### Ngoài phạm vi MVP dự kiến

-   Đặt vé máy bay, vé tàu và khách sạn trực tiếp.
-   Thanh toán trực tuyến.
-   Bảo đảm giá dịch vụ hoặc tình trạng chỗ trống.
-   Mạng xã hội du lịch quy mô lớn.
-   Ứng dụng di động native.

Các nội dung ngoài phạm vi MVP có thể được xem xét ở những phiên bản
sau.

## 1.3. Định nghĩa và thuật ngữ

  Thuật ngữ     Giải thích
  ------------- -------------------------------------
  SRS           Software Requirements Specification
  AI            Artificial Intelligence
  LLM           Large Language Model
  Trip          Chuyến đi
  Itinerary     Lịch trình
  Destination   Điểm đến
  Place / POI   Địa điểm quan tâm
  Activity      Hoạt động trong lịch trình
  Budget        Ngân sách
  Expense       Khoản chi
  FR            Functional Requirement
  NFR           Non-functional Requirement
  MVP           Minimum Viable Product
  Actor         Tác nhân tương tác với hệ thống

## 1.4. Tài liệu tham chiếu

-   ISO/IEC/IEEE 29148 -- Requirements Engineering (tham khảo).
-   Tài liệu API của nhà cung cấp AI được lựa chọn.
-   Tài liệu API bản đồ và địa điểm được lựa chọn.
-   Tài liệu kiến trúc và thiết kế của dự án.

------------------------------------------------------------------------

# 2. Mô tả tổng quan

## 2.1. Góc nhìn sản phẩm

AI Travel Planner là một ứng dụng web gồm giao diện người dùng, Backend
API, cơ sở dữ liệu và các dịch vụ bên ngoài.

Các thành phần dự kiến:

1.  **Frontend:** cung cấp giao diện tạo chuyến đi, xem lịch trình, quản
    lý ngân sách và trò chuyện với AI.
2.  **Backend:** xử lý nghiệp vụ, xác thực, phân quyền, lưu trữ và cung
    cấp API.
3.  **AI Service:** phân tích yêu cầu, tạo lịch trình và đề xuất thay
    đổi.
4.  **Map / Places Service:** cung cấp dữ liệu địa điểm, tọa độ và thông
    tin tuyến đường.
5.  **Database:** lưu người dùng, chuyến đi, lịch trình, hoạt động, chi
    phí và lịch sử hội thoại.

## 2.2. Nhóm người dùng

  -----------------------------------------------------------------------
  Nhóm người dùng         Mô tả                   Quyền hạn chính
  ----------------------- ----------------------- -----------------------
  Guest                   Người chưa đăng nhập    Xem trang giới thiệu và
                                                  nội dung công khai

  User                    Người dùng đã đăng ký   Tạo và quản lý chuyến
                                                  đi của mình

  Premium User            Người dùng gói trả phí  Sử dụng hạn mức hoặc
                          (nếu triển khai)        tính năng nâng cao

  Administrator           Quản trị viên           Quản lý người dùng, dữ
                                                  liệu và cấu hình
  -----------------------------------------------------------------------

## 2.3. Môi trường vận hành

-   Trình duyệt: Chrome, Edge, Firefox, Safari phiên bản còn được hỗ
    trợ.
-   Thiết bị: Desktop, Tablet và Mobile.
-   Backend triển khai trên máy chủ hoặc VPS.
-   Cơ sở dữ liệu quan hệ.
-   Kết nối Internet để sử dụng AI và dịch vụ bản đồ.

## 2.4. Ràng buộc thiết kế và triển khai

-   API Key của dịch vụ bên ngoài không được đặt trong mã Frontend.
-   Dữ liệu AI trả về phải được kiểm tra trước khi lưu.
-   Lịch trình phải tuân thủ thời gian chuyến đi và các quy tắc nghiệp
    vụ.
-   Phải kiểm soát hạn mức, chi phí và lỗi từ nhà cung cấp AI.
-   Phải xử lý trường hợp dịch vụ bản đồ hoặc AI tạm thời không khả
    dụng.
-   Người dùng chỉ được truy cập và chỉnh sửa dữ liệu mà họ có quyền.

## 2.5. Giả định và phụ thuộc

-   Người dùng có kết nối Internet.
-   Người dùng cung cấp thông tin chuyến đi tương đối chính xác.
-   Dữ liệu địa điểm có thể phụ thuộc nhà cung cấp bên thứ ba.
-   Chi phí do AI ước tính có thể không trùng với giá thực tế.
-   AI chỉ đưa ra đề xuất; người dùng có quyền xem xét và quyết định.
-   Tính năng và chất lượng dữ liệu phụ thuộc API được lựa chọn.

------------------------------------------------------------------------

# 3. Yêu cầu chức năng

Mức độ ưu tiên:

-   **Must Have:** bắt buộc trong MVP.
-   **Should Have:** nên có trong phiên bản đầu hoặc phiên bản kế tiếp.
-   **Could Have:** tính năng mở rộng.

## 3.1. Xác thực và quản lý tài khoản

  ID       Chức năng        Mô tả                    Ưu tiên
  -------- ---------------- ------------------------ -------------
  FR-001   Register         Đăng ký tài khoản        Must Have
  FR-002   Login            Đăng nhập                Must Have
  FR-003   Logout           Đăng xuất                Must Have
  FR-004   View Profile     Xem hồ sơ cá nhân        Should Have
  FR-005   Update Profile   Cập nhật hồ sơ cá nhân   Should Have
  FR-006   Password Reset   Đặt lại mật khẩu         Should Have

## 3.2. Khám phá điểm đến

  -----------------------------------------------------------------------
  ID                Chức năng         Mô tả             Ưu tiên
  ----------------- ----------------- ----------------- -----------------
  FR-007            Search            Tìm kiếm điểm đến Should Have
                    Destination                         

  FR-008            Destination       Xem thông tin chi Should Have
                    Detail            tiết điểm đến     

  FR-009            Filter            Lọc theo loại     Could Have
                    Destination       hình, khu vực     
                                      hoặc đặc điểm     

  FR-010            Popular           Xem điểm đến phổ  Could Have
                    Destination       biến              

  FR-011            Favorite          Lưu điểm đến yêu  Could Have
                    Destination       thích             
  -----------------------------------------------------------------------

## 3.3. Tạo và quản lý chuyến đi

Người dùng có thể cung cấp:

-   Điểm xuất phát.
-   Điểm đến.
-   Ngày bắt đầu và ngày kết thúc.
-   Số lượng người tham gia.
-   Ngân sách và loại tiền tệ.
-   Phương tiện di chuyển mong muốn.
-   Phong cách du lịch.
-   Sở thích và hoạt động ưu tiên.
-   Yêu cầu đặc biệt.

  ID       Chức năng      Mô tả                           Ưu tiên
  -------- -------------- ------------------------------- -------------
  FR-012   Create Trip    Tạo chuyến đi                   Must Have
  FR-013   Edit Trip      Chỉnh sửa thông tin chuyến đi   Must Have
  FR-014   Delete Trip    Xóa chuyến đi                   Should Have
  FR-015   List Trips     Xem danh sách chuyến đi         Must Have
  FR-016   Trip Detail    Xem chi tiết chuyến đi          Must Have
  FR-017   Trip History   Xem lịch sử chuyến đi           Should Have

## 3.4. Tạo lịch trình bằng AI

  -----------------------------------------------------------------------
  ID                Chức năng         Mô tả             Ưu tiên
  ----------------- ----------------- ----------------- -----------------
  FR-018            Generate          Tạo lịch trình tự Must Have
                    Itinerary         động bằng AI      

  FR-019            Daily Schedule    Phân chia lịch    Must Have
                                      trình theo từng   
                                      ngày              

  FR-020            Place             Đề xuất địa điểm  Must Have
                    Recommendation    phù hợp           

  FR-021            Activity          Đề xuất hoạt động Must Have
                    Recommendation    theo sở thích     

  FR-022            Travel Time       Ước tính thời     Should Have
                    Estimation        gian di chuyển    

  FR-023            Route             Đề xuất thứ tự    Should Have
                    Optimization      tham quan hợp lý  

  FR-024            Regenerate        Tạo lại lịch      Should Have
                    Itinerary         trình             
  -----------------------------------------------------------------------

## 3.5. Chỉnh sửa lịch trình bằng ngôn ngữ tự nhiên

Ví dụ câu lệnh:

-   "Thêm một quán cà phê gần khách sạn vào buổi sáng."
-   "Giảm tổng ngân sách xuống còn 5 triệu đồng."
-   "Thay điểm tham quan ngày thứ hai bằng một địa điểm ít đông người
    hơn."
-   "Dành nhiều thời gian hơn cho hoạt động vui chơi."
-   "Sắp xếp lại lịch trình để hạn chế di chuyển."

  -----------------------------------------------------------------------
  ID                Chức năng         Mô tả             Ưu tiên
  ----------------- ----------------- ----------------- -----------------
  FR-025            AI Chat           Gửi và nhận tin   Must Have
                                      nhắn với AI       

  FR-026            Modify Itinerary  Chỉnh sửa lịch    Must Have
                                      trình bằng câu    
                                      lệnh              

  FR-027            Add Activity      Thêm hoạt động    Must Have

  FR-028            Remove Activity   Xóa hoạt động     Must Have

  FR-029            Reorder Activity  Thay đổi thứ tự   Should Have
                                      hoạt động         

  FR-030            Change Budget     Điều chỉnh ngân   Must Have
                                      sách bằng câu     
                                      lệnh              

  FR-031            Change Preference Thay đổi sở thích Should Have
                                      chuyến đi         

  FR-032            Preview Changes   Xem trước thay    Must Have
                                      đổi trước khi áp  
                                      dụng              

  FR-033            Confirm Changes   Xác nhận áp dụng  Must Have
                                      thay đổi          
  -----------------------------------------------------------------------

## 3.6. Quản lý ngân sách và chi phí

Các nhóm chi phí dự kiến:

-   Di chuyển.
-   Lưu trú.
-   Ăn uống.
-   Vé tham quan.
-   Giải trí.
-   Mua sắm.
-   Chi phí phát sinh.

  ID       Chức năng           Mô tả                         Ưu tiên
  -------- ------------------- ----------------------------- -------------
  FR-034   Budget Estimation   Ước tính tổng chi phí         Must Have
  FR-035   Expense Breakdown   Phân loại chi phí dự kiến     Must Have
  FR-036   Add Expense         Ghi nhận chi phí thực tế      Should Have
  FR-037   Edit Expense        Chỉnh sửa khoản chi           Should Have
  FR-038   Delete Expense      Xóa khoản chi                 Should Have
  FR-039   Budget Warning      Cảnh báo khi vượt ngân sách   Should Have
  FR-040   Budget Comparison   So sánh dự toán và thực tế    Could Have

## 3.7. Quản lý lịch trình

  -----------------------------------------------------------------------
  ID                Chức năng         Mô tả             Ưu tiên
  ----------------- ----------------- ----------------- -----------------
  FR-041            View Daily        Xem lịch trình    Must Have
                    Itinerary         theo ngày         

  FR-042            View Map          Xem địa điểm trên Should Have
                                      bản đồ            

  FR-043            Manual Edit       Chỉnh sửa hoạt    Must Have
                    Activity          động thủ công     

  FR-044            Complete Activity Đánh dấu hoạt     Could Have
                                      động hoàn thành   

  FR-045            Save Itinerary    Lưu phiên bản     Should Have
                    Version           lịch trình        

  FR-046            Export PDF        Xuất lịch trình   Could Have
                                      PDF               
  -----------------------------------------------------------------------

## 3.8. Chia sẻ và cộng tác

  -----------------------------------------------------------------------
  ID                Chức năng         Mô tả             Ưu tiên
  ----------------- ----------------- ----------------- -----------------
  FR-047            Share Trip        Chia sẻ chuyến đi Could Have
                                      bằng đường dẫn    

  FR-048            Invite Member     Mời thành viên    Could Have
                                      tham gia          

  FR-049            Collaborative     Cùng chỉnh sửa    Could Have
                    Editing           lịch trình        

  FR-050            Manage Member     Quản lý quyền     Could Have
                    Permission        thành viên        
  -----------------------------------------------------------------------

## 3.9. Quản trị hệ thống

  -----------------------------------------------------------------------
  ID                Chức năng         Mô tả             Ưu tiên
  ----------------- ----------------- ----------------- -----------------
  FR-051            Manage Users      Quản lý người     Should Have
                                      dùng              

  FR-052            Manage            Quản lý dữ liệu   Should Have
                    Destinations      điểm đến          

  FR-053            Manage Places     Quản lý dữ liệu   Should Have
                                      địa điểm          

  FR-054            View Reports      Xem báo cáo hệ    Could Have
                                      thống             

  FR-055            Monitor AI Usage  Theo dõi mức sử   Should Have
                                      dụng AI           

  FR-056            System            Quản lý cấu hình  Could Have
                    Configuration     hệ thống          
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# 4. Đặc tả Use Case

## 4.1. Actor

  Actor           Mô tả
  --------------- -----------------------------------------
  Guest           Người chưa đăng nhập
  User            Người dùng đã đăng nhập
  Administrator   Quản trị viên
  AI Service      Dịch vụ AI bên ngoài hoặc thành phần AI
  Map Service     Dịch vụ bản đồ và địa điểm

## 4.2. Danh sách Use Case

  Use Case ID   Tên Use Case                   Actor chính
  ------------- ------------------------------ -------------------
  UC-01         Đăng ký tài khoản              Guest
  UC-02         Đăng nhập                      Guest
  UC-03         Tạo chuyến đi                  User
  UC-04         Tạo lịch trình bằng AI         User, AI Service
  UC-05         Chỉnh sửa lịch trình bằng AI   User, AI Service
  UC-06         Chỉnh sửa hoạt động thủ công   User
  UC-07         Quản lý ngân sách              User
  UC-08         Xem lịch trình trên bản đồ     User, Map Service
  UC-09         Lưu và xem lại chuyến đi       User
  UC-10         Quản lý dữ liệu hệ thống       Administrator

## 4.3. UC-03: Tạo chuyến đi

  Thuộc tính       Nội dung
  ---------------- -----------------------------------------
  ID               UC-03
  Tên              Create Trip
  Actor chính      User
  Tiền điều kiện   Người dùng đã đăng nhập
  Kích hoạt        Người dùng chọn chức năng tạo chuyến đi
  Hậu điều kiện    Chuyến đi được lưu thành công

### Luồng chính

1.  Người dùng mở chức năng tạo chuyến đi.
2.  Hệ thống hiển thị biểu mẫu.
3.  Người dùng nhập điểm xuất phát và điểm đến.
4.  Người dùng chọn ngày bắt đầu và kết thúc.
5.  Người dùng nhập số người tham gia.
6.  Người dùng nhập ngân sách.
7.  Người dùng chọn sở thích và phương tiện di chuyển.
8.  Người dùng gửi biểu mẫu.
9.  Hệ thống kiểm tra dữ liệu.
10. Hệ thống lưu chuyến đi.
11. Hệ thống chuyển người dùng đến trang chi tiết chuyến đi.

### Luồng thay thế

-   A1: Thiếu trường bắt buộc: hệ thống hiển thị trường cần bổ sung.
-   A2: Ngày không hợp lệ: hệ thống yêu cầu chọn lại ngày.
-   A3: Ngân sách không hợp lệ: hệ thống yêu cầu nhập giá trị hợp lệ.
-   A4: Lỗi lưu dữ liệu: hệ thống thông báo và không hiển thị trạng thái
    tạo thành công.

## 4.4. UC-04: Tạo lịch trình bằng AI

  Thuộc tính       Nội dung
  ---------------- ------------------------------------------------------
  ID               UC-04
  Tên              Generate Itinerary
  Actor chính      User
  Actor phụ        AI Service, Map Service (nếu tích hợp)
  Mức độ ưu tiên   Critical
  Tiền điều kiện   Người dùng đã đăng nhập và có chuyến đi hợp lệ
  Kích hoạt        Người dùng chọn "Tạo lịch trình bằng AI"
  Hậu điều kiện    Lịch trình hợp lệ được lưu và liên kết với chuyến đi

### Luồng chính

1.  Người dùng mở chi tiết chuyến đi.
2.  Người dùng chọn tạo lịch trình.
3.  Hệ thống hiển thị thông tin đầu vào đã khai báo.
4.  Người dùng xác nhận hoặc bổ sung yêu cầu.
5.  Backend kiểm tra dữ liệu chuyến đi.
6.  Backend gửi yêu cầu đến AI Service.
7.  AI phân tích ngân sách, thời gian và sở thích.
8.  AI đề xuất địa điểm và hoạt động theo ngày.
9.  Hệ thống kiểm tra cấu trúc và tính hợp lệ của dữ liệu trả về.
10. Hệ thống lưu lịch trình.
11. Hệ thống hiển thị lịch trình cho người dùng.

### Luồng thay thế

-   A1: Thiếu thông tin đầu vào: yêu cầu người dùng bổ sung.
-   A2: AI không phản hồi: thông báo lỗi và cho phép thử lại.
-   A3: AI trả về dữ liệu sai cấu trúc: từ chối lưu và ghi nhận lỗi.
-   A4: Không tìm thấy đủ địa điểm: hiển thị cảnh báo và đề xuất người
    dùng điều chỉnh.
-   A5: Lịch trình vượt ngân sách: hiển thị cảnh báo và đề xuất phương
    án khác.

## 4.5. UC-05: Chỉnh sửa lịch trình bằng AI

  -----------------------------------------------------------------------
  Thuộc tính                          Nội dung
  ----------------------------------- -----------------------------------
  ID                                  UC-05

  Tên                                 Modify Itinerary Using Natural
                                      Language

  Actor chính                         User

  Actor phụ                           AI Service

  Tiền điều kiện                      Chuyến đi đã có lịch trình

  Kích hoạt                           Người dùng gửi câu lệnh chỉnh sửa

  Hậu điều kiện                       Thay đổi được áp dụng sau khi hợp
                                      lệ và được xác nhận
  -----------------------------------------------------------------------

### Luồng chính

1.  Người dùng mở lịch trình.
2.  Người dùng mở trợ lý AI.
3.  Người dùng nhập câu lệnh.
4.  Backend kiểm tra quyền truy cập chuyến đi.
5.  Backend lấy lịch trình hiện tại và ngữ cảnh cần thiết.
6.  AI phân tích ý định và tạo đề xuất thay đổi.
7.  Backend kiểm tra thay đổi về thời gian, ngân sách và dữ liệu.
8.  Hệ thống hiển thị bản xem trước.
9.  Người dùng xác nhận.
10. Hệ thống lưu phiên bản mới.
11. Hệ thống hiển thị lịch trình đã cập nhật.

### Luồng thay thế

-   A1: Câu lệnh không rõ nghĩa: AI hỏi lại để làm rõ.
-   A2: Yêu cầu không khả thi: AI giải thích lý do và đưa ra lựa chọn
    khác.
-   A3: Người dùng từ chối đề xuất: lịch trình hiện tại không thay đổi.
-   A4: Có xung đột thời gian: hệ thống yêu cầu điều chỉnh.
-   A5: Lỗi lưu dữ liệu: giữ nguyên phiên bản trước đó.

### Quy tắc nghiệp vụ

-   Không tự động áp dụng thay đổi quan trọng khi chưa có xác nhận.
-   Không xóa dữ liệu ngoài phạm vi yêu cầu.
-   Phải kiểm tra xung đột thời gian.
-   Phải kiểm tra ngân sách nếu người dùng đặt giới hạn.
-   Phải lưu lịch sử thay đổi để có thể truy vết.

## 4.6. UC-07: Quản lý ngân sách

1.  Người dùng mở trang ngân sách của chuyến đi.
2.  Hệ thống hiển thị ngân sách dự kiến.
3.  Người dùng nhập khoản chi thực tế (nếu tính năng được bật).
4.  Người dùng chọn nhóm chi phí.
5.  Hệ thống kiểm tra dữ liệu.
6.  Hệ thống lưu khoản chi.
7.  Hệ thống tính lại tổng chi phí.
8.  Hệ thống so sánh với ngân sách.
9.  Hệ thống hiển thị cảnh báo nếu vượt giới hạn.

------------------------------------------------------------------------

# 5. Yêu cầu phi chức năng

Các chỉ số dưới đây là mục tiêu ban đầu, cần được xác nhận bằng kiểm thử
và điều chỉnh theo hạ tầng thực tế.

  -----------------------------------------------------------------------
  ID                      Nhóm                    Yêu cầu
  ----------------------- ----------------------- -----------------------
  NFR-001                 Performance             API thông thường có mục
                                                  tiêu phản hồi trong 2
                                                  giây ở điều kiện tải đã
                                                  xác định

  NFR-002                 Performance             Thời gian xử lý AI phải
                                                  được đo lường, hiển thị
                                                  trạng thái và có
                                                  timeout

  NFR-003                 Security                Mật khẩu phải được băm
                                                  bằng thuật toán phù hợp
                                                  như BCrypt hoặc Argon2

  NFR-004                 Security                API phải xác thực và
                                                  phân quyền

  NFR-005                 Security                Không để lộ API Key và
                                                  thông tin bí mật ở
                                                  Frontend

  NFR-006                 Security                Kiểm tra quyền sở hữu
                                                  trước khi đọc hoặc
                                                  chỉnh sửa chuyến đi

  NFR-007                 Availability            Có xử lý lỗi khi dịch
                                                  vụ bên thứ ba không khả
                                                  dụng

  NFR-008                 Scalability             Kiến trúc cho phép mở
                                                  rộng tài nguyên khi
                                                  lượng người dùng tăng

  NFR-009                 Usability               Giao diện dễ hiểu, quy
                                                  trình tạo chuyến đi rõ
                                                  ràng

  NFR-010                 Responsive              Hỗ trợ Desktop, Tablet
                                                  và Mobile

  NFR-011                 Maintainability         Mã nguồn có cấu trúc rõ
                                                  ràng, dễ kiểm thử và
                                                  bảo trì

  NFR-012                 Data Integrity          Đảm bảo tính toàn vẹn
                                                  dữ liệu chuyến đi và
                                                  lịch trình

  NFR-013                 Privacy                 Chỉ thu thập dữ liệu
                                                  cần thiết và bảo vệ
                                                  thông tin cá nhân

  NFR-014                 Observability           Ghi log lỗi và theo dõi
                                                  hoạt động quan trọng

  NFR-015                 Compatibility           Hỗ trợ các trình duyệt
                                                  nằm trong phạm vi tương
                                                  thích đã thống nhất
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# 6. Quy tắc nghiệp vụ

  -----------------------------------------------------------------------
  ID                                  Quy tắc
  ----------------------------------- -----------------------------------
  BR-001                              Ngày kết thúc phải lớn hơn hoặc
                                      bằng ngày bắt đầu

  BR-002                              Ngân sách phải là số dương

  BR-003                              Số người tham gia phải là số nguyên
                                      lớn hơn 0

  BR-004                              Hoạt động phải nằm trong khoảng
                                      thời gian chuyến đi

  BR-005                              Thời gian kết thúc hoạt động phải
                                      sau thời gian bắt đầu

  BR-006                              Các hoạt động không được trùng thời
                                      gian nếu không cho phép

  BR-007                              Tổng chi phí dự kiến được tính từ
                                      các hạng mục chi phí

  BR-008                              Người dùng chỉ được chỉnh sửa
                                      chuyến đi mà họ có quyền

  BR-009                              Thay đổi lịch trình phải được lưu
                                      lại

  BR-010                              AI không được tự ý thay đổi dữ liệu
                                      ngoài phạm vi yêu cầu

  BR-011                              Chi phí AI đưa ra là chi phí ước
                                      tính nếu chưa được xác minh bằng
                                      nguồn giá đáng tin cậy

  BR-012                              Khi vượt ngân sách, hệ thống phải
                                      cảnh báo người dùng

  BR-013                              Mọi thời gian phải được xử lý theo
                                      múi giờ phù hợp với chuyến đi

  BR-014                              Dữ liệu địa điểm do AI đề xuất cần
                                      được xác minh trước khi coi là địa
                                      điểm đã tồn tại

  BR-015                              Nếu người dùng đặt ngân sách cứng,
                                      hệ thống không được âm thầm tạo
                                      phương án vượt ngân sách
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# 7. Yêu cầu dữ liệu

## 7.1. Các thực thể chính

  Entity             Mô tả
  ------------------ --------------------------
  User               Thông tin người dùng
  UserPreference     Sở thích du lịch
  Destination        Điểm đến
  Place              Địa điểm tham quan
  Trip               Chuyến đi
  TripMember         Thành viên chuyến đi
  Itinerary          Lịch trình
  ItineraryDay       Lịch trình từng ngày
  Activity           Hoạt động
  Expense            Khoản chi
  AIConversation     Cuộc hội thoại AI
  AIMessage          Tin nhắn trong hội thoại
  ItineraryVersion   Phiên bản lịch trình

## 7.2. Mô tả trường dữ liệu chính

### User

  Field           Kiểu dữ liệu dự kiến   Mô tả
  --------------- ---------------------- ----------------------
  id              BIGINT                 Khóa chính
  full_name       VARCHAR(150)           Họ tên
  email           VARCHAR(255)           Email, duy nhất
  password_hash   VARCHAR(255)           Mật khẩu đã băm
  status          VARCHAR(30)            Trạng thái tài khoản
  created_at      DATETIME               Ngày tạo
  updated_at      DATETIME               Ngày cập nhật

### Trip

  Field              Kiểu dữ liệu dự kiến   Mô tả
  ------------------ ---------------------- --------------------
  id                 BIGINT                 Khóa chính
  user_id            BIGINT                 Chủ sở hữu
  destination_id     BIGINT                 Điểm đến chính
  name               VARCHAR(200)           Tên chuyến đi
  origin             VARCHAR(255)           Điểm xuất phát
  start_date         DATE                   Ngày bắt đầu
  end_date           DATE                   Ngày kết thúc
  budget             DECIMAL(15,2)          Ngân sách
  currency           VARCHAR(10)            Đơn vị tiền tệ
  number_of_people   INT                    Số người
  travel_style       VARCHAR(100)           Phong cách du lịch
  status             VARCHAR(30)            Trạng thái
  created_at         DATETIME               Ngày tạo
  updated_at         DATETIME               Ngày cập nhật

### Activity

  Field              Kiểu dữ liệu dự kiến   Mô tả
  ------------------ ---------------------- -----------------------
  id                 BIGINT                 Khóa chính
  itinerary_day_id   BIGINT                 Ngày thuộc lịch trình
  place_id           BIGINT, nullable       Địa điểm liên quan
  title              VARCHAR(200)           Tên hoạt động
  description        TEXT                   Mô tả
  start_time         DATETIME               Thời gian bắt đầu
  end_time           DATETIME               Thời gian kết thúc
  estimated_cost     DECIMAL(15,2)          Chi phí dự kiến
  notes              TEXT                   Ghi chú
  status             VARCHAR(30)            Trạng thái hoạt động

### Expense

  Field          Kiểu dữ liệu dự kiến   Mô tả
  -------------- ---------------------- ----------------
  id             BIGINT                 Khóa chính
  trip_id        BIGINT                 Chuyến đi
  category       VARCHAR(50)            Nhóm chi phí
  amount         DECIMAL(15,2)          Số tiền
  currency       VARCHAR(10)            Đơn vị tiền tệ
  description    VARCHAR(255)           Nội dung
  expense_date   DATE                   Ngày phát sinh
  created_at     DATETIME               Ngày tạo

## 7.3. Quan hệ dữ liệu dự kiến

``` mermaid
erDiagram
    USER ||--o{ TRIP : creates
    USER ||--o| USER_PREFERENCE : has
    TRIP ||--o{ TRIP_MEMBER : includes
    TRIP ||--o| ITINERARY : has
    DESTINATION ||--o{ TRIP : selected
    ITINERARY ||--|{ ITINERARY_DAY : contains
    ITINERARY_DAY ||--o{ ACTIVITY : contains
    PLACE ||--o{ ACTIVITY : references
    TRIP ||--o{ EXPENSE : tracks
    TRIP ||--o{ AI_CONVERSATION : has
    AI_CONVERSATION ||--o{ AI_MESSAGE : contains
    ITINERARY ||--o{ ITINERARY_VERSION : versions
```

ERD này là mô hình khởi đầu. Cần chuẩn hóa và điều chỉnh khóa ngoại,
quan hệ và ràng buộc khi thiết kế Database chi tiết.

------------------------------------------------------------------------

# 8. Yêu cầu giao tiếp bên ngoài

## 8.1. Giao diện người dùng

Các màn hình dự kiến:

  Mã màn hình   Tên màn hình            Mô tả
  ------------- ----------------------- ---------------------------------
  UI-001        Landing Page            Giới thiệu sản phẩm
  UI-002        Register                Đăng ký
  UI-003        Login                   Đăng nhập
  UI-004        Dashboard               Tổng quan chuyến đi
  UI-005        Destination Discovery   Khám phá điểm đến
  UI-006        Trip Builder            Tạo chuyến đi
  UI-007        Trip Detail             Chi tiết chuyến đi
  UI-008        Itinerary Planner       Lịch trình theo ngày
  UI-009        AI Assistant            Trò chuyện và chỉnh sửa bằng AI
  UI-010        Budget Dashboard        Quản lý ngân sách
  UI-011        Profile                 Hồ sơ cá nhân
  UI-012        Admin Dashboard         Quản trị hệ thống

## 8.2. Giao diện phần mềm bên ngoài

  -----------------------------------------------------------------------
  Dịch vụ                 Mục đích                Trạng thái
  ----------------------- ----------------------- -----------------------
  LLM API                 Tạo và chỉnh sửa lịch   Dự kiến tích hợp
                          trình                   

  Google Maps hoặc Mapbox Hiển thị bản đồ, tuyến  Dự kiến tích hợp
                          đường                   

  Places API              Tìm kiếm địa điểm       Dự kiến tích hợp

  Weather API             Thông tin thời tiết     Tùy chọn

  Email Service           Gửi email hệ thống      Tùy chọn

  Payment Gateway         Thanh toán Premium      Ngoài MVP
  -----------------------------------------------------------------------

Nhà cung cấp cụ thể cần được lựa chọn sau khi đánh giá giá thành, hạn
mức, điều khoản sử dụng và phạm vi dữ liệu.

## 8.3. API dự kiến

### Authentication

  Method   Endpoint               Mô tả
  -------- ---------------------- ---------------
  POST     `/api/auth/register`   Đăng ký
  POST     `/api/auth/login`      Đăng nhập
  POST     `/api/auth/refresh`    Làm mới token
  POST     `/api/auth/logout`     Đăng xuất

### Destination

  Method   Endpoint                   Mô tả
  -------- -------------------------- --------------------
  GET      `/api/destinations`        Danh sách điểm đến
  GET      `/api/destinations/{id}`   Chi tiết điểm đến
  GET      `/api/places`              Tìm kiếm địa điểm
  GET      `/api/places/{id}`         Chi tiết địa điểm

### Trip

  Method   Endpoint            Mô tả
  -------- ------------------- ---------------------
  POST     `/api/trips`        Tạo chuyến đi
  GET      `/api/trips`        Danh sách chuyến đi
  GET      `/api/trips/{id}`   Chi tiết chuyến đi
  PUT      `/api/trips/{id}`   Cập nhật chuyến đi
  DELETE   `/api/trips/{id}`   Xóa chuyến đi

### Itinerary và AI

  Method   Endpoint                             Mô tả
  -------- ------------------------------------ ------------------------
  POST     `/api/trips/{id}/generate`           Tạo lịch trình bằng AI
  GET      `/api/trips/{id}/itinerary`          Xem lịch trình
  PUT      `/api/itinerary/{id}`                Cập nhật lịch trình
  POST     `/api/trips/{id}/ai-chat`            Gửi câu lệnh cho AI
  GET      `/api/trips/{id}/ai-conversations`   Xem hội thoại
  GET      `/api/itinerary/{id}/versions`       Xem lịch sử phiên bản

### Expense

  Method   Endpoint                     Mô tả
  -------- ---------------------------- ---------------------
  POST     `/api/trips/{id}/expenses`   Thêm khoản chi
  GET      `/api/trips/{id}/expenses`   Danh sách khoản chi
  PUT      `/api/expenses/{id}`         Cập nhật khoản chi
  DELETE   `/api/expenses/{id}`         Xóa khoản chi

Các endpoint trên là đề xuất ban đầu, chưa phải API contract cuối cùng.

## 8.4. Quy ước API

-   Sử dụng JSON cho request và response.
-   Sử dụng HTTP status code phù hợp.
-   Có cơ chế xác thực cho API riêng tư.
-   Có kiểm tra quyền truy cập tài nguyên.
-   Có cấu trúc lỗi thống nhất.
-   Có phân trang cho danh sách dữ liệu lớn.
-   Có validation ở Backend.
-   Không trả về thông tin nhạy cảm.

------------------------------------------------------------------------

# 9. Xử lý lỗi

  Mã lỗi    Tình huống                     Cách xử lý
  --------- ------------------------------ ---------------------------------------------
  ERR-001   Dữ liệu đầu vào không hợp lệ   Trả lỗi validation
  ERR-002   Không tìm thấy chuyến đi       HTTP 404
  ERR-003   Không có quyền truy cập        HTTP 403
  ERR-004   Chưa xác thực                  HTTP 401
  ERR-005   AI không phản hồi              Timeout, thông báo và cho phép thử lại
  ERR-006   AI trả dữ liệu sai cấu trúc    Không lưu dữ liệu, ghi log
  ERR-007   API bản đồ lỗi                 Thông báo và cung cấp phương án dự phòng
  ERR-008   Vượt ngân sách                 Hiển thị cảnh báo
  ERR-009   Xung đột thời gian             Yêu cầu điều chỉnh
  ERR-010   Lỗi Database                   Rollback giao dịch nếu cần và thông báo lỗi

------------------------------------------------------------------------

# 10. Tiêu chí nghiệm thu

  -----------------------------------------------------------------------
  ID                                  Tiêu chí nghiệm thu
  ----------------------------------- -----------------------------------
  AC-001                              Người dùng đăng ký và đăng nhập
                                      thành công

  AC-002                              Người dùng tạo được chuyến đi với
                                      dữ liệu hợp lệ

  AC-003                              Hệ thống từ chối ngày đi không hợp
                                      lệ

  AC-004                              Hệ thống tạo được lịch trình theo
                                      số ngày của chuyến đi

  AC-005                              Lịch trình có ngày, hoạt động và
                                      thời gian dự kiến

  AC-006                              Người dùng xem được lịch trình theo
                                      từng ngày

  AC-007                              Người dùng chỉnh sửa được hoạt động
                                      thủ công

  AC-008                              Người dùng gửi được câu lệnh chỉnh
                                      sửa cho AI

  AC-009                              Hệ thống hiển thị bản xem trước
                                      trước khi áp dụng thay đổi

  AC-010                              Hệ thống kiểm tra xung đột thời
                                      gian

  AC-011                              Hệ thống tính được tổng chi phí dự
                                      kiến

  AC-012                              Người dùng lưu và xem lại chuyến đi

  AC-013                              Người dùng không thể truy cập
                                      chuyến đi của tài khoản khác

  AC-014                              Hệ thống thông báo phù hợp khi AI
                                      hoặc dịch vụ bên ngoài lỗi
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# 11. Yêu cầu kiểm thử

## 11.1. Các cấp độ kiểm thử

-   **Unit Testing:** kiểm thử các hàm và thành phần độc lập.
-   **Integration Testing:** kiểm thử tích hợp Backend, Database và dịch
    vụ bên ngoài.
-   **API Testing:** kiểm thử API bằng Postman hoặc công cụ tương đương.
-   **UI Testing:** kiểm thử giao diện và luồng thao tác.
-   **Security Testing:** kiểm thử xác thực, phân quyền và truy cập dữ
    liệu.
-   **Performance Testing:** kiểm thử hiệu năng.
-   **AI Evaluation:** đánh giá chất lượng đầu ra của AI.

## 11.2. Tình huống kiểm thử đặc biệt

-   Ngân sách quá thấp so với điểm đến và thời gian.
-   Chuyến đi chỉ có một ngày.
-   Người dùng không chọn sở thích.
-   Người dùng nhập ngày kết thúc trước ngày bắt đầu.
-   Người dùng yêu cầu thêm địa điểm không tồn tại.
-   Địa điểm đề xuất đã đóng cửa hoặc thiếu dữ liệu giờ hoạt động.
-   Hai hoạt động bị trùng thời gian.
-   AI trả về dữ liệu thiếu trường hoặc sai định dạng.
-   Người dùng gửi nhiều câu lệnh liên tục.
-   Người dùng cố truy cập chuyến đi của tài khoản khác.
-   AI đề xuất chi phí vượt ngân sách.
-   Dịch vụ AI hoặc bản đồ không khả dụng.

## 11.3. Kiểm thử AI

Chất lượng AI cần được đánh giá theo các tiêu chí:

  Tiêu chí                Mô tả
  ----------------------- --------------------------------------------
  Relevance               Địa điểm và hoạt động phù hợp sở thích
  Feasibility             Lịch trình có thể thực hiện được
  Time Consistency        Thời gian hoạt động không xung đột
  Budget Consistency      Chi phí phù hợp ngân sách hoặc có cảnh báo
  Location Validity       Địa điểm có thể xác minh
  Instruction Following   AI thực hiện đúng yêu cầu chỉnh sửa
  Data Structure          Đầu ra đúng schema hệ thống

------------------------------------------------------------------------

# 12. Định hướng phát triển

  Giai đoạn   Nội dung
  ----------- ---------------------------------------------
  Phase 1     Tài khoản, tạo chuyến đi, tạo lịch trình AI
  Phase 2     AI Chat chỉnh sửa lịch trình
  Phase 3     Bản đồ và tối ưu tuyến đường
  Phase 4     Quản lý chi phí thực tế
  Phase 5     Chia sẻ và cộng tác nhóm
  Phase 6     Tích hợp dịch vụ đặt vé, khách sạn
  Phase 7     Cá nhân hóa nâng cao và ứng dụng Mobile

------------------------------------------------------------------------

# 13. Phạm vi MVP

## 13.1. Must Have

-   Đăng ký và đăng nhập.
-   Tạo chuyến đi.
-   Nhập điểm đến, thời gian, ngân sách, số người và sở thích.
-   AI tạo lịch trình theo ngày.
-   Hiển thị lịch trình.
-   Chỉnh sửa lịch trình thủ công.
-   AI chỉnh sửa lịch trình bằng câu lệnh.
-   Xem trước và xác nhận thay đổi.
-   Lưu và xem lại chuyến đi.
-   Tính tổng chi phí dự kiến cơ bản.

## 13.2. Should Have

-   Hiển thị địa điểm trên bản đồ.
-   Ước tính thời gian di chuyển.
-   Phân loại chi phí.
-   Lưu lịch sử chỉnh sửa.
-   Đề xuất địa điểm thay thế.
-   Cảnh báo vượt ngân sách.

## 13.3. Could Have

-   Chia sẻ lịch trình.
-   Cộng tác nhóm.
-   Theo dõi chi phí thực tế.
-   Xuất PDF.
-   Đặt vé và khách sạn.
-   Thanh toán trực tuyến.
-   Gói Premium.

## 13.4. Quy trình nghiệp vụ MVP

1.  Người dùng đăng nhập.
2.  Người dùng tạo chuyến đi.
3.  Người dùng nhập điểm đến, ngày đi, ngân sách và sở thích.
4.  Hệ thống kiểm tra dữ liệu.
5.  AI tạo lịch trình theo từng ngày.
6.  Hệ thống kiểm tra dữ liệu AI trả về.
7.  Người dùng xem lịch trình.
8.  Người dùng chỉnh sửa thủ công hoặc gửi câu lệnh cho AI.
9.  Hệ thống hiển thị bản xem trước.
10. Người dùng xác nhận thay đổi.
11. Hệ thống lưu lịch trình và cho phép xem lại.

------------------------------------------------------------------------

# 14. Đề xuất công nghệ

| Thành phần | Công nghệ đề xuất | GitHub repository |
|---|---|---|
| Frontend | ReactJS + Vite | [React](https://github.com/react/react) · [Vite](https://github.com/vitejs/vite) |
| UI Styling | Tailwind CSS | [tailwindcss](https://github.com/tailwindlabs/tailwindcss) |
| UI Components | shadcn/ui | [shadcn-ui/ui](https://github.com/shadcn-ui/ui) |
| Animated UI | Magic UI | [magicuidesign/magicui](https://github.com/magicuidesign/magicui) |
| Visual Effects | Aceternity UI | Website chính thức: [ui.aceternity.com](https://ui.aceternity.com/); không ghi GitHub repository vì chưa xác minh được repository chính thức. |
| Animation | Motion | [motiondivision/motion](https://github.com/motiondivision/motion) |
| Scroll Animation | GSAP (tùy chọn) | [greensock/GSAP](https://github.com/greensock/GSAP) |
| Smooth Scrolling | Lenis (tùy chọn) | [darkroomengineering/lenis](https://github.com/darkroomengineering/lenis) |
| Icons | Lucide React | [lucide-icons/lucide](https://github.com/lucide-icons/lucide) |
| Charts | Recharts | [recharts/recharts](https://github.com/recharts/recharts) |
| Drag and Drop | dnd-kit | [clauderic/dnd-kit](https://github.com/clauderic/dnd-kit) |
| Map UI | React Leaflet | [PaulLeCam/react-leaflet](https://github.com/PaulLeCam/react-leaflet) |
| Creative Components | React Bits | [DavidHDev/react-bits](https://github.com/DavidHDev/react-bits) |
| 3D Engine | Three.js (tùy chọn) | [mrdoob/three.js](https://github.com/mrdoob/three.js) |
| React 3D Integration | React Three Fiber (tùy chọn) | [pmndrs/react-three-fiber](https://github.com/pmndrs/react-three-fiber) |
| Component Discovery | 21st.dev | [serafimcloud/21st](https://github.com/serafimcloud/21st) |
| Backend | Java Spring Boot | [spring-projects/spring-boot](https://github.com/spring-projects/spring-boot) |
| API | Spring WebMVC / REST | [spring-projects/spring-framework](https://github.com/spring-projects/spring-framework) |
| Authentication | Spring Security + JWT | [spring-projects/spring-security](https://github.com/spring-projects/spring-security) |
| Database | MySQL | [mysql/mysql-server](https://github.com/mysql/mysql-server) |
| ORM | Spring Data JPA | [spring-projects/spring-data-jpa](https://github.com/spring-projects/spring-data-jpa) |
| Container | Docker | [moby/moby](https://github.com/moby/moby) |

Đây là stack tham khảo. Công nghệ chính thức cần được chốt trong tài
liệu thiết kế kỹ thuật.

------------------------------------------------------------------------

# 15. Cấu trúc tài liệu dự án

``` text
AI-TRAVEL-PLANNER/
├── docs/
│   ├── srs/
│   │   ├── README.md
│   │   ├── 01-introduction.md
│   │   ├── 02-overall-description.md
│   │   ├── 03-functional-requirements.md
│   │   ├── 04-use-cases.md
│   │   ├── 05-non-functional-requirements.md
│   │   ├── 06-business-rules.md
│   │   ├── 07-data-requirements.md
│   │   ├── 08-api-specification.md
│   │   ├── 09-ui-ux-requirements.md
│   │   ├── 10-testing.md
│   │   ├── 11-deployment.md
│   │   └── 12-appendix.md
│   ├── diagrams/
│   │   ├── use-case-diagram.md
│   │   ├── activity-diagram.md
│   │   ├── sequence-diagram.md
│   │   └── erd.md
│   └── prototypes/
│
├── frontend/
├── backend/
├── ai-service/
└── README.md
```

------------------------------------------------------------------------

# 16. Các vấn đề cần xác nhận

Các nội dung sau chưa được chốt và cần thảo luận trước khi hoàn thiện
SRS:

  -----------------------------------------------------------------------
  ID                      Vấn đề                  Các phương án
  ----------------------- ----------------------- -----------------------
  OPEN-001                Đối tượng người dùng    Cá nhân / Nhóm bạn, gia
                                                  đình / Tất cả

  OPEN-002                Phạm vi địa lý          Việt Nam / Quốc tế / Cả
                                                  hai

  OPEN-003                Vai trò AI              Chỉ tạo lịch trình /
                                                  Trợ lý hội thoại / AI
                                                  Agent

  OPEN-004                Ngân sách               Chỉ dự toán / Dự toán
                                                  và theo dõi thực tế

  OPEN-005                Mô hình kinh doanh      Miễn phí / Freemium /
                                                  Thuê bao

  OPEN-006                Nguồn dữ liệu địa điểm  API bên thứ ba / Dữ
                                                  liệu tự quản lý / Kết
                                                  hợp

  OPEN-007                Dịch vụ bản đồ          Google Maps / Mapbox /
                                                  Phương án khác

  OPEN-008                Nhà cung cấp AI         Cần đánh giá chất
                                                  lượng, chi phí và hạn
                                                  mức
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# 17. Phụ lục

## 17.1. Lịch sử thay đổi tài liệu

  Phiên bản   Ngày         Người cập nhật   Nội dung
  ----------- ------------ ---------------- -----------------------
  1.0         10/12/2026   Project Team     Tạo khung SRS ban đầu
  1.1         10/12/2026   Project Team     Bổ sung định hướng UI/UX, Design System và thư viện Frontend

## 17.2. Trạng thái tài liệu

-   [x] Xây dựng cấu trúc SRS ban đầu.
-   [x] Xác định phạm vi chức năng tổng quát.
-   [x] Đề xuất MVP.
-   [ ] Xác nhận đối tượng người dùng.
-   [ ] Xác nhận phạm vi địa lý.
-   [ ] Chốt nhà cung cấp AI và bản đồ.
-   [ ] Hoàn thiện Use Case chi tiết.
-   [ ] Hoàn thiện ERD và Data Dictionary.
-   [ ] Chốt API Contract.
-   [ ] Hoàn thiện UI/UX Requirements.
-   [ ] Phê duyệt SRS.

## 17.3. Ghi chú

Tài liệu này là **khung SRS phiên bản Draft**, chưa phải đặc tả đã được
phê duyệt. Các yêu cầu, chỉ số hiệu năng, API, mô hình dữ liệu và phạm
vi MVP cần được xác nhận với các bên liên quan trước khi triển khai
chính thức.


------------------------------------------------------------------------

# 18. Yêu cầu UI/UX và Design System

## 18.1. Định hướng thiết kế tổng thể

Hệ thống sử dụng phong cách **Modern Editorial + AI SaaS Dashboard + Interactive Map**. Giao diện cần kết hợp cảm hứng hình ảnh du lịch với cách tổ chức thông tin rõ ràng của một ứng dụng SaaS. Thiết kế phải ưu tiên khả năng sử dụng, khả năng đọc và thao tác lập lịch trình; hiệu ứng chuyển động chỉ đóng vai trò hỗ trợ.

Các nguyên tắc thiết kế:

- Ưu tiên hình ảnh điểm đến chất lượng tốt, có ngữ cảnh và không làm giảm khả năng đọc nội dung.
- Dùng bố cục rõ ràng, phân cấp thông tin nhất quán giữa các màn hình.
- Các thao tác chính như tạo chuyến đi, tạo lịch trình, gửi yêu cầu AI và xác nhận thay đổi phải dễ nhận biết.
- Giao diện phải responsive trên Desktop, Tablet và Mobile.
- Trạng thái loading, empty, error, success và disabled phải được thiết kế rõ ràng.
- Không sử dụng animation gây cản trở thao tác, làm chậm trang hoặc gây khó chịu cho người dùng.

## 18.2. Bản đồ màn hình và mẫu UI

| Mã | Màn hình | Mẫu giao diện | Thành phần chính | Ưu tiên |
|---|---|---|---|---|
| UI-001 | Landing Page | Editorial / Immersive | Hero ảnh du lịch, CTA tạo chuyến đi, giới thiệu tính năng, điểm đến nổi bật, FAQ | Should Have |
| UI-002 | Register | Authentication | Form đăng ký, validation, thông báo lỗi | Must Have |
| UI-003 | Login | Authentication | Form đăng nhập, quên mật khẩu, trạng thái xác thực | Must Have |
| UI-004 | Dashboard | SaaS Dashboard / Bento Grid | Chuyến đi gần đây, nút tạo chuyến đi, thống kê và gợi ý | Must Have |
| UI-005 | Destination Discovery | Editorial / Card Grid | Tìm kiếm, bộ lọc, thẻ điểm đến, ảnh và mô tả | Could Have |
| UI-006 | Trip Builder | Multi-step Form | Điểm đến, ngày đi, ngân sách, số người, sở thích, phương tiện | Must Have |
| UI-007 | Trip Detail | Dashboard / Detail View | Thông tin chuyến đi, trạng thái, thao tác chỉnh sửa | Must Have |
| UI-008 | Itinerary Planner | Timeline + Interactive Map | Lịch trình theo ngày, hoạt động, bản đồ, thời gian và chi phí | Must Have |
| UI-009 | AI Assistant | Conversational UI | Lịch sử chat, ô nhập câu lệnh, gợi ý prompt, preview và xác nhận | Must Have |
| UI-010 | Budget Dashboard | Data Visualization | Tổng ngân sách, đã chi, còn lại, biểu đồ phân loại, cảnh báo | Should Have |
| UI-011 | Profile | Account Settings | Thông tin cá nhân, sở thích, cài đặt tài khoản | Should Have |
| UI-012 | Admin Dashboard | SaaS Dashboard | Quản lý người dùng, địa điểm, báo cáo và mức sử dụng AI | Should Have |

## 18.3. Yêu cầu chi tiết cho màn hình cốt lõi

### 18.3.1. Landing Page

- Hiển thị thông điệp chính về giá trị của AI Travel Planner.
- Có CTA nổi bật để bắt đầu lập kế hoạch chuyến đi.
- Có khu vực giới thiệu quy trình: nhập thông tin, AI tạo lịch trình, người dùng tùy chỉnh.
- Có thể sử dụng ảnh nền lớn, hiệu ứng chuyển động nhẹ và bố cục Bento Grid.
- Nội dung chữ phải có độ tương phản phù hợp với ảnh nền.

### 18.3.2. Dashboard

- Hiển thị danh sách chuyến đi của người dùng.
- Có thao tác tạo chuyến đi mới dễ tìm.
- Thẻ chuyến đi thể hiện tên, điểm đến, thời gian và trạng thái.
- Hiển thị trạng thái chưa có chuyến đi và hướng dẫn hành động tiếp theo.
- Không phụ thuộc hoàn toàn vào hiệu ứng để truyền đạt trạng thái hoặc thông tin.

### 18.3.3. Trip Builder

- Chia biểu mẫu thành các bước ngắn, có chỉ báo tiến trình.
- Kiểm tra dữ liệu ngay tại trường nhập và hiển thị thông báo dễ hiểu.
- Cho phép quay lại bước trước mà không mất dữ liệu đã nhập.
- Các trường bắt buộc gồm điểm đến, ngày đi, ngân sách và số người; các trường sở thích và phương tiện được xác định theo phạm vi MVP.
- Tóm tắt thông tin trước khi gửi yêu cầu tạo chuyến đi.

### 18.3.4. Itinerary Planner

- Hiển thị lịch trình theo từng ngày, phân nhóm sáng, trưa, chiều và tối khi phù hợp.
- Mỗi hoạt động hiển thị tên, địa điểm, thời gian, thời lượng dự kiến, chi phí và ghi chú nếu có.
- Có thể hiển thị danh sách lịch trình và bản đồ ở dạng chia đôi trên màn hình lớn.
- Khi người dùng chọn một hoạt động, bản đồ cần làm nổi bật địa điểm tương ứng nếu dữ liệu tọa độ có sẵn.
- Hỗ trợ chỉnh sửa hoạt động thủ công. Kéo thả để đổi thứ tự là tính năng Should Have và phải có phương án thao tác thay thế trên thiết bị cảm ứng hoặc bàn phím.
- Hiển thị cảnh báo khi hoạt động trùng thời gian, nằm ngoài ngày đi hoặc làm vượt ngân sách.

### 18.3.5. AI Assistant

- Hiển thị lịch sử hội thoại theo chuyến đi.
- Có ô nhập câu lệnh tự nhiên và trạng thái đang xử lý.
- Có thể cung cấp prompt mẫu như thêm địa điểm, giảm ngân sách hoặc sắp xếp lại tuyến đường.
- Những thay đổi ảnh hưởng đến lịch trình phải hiển thị phần tóm tắt trước/sau hoặc danh sách thay đổi.
- Có thao tác xác nhận và hủy đề xuất; không tự động áp dụng thay đổi quan trọng khi chưa được người dùng xác nhận.
- Thông báo rõ khi AI không thể thực hiện yêu cầu hoặc cần người dùng bổ sung thông tin.

### 18.3.6. Budget Dashboard

- Hiển thị ngân sách tổng, chi phí dự kiến, chi phí thực tế và số tiền còn lại nếu dữ liệu tương ứng có sẵn.
- Biểu đồ phân loại chi phí phải có nhãn hoặc chú giải, không chỉ dựa vào màu sắc.
- Cảnh báo khi dự toán hoặc chi phí thực tế vượt ngưỡng ngân sách.
- Phân biệt rõ số liệu ước tính từ AI và số liệu thực tế do người dùng nhập.

## 18.4. Design System

Bảng dưới đây là bộ token thiết kế đề xuất ban đầu; có thể điều chỉnh sau khi xây dựng prototype và kiểm thử người dùng.

| Thành phần | Giá trị đề xuất | Mục đích |
|---|---|---|
| Primary | `#173F35` – Deep Forest | Màu thương hiệu, nút chính, điều hướng |
| Secondary | `#D7E7D8` – Sage Green | Nền phụ, thẻ thông tin |
| Background | `#F5F2E9` – Warm Cream | Nền trang |
| Accent | `#E99A62` – Sunset Orange | Điểm nhấn và CTA phụ |
| Heading font | Plus Jakarta Sans | Tiêu đề và heading |
| Body font | Inter | Nội dung và biểu mẫu |
| Display font | Playfair Display | Tiêu đề lớn mang tính editorial, sử dụng có chọn lọc |
| Border radius | 16–24px cho card lớn | Bo góc nhất quán |
| Layout | Grid / Bento Grid | Sắp xếp dashboard và landing page |

Yêu cầu bổ sung:

- Dùng spacing, typography, màu sắc và kích thước component theo token dùng chung.
- Nút chính, nút phụ, trường nhập, thẻ, modal, tooltip và thông báo phải có trạng thái hover, focus, active, disabled và error phù hợp.
- Duy trì độ tương phản văn bản và khả năng nhận biết focus bằng bàn phím.
- Không dùng màu sắc làm phương tiện duy nhất để biểu thị lỗi, cảnh báo hoặc trạng thái.
- Hỗ trợ tùy chọn giảm chuyển động theo thiết lập hệ điều hành (`prefers-reduced-motion`).

## 18.5. Responsive và khả năng tiếp cận

- Desktop: ưu tiên bố cục nhiều cột; Itinerary Planner có thể hiển thị danh sách và bản đồ song song.
- Tablet: thu gọn sidebar và điều chỉnh số cột; bản đồ có thể chuyển thành tab hoặc panel riêng.
- Mobile: ưu tiên một cột, thao tác chạm, thanh điều hướng phù hợp; bản đồ và lịch trình được chuyển đổi qua tab hoặc khu vực có thể mở rộng.
- Các chức năng chính phải sử dụng được bằng bàn phím.
- Trường nhập phải có nhãn; lỗi validation cần gắn với trường tương ứng.
- Ảnh nội dung cần có văn bản thay thế phù hợp; ảnh trang trí có thể dùng alt rỗng.
- Không được yêu cầu thao tác kéo thả là cách duy nhất để sắp xếp hoạt động.

## 18.6. Yêu cầu animation và hiệu năng giao diện

- Animation phải hỗ trợ phản hồi thao tác, phân cấp thông tin hoặc chuyển trạng thái.
- Ưu tiên transition ngắn cho hover, mở modal, hiển thị thông báo và cập nhật danh sách.
- Chỉ dùng parallax, scroll reveal hoặc hiệu ứng nền chuyển động ở khu vực phù hợp, chủ yếu trên Landing Page.
- Không chạy hiệu ứng nặng liên tục trên màn hình lập lịch trình hoặc dashboard.
- Tránh gây layout shift; ưu tiên transform và opacity khi tạo chuyển động.
- Có phương án tắt hoặc giảm hiệu ứng khi người dùng bật chế độ giảm chuyển động.
- Ảnh cần được tối ưu kích thước, định dạng và tải phù hợp với thiết bị.

------------------------------------------------------------------------

# 19. Thư viện Frontend và Animation

Các thư viện dưới đây là lựa chọn kỹ thuật tham khảo, không phải yêu cầu bắt buộc phải cài đặt đồng thời. Chỉ ghi liên kết GitHub khi repository đã được kiểm tra và xác nhận tồn tại, đúng dự án/nhà phát triển. Không dùng repository đoán, repository bên thứ ba hoặc repository chỉ mang tính tham khảo để thay thế nguồn chính thức. Nếu không xác minh được repository chính thức, bỏ liên kết GitHub và chỉ giữ website/documentation chính thức (nếu có). Việc xác minh danh sách hiện tại được thực hiện ngày 11/12/2026; cần kiểm tra lại trước khi tích hợp vì repository và quyền truy cập có thể thay đổi.

## 19.1. Bộ thư viện đề xuất cho MVP

| Thư viện | Vai trò | Cách sử dụng dự kiến | GitHub repository | Mức ưu tiên |
|---|---|---|---|---|
| shadcn/ui | Component nền tảng | Form, Dialog, Dropdown, Tabs, Toast và component tương tác | [shadcn-ui/ui](https://github.com/shadcn-ui/ui) | Must Have |
| Magic UI | Component và hiệu ứng giao diện | Bento Grid, Marquee, Animated Beam, CTA và section Landing Page | [magicuidesign/magicui](https://github.com/magicuidesign/magicui) | Should Have |
| Aceternity UI | Component hiệu ứng thị giác | Spotlight, Aurora Background, card hover và background effects | Không ghi GitHub repository; chưa xác minh được repository chính thức. Website: [ui.aceternity.com](https://ui.aceternity.com/) | Should Have |
| Motion (`motion`) | Animation cho React | Hover, transition, AnimatePresence, layout animation và tương tác | [motiondivision/motion](https://github.com/motiondivision/motion) | Should Have |
| Lucide React | Icon | Icon điều hướng và thao tác | [lucide-icons/lucide](https://github.com/lucide-icons/lucide) | Should Have |
| React Leaflet | Bản đồ | Marker, popup và hiển thị vị trí; cần kết hợp nhà cung cấp tile/dữ liệu bản đồ | [PaulLeCam/react-leaflet](https://github.com/PaulLeCam/react-leaflet) | Should Have |
| Recharts | Biểu đồ | Biểu đồ phân loại ngân sách và so sánh chi phí | [recharts/recharts](https://github.com/recharts/recharts) | Should Have |
| dnd-kit | Kéo thả | Sắp xếp hoạt động trong lịch trình | [clauderic/dnd-kit](https://github.com/clauderic/dnd-kit) | Could Have |

## 19.2. Thư viện hiệu ứng và khám phá UI mở rộng

| Thư viện | Công dụng | GitHub repository | Khuyến nghị |
|---|---|---|---|
| React Bits | Hiệu ứng chữ, cursor và interactive components | [DavidHDev/react-bits](https://github.com/DavidHDev/react-bits) | Chọn từng component phù hợp, tránh lạm dụng; kiểm tra license của component trước khi dùng. |
| GSAP | Timeline animation, ScrollTrigger, parallax | [greensock/GSAP](https://github.com/greensock/GSAP) | Chỉ thêm khi Motion không đáp ứng được hiệu ứng cuộn phức tạp. |
| Lenis | Smooth scrolling | [darkroomengineering/lenis](https://github.com/darkroomengineering/lenis) | Chỉ cân nhắc cho Landing Page; kiểm tra accessibility và điều hướng. |
| Three.js | WebGL, particle và nội dung 3D | [mrdoob/three.js](https://github.com/mrdoob/three.js) | Không đưa vào MVP nếu chưa có yêu cầu 3D cụ thể. |
| React Three Fiber | Tích hợp Three.js với React | [pmndrs/react-three-fiber](https://github.com/pmndrs/react-three-fiber) | Chỉ dùng khi sản phẩm thực sự cần scene 3D. |
| 21st.dev | Khám phá và cài đặt component React/Tailwind | [serafimcloud/21st](https://github.com/serafimcloud/21st) | Dùng để tham khảo, đánh giá và tùy chỉnh component trước khi đưa vào dự án. |

## 19.3. Quy tắc lựa chọn và tích hợp

- Không cài đồng thời nhiều thư viện để thực hiện cùng một loại animation nếu không có lý do rõ ràng.
- Motion là giải pháp animation chính cho các tương tác trong ứng dụng React. GSAP là lựa chọn bổ sung cho hiệu ứng timeline/scroll phức tạp, không phải dependency mặc định.
- Magic UI cung cấp component/source để chọn lọc và tích hợp; cần kiểm tra dependencies, giấy phép và điều chỉnh style theo Design System. Aceternity UI được tham khảo qua website/registry chính thức; không gắn hoặc sử dụng GitHub repository chưa xác minh.
- shadcn/ui là nền tảng component cơ bản; component được thêm vào mã nguồn cần được quản lý và tùy chỉnh thống nhất.
- Chỉ thêm Three.js hoặc React Three Fiber khi có yêu cầu sản phẩm rõ ràng và đã đánh giá ảnh hưởng hiệu năng.
- Bản đồ cần được lựa chọn dựa trên phạm vi địa lý, chi phí, quota, điều khoản sử dụng, khả năng geocoding và routing. React Leaflet là thư viện hiển thị bản đồ, không tự cung cấp dữ liệu bản đồ hoặc dịch vụ định tuyến.
- Tất cả thư viện phải tương thích với phiên bản React/Vite đang sử dụng và được kiểm tra trong quy trình build/test.
- Mỗi component lấy từ repository bên ngoài phải được kiểm tra license, nguồn gốc, dependencies, khả năng truy cập và bảo mật trước khi đưa vào mã nguồn.

## 19.4. Tài liệu tham khảo: Website và GitHub

| Thư viện | Website / Documentation | GitHub |
|---|---|---|
| shadcn/ui | [ui.shadcn.com](https://ui.shadcn.com/) | [github.com/shadcn-ui/ui](https://github.com/shadcn-ui/ui) |
| Magic UI | [magicui.design](https://magicui.design/) | [github.com/magicuidesign/magicui](https://github.com/magicuidesign/magicui) |
| Aceternity UI | [ui.aceternity.com](https://ui.aceternity.com/) | Không liệt kê GitHub repository: chưa xác minh được repository chính thức. |
| Motion | [motion.dev](https://motion.dev/) | [github.com/motiondivision/motion](https://github.com/motiondivision/motion) |
| React Bits | [reactbits.dev](https://reactbits.dev/) | [github.com/DavidHDev/react-bits](https://github.com/DavidHDev/react-bits) |
| GSAP | [gsap.com](https://gsap.com/) | [github.com/greensock/GSAP](https://github.com/greensock/GSAP) |
| Lenis | [lenis.darkroom.engineering](https://lenis.darkroom.engineering/) | [github.com/darkroomengineering/lenis](https://github.com/darkroomengineering/lenis) |
| Three.js | [threejs.org](https://threejs.org/) | [github.com/mrdoob/three.js](https://github.com/mrdoob/three.js) |
| React Three Fiber | [r3f.docs.pmnd.rs](https://r3f.docs.pmnd.rs/) | [github.com/pmndrs/react-three-fiber](https://github.com/pmndrs/react-three-fiber) |
| 21st.dev | [21st.dev](https://21st.dev/) | [github.com/serafimcloud/21st](https://github.com/serafimcloud/21st) |
| Recharts | [recharts.org](https://recharts.org/) | [github.com/recharts/recharts](https://github.com/recharts/recharts) |
| dnd-kit | [dndkit.com](https://dndkit.com/) | [github.com/clauderic/dnd-kit](https://github.com/clauderic/dnd-kit) |
| React Leaflet | [react-leaflet.js.org](https://react-leaflet.js.org/) | [github.com/PaulLeCam/react-leaflet](https://github.com/PaulLeCam/react-leaflet) |
| Lucide | [lucide.dev](https://lucide.dev/) | [github.com/lucide-icons/lucide](https://github.com/lucide-icons/lucide) |

## 19.5. Quy tắc xác minh repository

- Chỉ đưa repository vào bảng tham khảo khi đường dẫn GitHub mở được và thông tin repository/README xác nhận đúng tên dự án hoặc tổ chức phát triển.
- Không suy đoán URL GitHub từ tên thư viện; không thay repository chính thức bằng fork, bản sao, repository tổng hợp hoặc repository của bên thứ ba.
- Nếu thư viện không có repository chính thức đã xác minh, không đưa URL GitHub vào tài liệu. Có thể giữ website hoặc documentation chính thức để người phát triển tự tra cứu.
- Khi bổ sung hoặc thay đổi thư viện, ghi ngày kiểm tra và xác minh lại URL, chủ sở hữu, nội dung README, license và tình trạng truy cập.

## 19.6. Trình tự triển khai giao diện

1. Thiết lập nền tảng React + Vite, Tailwind CSS và shadcn/ui.
2. Xây dựng Design System, typography, màu sắc, spacing và component dùng chung.
3. Hoàn thiện Landing Page với Magic UI và một số hiệu ứng từ website/registry chính thức của Aceternity UI có chọn lọc.
4. Xây dựng Dashboard và Trip Builder bằng component nền tảng.
5. Xây dựng Itinerary Planner, sau đó tích hợp bản đồ và thao tác sắp xếp hoạt động.
6. Xây dựng AI Assistant với trạng thái xử lý, preview, xác nhận và hủy thay đổi.
7. Xây dựng Budget Dashboard bằng Recharts.
8. Đánh giá hiệu năng và chỉ bổ sung GSAP, Lenis hoặc thư viện 3D nếu có nhu cầu thực tế.

------------------------------------------------------------------------

# 20. Quy trình phát triển với AI Coding Agent

## 20.1. Công cụ và repository bắt buộc tham khảo

- **Superpowers – Agentic Skills Framework:** [https://github.com/obra/superpowers](https://github.com/obra/superpowers)
- Superpowers là bộ quy trình/skills hỗ trợ AI coding agent thực hiện công việc phát triển phần mềm có cấu trúc. Đây là công cụ hỗ trợ quy trình làm việc, không phải dependency runtime của ứng dụng và không được cài vào `package.json` nếu không có nhu cầu kỹ thuật riêng.
- Repository Superpowers phải được ghi nhận trong tài liệu dự án và được dùng làm tài liệu quy trình cho agent. Khi môi trường Antigravity/IDE hỗ trợ plugin hoặc skills tương thích, nhóm phát triển cần cài đặt theo hướng dẫn chính thức trong repository.

## 20.2. Quy tắc làm việc của agent

1. **Đọc trước khi sửa:** Agent phải đọc SRS, `AGENTS.md`, README, cấu trúc thư mục và code liên quan trước khi thực hiện thay đổi.
2. **Làm rõ yêu cầu:** Nếu yêu cầu thiếu quy tắc nghiệp vụ, dữ liệu đầu vào/đầu ra hoặc tiêu chí nghiệm thu, agent phải nêu giả định hoặc hỏi lại thay vì tự ý quyết định phần quan trọng.
3. **Lập kế hoạch:** Chia công việc thành bước nhỏ, nêu file dự kiến thay đổi, cách kiểm chứng và rủi ro trước khi triển khai tính năng lớn.
4. **Test trước và sau:** Viết/chạy test phù hợp; với bug phải tạo test tái hiện lỗi trước khi sửa nếu có thể.
5. **Thay đổi đúng phạm vi:** Không tự ý đổi kiến trúc, dependency, schema database, API contract hoặc style toàn dự án khi task không yêu cầu.
6. **Kiểm tra UI:** Với thay đổi giao diện, phải kiểm tra responsive, trạng thái loading/empty/error, keyboard focus, reduced motion và console lỗi.
7. **Báo cáo minh bạch:** Sau khi làm xong, agent phải nêu file đã sửa, hành vi đã thay đổi, lệnh test/build đã chạy, kết quả và phần chưa kiểm chứng.
8. **Không tự động phát hành:** Agent không được tự ý push, deploy, thay đổi secrets hoặc chạy migration phá hủy dữ liệu khi chưa có sự cho phép rõ ràng.

## 20.3. Quy trình thực hiện task đề xuất

1. Đọc yêu cầu trong SRS và xác định acceptance criteria.
2. Khảo sát code hiện tại và xác định phạm vi file cần sửa.
3. Dùng quy trình phù hợp trong Superpowers để brainstorm/đặc tả, lập kế hoạch, TDD, debugging và review khi task yêu cầu.
4. Tạo test hoặc xác định cách kiểm thử trước khi thay đổi.
5. Triển khai theo từng bước nhỏ; không gộp nhiều thay đổi không liên quan.
6. Chạy test, lint, build và kiểm tra giao diện phù hợp với phạm vi task.
7. Đọc diff, loại bỏ thay đổi ngoài phạm vi và cập nhật tài liệu nếu API/hành vi thay đổi.
8. Báo cáo kết quả để người dùng review trước khi commit, push hoặc deploy.

## 20.4. Tổ chức tài liệu agent trong repository dự án

```text
AI-TRAVEL-PLANNER/
├── AGENTS.md                  # Quy tắc chung cho AI coding agent
├── docs/
│   ├── srs/
│   │   └── AI_Travel_Planner_SRS.md
│   └── agent-workflow.md      # Quy trình làm việc và tham chiếu Superpowers
├── frontend/
├── backend/
└── README.md
```

`AGENTS.md` cần trỏ đến `docs/agent-workflow.md`, SRS và các quy tắc code của dự án. `docs/agent-workflow.md` phải chứa liên kết chính xác đến repository Superpowers: [https://github.com/obra/superpowers](https://github.com/obra/superpowers), hướng dẫn cài đặt chính thức, quy trình agent và các giới hạn quyền thực thi.

Repository Superpowers được cài đầy đủ (vendored) trong dự án tại `docs/vendor/superpowers/`, ghim phiên bản v7.0.2 và commit `22f0b46`; nguồn gốc và cách cập nhật ghi trong `docs/vendor/superpowers/PROVENANCE.md`. Bản này là tài liệu quy trình cho agent, không phải dependency runtime: không khai báo trong `package.json`/`pom.xml`, không import vào mã ứng dụng và không đóng gói vào sản phẩm.

------------------------------------------------------------------------
