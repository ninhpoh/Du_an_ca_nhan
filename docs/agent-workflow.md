# Quy trình làm việc cho AI agent

Tài liệu này bổ sung cho `AGENTS.md`: cách dùng bộ quy trình Superpowers trong dự án này, giới hạn quyền của agent, và cách cập nhật.

## 1. Nguồn yêu cầu

- SRS: `AI_Travel_Planner_SRS_v1.3.md` (v1.3, trạng thái Draft) — hiện đặt ở thư mục gốc; SRS mục 20.4 dự kiến chuyển vào `docs/srs/` khi tách tài liệu.
- Quy tắc chung: `AGENTS.md`.
- Điểm còn mở `OPEN-001…008` (SRS mục 16): **không tự quyết**, phải hỏi người dùng.

## 2. Superpowers trong dự án

- Đã cài **đầy đủ repo**: v7.0.2, commit `22f0b46`, tại `docs/vendor/superpowers/` (236 file từ repo gốc, ~2.1 MB, không có `.git`). Nguồn gốc và cách cập nhật: `docs/vendor/superpowers/PROVENANCE.md`.
- Đây là **quy trình cho agent**, không phải dependency runtime: không thêm vào `package.json`/`pom.xml`, không import vào mã frontend/backend, không đi vào bản build.
- Bản đầy đủ gồm `skills/`, `hooks/`, `scripts/`, `tests/`, `docs/`, `assets/` và manifest plugin cho từng harness.
- Ngày 2026-12-11 chủ dự án yêu cầu cài đầy đủ, thay cho khuyến nghị "không sao chép toàn bộ repo" trước đây. SRS mục 20.4 đã cập nhật theo; nếu muốn quay lại cách chỉ tham chiếu repo, xoá `docs/vendor/superpowers/` và sửa lại mục 20.4.

## 3. Cách dùng trong một phiên làm việc

1. Đọc `docs/vendor/superpowers/skills/using-superpowers/SKILL.md`.
2. Chọn skill theo bảng dưới, đọc `SKILL.md` của skill đó **trước** khi làm.
3. Nói rõ đang dùng skill nào và vì sao.

| Bước công việc | Skill |
|---|---|
| Nhận yêu cầu mơ hồ, cần làm rõ trước khi code | `brainstorming` |
| Chia việc thành bước nhỏ, nêu file và cách kiểm chứng | `writing-plans` |
| Thực thi kế hoạch đã duyệt | `executing-plans` hoặc `subagent-driven-development` |
| Sửa bug, tìm nguyên nhân gốc | `systematic-debugging` |
| Viết test trước khi sửa (RED → GREEN → REFACTOR) | `test-driven-development` |
| Review code trước khi bàn giao | `requesting-code-review`, `receiving-code-review` |
| Kiểm chứng lại trước khi báo "xong" | `verification-before-completion` |
| Nhiều nhánh việc song song | `dispatching-parallel-agents`, `using-git-worktrees` |
| Kết thúc nhánh phát triển | `finishing-a-development-branch` |
| Tự viết skill mới cho dự án | `writing-skills` |
| Phiên chạy sai (skill bật/tắt không đúng) | `diagnosing-superpowers` |

Mapping công cụ: các skill mô tả hành động chung ("create a todo", "dispatch a subagent", "run a shell command").
Harness có file mapping riêng trong `docs/vendor/superpowers/skills/using-superpowers/references/` (Claude Code, Codex, Pi, Antigravity, Gemini, Hermes, Muse) — đọc file tương ứng nếu dùng harness đó. Với môi trường khác, dùng công cụ sẵn có tương đương: tạo todo → danh sách bước trong kế hoạch; dispatch subagent → công cụ spawn agent; chạy lệnh → terminal.

## 4. Giới hạn quyền thực thi

Skill chỉ điều chỉnh **cách làm**, không được vượt các quy tắc sau:

- Không tự `push`, deploy, đổi secrets, chạy migration phá hủy dữ liệu (AGENTS.md mục 4.8 và 23).
- Không tự đổi kiến trúc, API contract, schema DB, dependency ngoài phạm vi task.
- Không dùng skill để bỏ qua quy tắc nghiệp vụ BR-001…015, quy ước API (mục 16) hay bảo mật (mục 6).
- `using-git-worktrees` và `finishing-a-development-branch` cần git repo và nhánh riêng: **hỏi người dùng** trước khi tạo nhánh/worktree, vì thư mục dự án hiện chưa phải git repo.
- `subagent-driven-development` không được dùng để gộp thay đổi ngoài phạm vi; mọi thay đổi vẫn phải qua review của người dùng.
- Không chạy `npm install`, test hay script trong `docs/vendor/superpowers/`; thư mục này là tài liệu tham chiếu, chỉ cập nhật khi có yêu cầu.

## 5. Quyền riêng tư

- Skill `brainstorming` có tính năng "visual companion" tùy chọn: chạy server cục bộ bằng `docs/vendor/superpowers/skills/brainstorming/scripts/start-server.sh`. Chỉ dùng khi người dùng đồng ý; tắt server sau khi xong bằng `stop-server.sh`.
- Logo của visual companion tải từ website tác giả và gửi kèm phiên bản Superpowers; không gửi dữ liệu dự án hay prompt. Tắt bằng biến môi trường:

```bash
export SUPERPOWERS_DISABLE_TELEMETRY=1
```

## 6. Cài chính thức cho harness khác (không bắt buộc)

Bản vendored chỉ để agent đọc trong repo; hook và bootstrap không tự chạy. Muốn skill tự kích hoạt như plugin, cài riêng cho từng harness theo hướng dẫn chính thức: https://github.com/obra/superpowers#installation

| Harness | Lệnh |
|---|---|
| Antigravity | `agy plugin install https://github.com/obra/superpowers` |
| Claude Code | `/plugin install superpowers@claude-plugins-official` |
| Cursor | `/add-plugin superpowers` |
| Gemini CLI | `gemini extensions install https://github.com/obra/superpowers` |
| Pi (bản local) | `pi -e docs/vendor/superpowers` |
| Muse (bản local) | `muse plugins install ./docs/vendor/superpowers` |
| Codex app/CLI | bảng Plugins → Superpowers |

Nếu cài dạng plugin, vẫn giữ bản vendored để phiên bản dùng trong dự án là cố định và tái lập được.

## 7. Kiểm chứng sau khi thêm/cập nhật

1. `docs/vendor/superpowers/skills/` có đủ 15 thư mục skill, mỗi thư mục có `SKILL.md`.
2. Có `LICENSE`, `hooks/`, `scripts/`, và manifest `.claude-plugin/plugin.json` / `.antigravity-plugin/plugin.json`.
3. `node -e "console.log(require('./docs/vendor/superpowers/package.json').version)"` trả về phiên bản trong `PROVENANCE.md`.
4. Commit trong `PROVENANCE.md` khớp `git rev-parse HEAD` của bản clone gốc.
