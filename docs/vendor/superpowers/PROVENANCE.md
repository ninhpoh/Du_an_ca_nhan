# Nguồn gốc: Superpowers (vendored, bản đầy đủ)

| Trường | Giá trị |
|---|---|
| Repo chính thức | https://github.com/obra/superpowers |
| Phiên bản | v7.0.2 (`package.json`, `.claude-plugin/plugin.json`) |
| Commit | `22f0b463e7a5e579904dd6211a520321035526f7` |
| Ngày commit | 2026-11-03 |
| Giấy phép | MIT — Copyright (c) 2025 Jesse Vincent (xem `LICENSE` trong thư mục này) |
| Ngày cài | 2026-12-11 |
| Kích thước | 236 file từ repo gốc + `PROVENANCE.md`, khoảng 2.1 MB (không gồm `.git`) |

## Nội dung đã cài

Toàn bộ repository, trừ thư mục `.git`:

- `skills/` — 15 skill, kèm `references/`, `prompts/`, `templates/` và script của từng skill (ví dụ `skills/brainstorming/scripts/start-server.sh` cho visual companion).
- `hooks/` — `hooks.json`, `hooks-cursor.json`, `session-start`, `run-hook.cmd` (bootstrap khi cài dạng plugin).
- `scripts/` — script phát hành/bump phiên bản của repo gốc.
- `tests/`, `docs/`, `assets/`.
- Manifest plugin cho từng harness: `.claude-plugin/`, `.antigravity-plugin/`, `.codex-plugin/`, `.cursor-plugin/`, `.devin-plugin/`, `.hermes-plugin/`, `.kimi-plugin/`, `.muse-plugin/`, `.opencode/`, `.agents/`, `.pi/`.
- File gốc: `README.md`, `AGENTS.md`, `GEMINI.md`, `RELEASE-NOTES.md`, `package.json`, `index.js`, …

## Lưu ý quan trọng

- Đây **không phải dependency runtime**: không có trong `package.json`/`pom.xml` của `frontend/` hay `backend/`, không import vào mã ứng dụng, không đóng gói vào sản phẩm.
- Không chạy `npm install` trong thư mục này. `tests/` và `scripts/` chỉ cần khi phát triển chính Superpowers.
- `hooks/` chỉ hoạt động khi cài Superpowers dạng plugin. Bản vendored cho agent đọc trực tiếp, hook không tự chạy.
- Bản này thay cho khuyến nghị "không sao chép toàn bộ repo" ở SRS mục 20.4. Chủ dự án yêu cầu cài đầy đủ ngày 2026-12-11; SRS đã cập nhật theo.

## Cách cập nhật

Chạy trong thư mục gốc dự án:

```bash
rm -rf /tmp/superpowers
git clone https://github.com/obra/superpowers.git /tmp/superpowers
rm -rf docs/vendor/superpowers
cp -r /tmp/superpowers docs/vendor/superpowers
rm -rf docs/vendor/superpowers/.git
cd /tmp/superpowers && git rev-parse HEAD   # ghi commit mới vào bảng trên
```

Sau khi cập nhật: đọc `RELEASE-NOTES.md` của bản mới, cập nhật bảng trên và ghi chú thay đổi hành vi skill (nếu có) trong `docs/agent-workflow.md`.
