# Hướng dẫn build & phân phối `homecare-mobile` qua GitHub Releases & Appetize

Repository `homecare-mobile` sử dụng chung GitHub Environment **`azure-dev`** (thống nhất với `homecare-api` và `homecare-ai-agent`) để build 2 bản APK (`HomeCare-Customer.apk`, `HomeCare-Technician.apk`), xuất bản trực tiếp lên **GitHub Releases**, và tùy chọn cập nhật lên **Appetize.io**.

```mermaid
flowchart TD
    A[Push main hoặc tag v*] --> B[Unit Test và Lint]
    B --> C[Load MOBILE_ENV_FILE]
    C --> D[Build 2 APK]
    D --> E[GitHub Release: HomeCare-Customer.apk & HomeCare-Technician.apk]
    D --> F[Appetize nếu APPETIZE_ENABLED=true]
    B --> G[Test & Lint Reports · Artifacts 7 ngày]
```

---

## 1. Tạo GitHub Environment `azure-dev`

Tạo Environment `azure-dev` trong `Tanh1603/homecare-mobile`, cho phép deploy từ nhánh `main` và các tag `v*` (để tạo bản cố định bảo vệ khóa luận như `v1.0.0-demo`, `v1.0.0`):

```powershell
'{"deployment_branch_policy":{"protected_branches":false,"custom_branch_policies":true}}' | gh api --method PUT repos/Tanh1603/homecare-mobile/environments/azure-dev --input -
'{"name":"main","type":"branch"}' | gh api --method POST repos/Tanh1603/homecare-mobile/environments/azure-dev/deployment-branch-policies --input -
'{"name":"v*","type":"tag"}' | gh api --method POST repos/Tanh1603/homecare-mobile/environments/azure-dev/deployment-branch-policies --input -
```

| Tên | Loại | Bắt buộc | Mô tả |
|---|---|---|---|
| `MOBILE_ENV_FILE` | **Secret** | Có | Nội dung `deploy/appetize/.env` (đẩy bằng `sync-env.ps1`) |
| `APPETIZE_ENABLED` | Variable | Tùy chọn | `true` để tự động upload Appetize; `false` hoặc bỏ trống để chỉ tạo GitHub Release |
| `APPETIZE_API_TOKEN` | **Secret** | Khi bật Appetize | API token từ tài khoản `appetize.io` |
| `APPETIZE_CUSTOMER_PUBLIC_KEY` | **Secret** | Khi bật Appetize | Public key app Customer trên `appetize.io` |
| `APPETIZE_TECHNICIAN_PUBLIC_KEY` | **Secret** | Khi bật Appetize | Public key app Technician trên `appetize.io` (khác key Customer) |

---

## 2. Cấu hình `deploy/appetize/.env` & đồng bộ `MOBILE_ENV_FILE`

```powershell
if (-not (Test-Path .\deploy\appetize\.env)) {
  Copy-Item .\deploy\appetize\.env.example .\deploy\appetize\.env
}
# Điền API_BASE_URL, SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY (chỉ mở WEB_BASE_URL khi có domain Web)
powershell -ExecutionPolicy Bypass -File .\deploy\appetize\sync-env.ps1 -WhatIf
powershell -ExecutionPolicy Bypass -File .\deploy\appetize\sync-env.ps1
```

---

## 3. Link tải cố định & Tạo bản bảo vệ khóa luận

| Tag | Loại | Mục đích | Link tải cố định |
|---|---|---|---|
| `dev-latest` | Pre-release (tự cập nhật mỗi lần merge `main`) | Bản DEV mới nhất | `https://github.com/Tanh1603/homecare-mobile/releases/download/dev-latest/HomeCare-Customer.apk`<br>`https://github.com/Tanh1603/homecare-mobile/releases/download/dev-latest/HomeCare-Technician.apk` |
| `v1.0.0-demo` | Pre-release (cố định) | Bản ổn định dùng bảo vệ KLTN / tạo QR code | `.../releases/download/v1.0.0-demo/HomeCare-{Customer,Technician}.apk` |
| `v1.0.0` | Release chính thức | Bản phát hành ổn định | `.../releases/download/v1.0.0/HomeCare-{Customer,Technician}.apk` |

Để đóng băng bản bảo vệ khóa luận, chỉ cần gắn và push tag:

```powershell
git tag v1.0.0-demo
git push origin v1.0.0-demo
```

*(Lưu ý: nếu repo đang là `private`, người tải APK cần đăng nhập GitHub có quyền truy cập repo. Trên Appetize demo, đăng nhập bằng Email/Password.)*
